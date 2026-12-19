package ai.tambo.foundation.ngoma

import ai.tambo.foundation.ngoma.models.User
import ai.tambo.foundation.ngoma.models.UserDirectory
import ai.tambo.tmodeler.scheduler.TGate
import android.app.Activity
import android.content.Context
import android.util.Log
import io.flutter.plugin.common.BinaryMessenger
import io.flutter.plugin.common.EventChannel
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel

/** A failure the Flutter side can show. Its message is safe to display. */
class AccountError(val code: String, message: String) : Exception(message)

/**
 * Native side of com.ngoma/account. Every reply is a session map in the shape that
 * AccountSessionDto parses. Passwords are checked here and never returned.
 */
class AccountChannel(private val activity: Activity) {

    /** Account signed in during this process. Null when signed out. */
    var currentAccountId: String? = null

    private val prefs by lazy { activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }

    fun attach(messenger: BinaryMessenger) {
        MethodChannel(messenger, CHANNEL).setMethodCallHandler { call, result -> handle(call, result) }
        // The stream exists so that listening never fails. No events are sent in this version.
        EventChannel(messenger, EVENTS).setStreamHandler(object : EventChannel.StreamHandler {
            override fun onListen(arguments: Any?, events: EventChannel.EventSink?) {}
            override fun onCancel(arguments: Any?) {}
        })
    }

    private fun handle(call: MethodCall, result: MethodChannel.Result) {
        when (call.method) {
            "restoreSession", "getSessionSnapshot" -> TGate.data {
                respond(result, call.method) {
                    val id = currentAccountId ?: prefs.getString(KEY_ACCOUNT, null)
                    val user = id?.let { UserDirectory.findByAccountId(it) }?.takeIf { it.isActive_ }
                    if (user != null) currentAccountId = user.accountId_ else setSession(null, remember = false)
                    sessionFor(user)
                }
            }

            "login" -> TGate.data {
                respond(result, call.method) {
                    val identifier = call.argument<String>("identifier") ?: ""
                    val password = call.argument<String>("password") ?: ""
                    val remember = call.argument<Boolean>("rememberMe") ?: true
                    val user = UserDirectory.verifyLogin(identifier, password)
                        ?: throw AccountError(CODE_BAD_CREDENTIALS, "Identifiants invalides.")
                    setSession(user.accountId_, remember)
                    sessionFor(user)
                }
            }

            "register" -> TGate.data {
                respond(result, call.method) {
                    val fullName = call.argument<String>("fullName")?.trim().orEmpty()
                    val email = call.argument<String>("email")?.trim()?.lowercase().orEmpty()
                    val password = call.argument<String>("password").orEmpty()
                    val code = call.argument<String>("code").orEmpty()
                    if (fullName.isEmpty() || !email.contains('@') || password.length < MIN_PASSWORD || code.isEmpty()) {
                        throw AccountError(CODE_INVALID_INPUT, "Renseignez correctement tous les champs.")
                    }
                    // Code verification (OTP) is not implemented in this version: the code must be
                    // present but is not checked yet.
                    val user = UserDirectory.createAccount(email, fullName, password)
                        ?: throw AccountError(CODE_REGISTRATION_FAILED, "Inscription impossible.")
                    setSession(user.accountId_, remember = true)
                    sessionFor(user)
                }
            }

            "updateProfile" -> TGate.data {
                respond(result, call.method) {
                    val accountId = currentAccountId ?: throw AccountError(CODE_AUTH_REQUIRED, "Connexion requise.")
                    val fields = call.argument<Map<String, Any?>>("fields").orEmpty()
                    val name = listOf(fields["firstName"], fields["lastName"])
                        .mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } }
                        .joinToString(" ")
                        .ifEmpty { null }
                    val bio = (fields["bio"] as? String)?.trim()
                    val user = UserDirectory.updateOwnProfile(accountId, name, bio)
                        ?: throw AccountError(CODE_AUTH_REQUIRED, "Connexion requise.")
                    sessionFor(user)
                }
            }

            "logout" -> respond(result, call.method) {
                setSession(null, remember = false)
                sessionFor(null)
            }

            "requestOtp" -> result.success(null)

            "deleteAccount" -> TGate.data {
                respond(result, call.method) {
                    val accountId = currentAccountId ?: throw AccountError(CODE_AUTH_REQUIRED, "Connexion requise.")
                    UserDirectory.deactivateAccount(accountId)
                    setSession(null, remember = false)
                    sessionFor(null)
                }
            }

            "socialLogin", "getProfessionalSpaces", "activateService",
            "setServiceRole", "deactivateService", "updateServiceData", "submitKyc" ->
                result.error(CODE_NOT_IMPLEMENTED, "Fonctionnalité non disponible dans cette version.", null)

            else -> result.notImplemented()
        }
    }

    private fun respond(result: MethodChannel.Result, tag: String, block: () -> Map<String, Any?>) {
        try {
            val value = block()
            activity.runOnUiThread { result.success(value) }
        } catch (e: AccountError) {
            activity.runOnUiThread { result.error(e.code, e.message, null) }
        } catch (e: Exception) {
            Log.e(TAG, "$tag failed", e)
            activity.runOnUiThread { result.error(CODE_UNAVAILABLE, "Account service unavailable", null) }
        }
    }

    private fun setSession(accountId: String?, remember: Boolean) {
        currentAccountId = accountId
        prefs.edit().apply {
            if (accountId != null && remember) putString(KEY_ACCOUNT, accountId) else remove(KEY_ACCOUNT)
        }.apply()
    }

    private fun sessionFor(user: User?): Map<String, Any?> {
        val signedIn = user != null
        val access = ACTIONS.map { action ->
            val allowed = action == "explore" || signedIn
            mapOf(
                "action" to action,
                "allowed" to allowed,
                "blocker" to if (allowed) "none" else "authentication",
                "resolutionRoute" to if (allowed) null else "/auth",
            )
        }
        return mapOf(
            "status" to if (signedIn) "authenticated" else "guest",
            "user" to user?.let { profileMap(it) },
            "destination" to if (signedIn) "/hub" else "/auth",
            "access" to access,
        )
    }

    private fun profileMap(user: User): Map<String, Any?> {
        val parts = user.name_.trim().split(" ", limit = 2)
        return mapOf(
            "id" to user.directoryId_,
            "firstName" to parts.first(),
            "lastName" to parts.getOrElse(1) { "" },
            "email" to user.email_,
            "bio" to user.bio_,
            "phone" to "",
            "kycStatus" to "unverified",
            "preferredLanguage" to "fr",
            "activeServices" to listOf("hub", "activity"),
        )
    }

    companion object {
        const val CHANNEL = "com.ngoma/account"
        const val EVENTS = "com.ngoma/account/events"
        private const val TAG = "NGomaAccount"
        private const val PREFS = "ngoma_account"
        private const val KEY_ACCOUNT = "account_id"
        private const val MIN_PASSWORD = 8
        private const val CODE_BAD_CREDENTIALS = "ACCOUNT_INVALID_CREDENTIALS"
        private const val CODE_REGISTRATION_FAILED = "ACCOUNT_REGISTRATION_FAILED"
        private const val CODE_INVALID_INPUT = "ACCOUNT_INVALID_INPUT"
        private const val CODE_AUTH_REQUIRED = "ACCOUNT_AUTH_REQUIRED"
        private const val CODE_NOT_IMPLEMENTED = "ACCOUNT_NOT_IMPLEMENTED"
        private const val CODE_UNAVAILABLE = "ACCOUNT_UNAVAILABLE"
        private val ACTIONS = listOf("explore", "message", "save", "pay", "manageAccount", "manageService")
    }
}