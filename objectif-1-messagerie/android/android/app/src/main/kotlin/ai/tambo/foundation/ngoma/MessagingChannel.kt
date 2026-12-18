package ai.tambo.foundation.ngoma

import ai.tambo.foundation.ngoma.models.Conversation
import ai.tambo.foundation.ngoma.models.ConversationParticipant
import ai.tambo.foundation.ngoma.models.User
import ai.tambo.foundation.ngoma.models.UserDirectory
import ai.tambo.tmodeler.scheduler.TGate
import ai.tambo.tmodeler.scheduler.TmsScope
import ai.tambo.tmodeler.field.operation.eq 
import ai.tambo.tmodeler.ms.ext.filter 
import ai.tambo.tmodeler.ms.ext.lazy
import android.app.Activity
import android.util.Log
import io.flutter.plugin.common.BinaryMessenger
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * Native side of com.ngoma/messaging (direct conversations between directory users).
 * A direct conversation is a Conversation with kind DIRECT and one
 * ConversationParticipant row for each of the two users.
 */
class MessagingChannel(private val activity: Activity) {

    /** Returns the account id of the signed-in user, or null when signed out. */
    var currentAccountId: (() -> String?)? = null

    fun attach(messenger: BinaryMessenger) {
        MethodChannel(messenger, CHANNEL).setMethodCallHandler { call, result -> handle(call, result) }
    }

    private fun handle(call: MethodCall, result: MethodChannel.Result) {
        when (call.method) {
            "openDirectConversation" -> TGate.data {
                respond(result, call.method) {
                    val me = signedInUser()
                    val peerId = call.argument<Number>("recipientId")?.toLong()
                        ?: throw MessagingError(CODE_BAD_INPUT, "Destinataire invalide.")
                    val peer = UserDirectory.findActiveByDirectoryId(peerId)
                        ?: throw MessagingError(CODE_UNREACHABLE, "Cette personne n'est pas joignable pour l'instant.")
                    if (peer.accountId_ == me.accountId_) {
                        throw MessagingError(CODE_BAD_INPUT, "Impossible d'écrire à votre propre compte.")
                    }
                    val conversation = findOrCreateDirect(me, peer)
                    directMap(conversation, peer)
                }
            }

            else -> result.notImplemented()
        }
    }

    context(scope: TmsScope)
    private fun signedInUser(): User {
        val accountId = currentAccountId?.invoke()
            ?: throw MessagingError(CODE_AUTH_REQUIRED, "Connexion requise.")
        return UserDirectory.findByAccountId(accountId)
            ?: throw MessagingError(CODE_AUTH_REQUIRED, "Connexion requise.")
    }

    /** The direct conversation shared by [a] and [b], created with two participant rows if missing. */
    context(scope: TmsScope)
    private fun findOrCreateDirect(a: User, b: User): Conversation {
        val pt = ConversationParticipant.tms.lambda
        val mine = ConversationParticipant.tms.with(pt).lazy()
            .filter(pt.user eq a)
            .build()
        for (row in mine) {
            val conv = row.conversation_ ?: continue
            if (conv.kind_ != "DIRECT") continue
            val theirs = ConversationParticipant.tms.with(pt).lazy()
                .filter(pt.conversation eq conv)
                .build()
            if (theirs.any { it.user_?.directoryId_ == b.directoryId_ }) return conv
        }

        val now = Clock.System.now().toLocalDateTime(TimeZone.UTC)
        val conversation = Conversation().apply {
            title_ = b.name_
            kind_ = "DIRECT"
            createdAt_ = now
            updatedAt_ = now
        }
        conversation.save()
        listOf(a, b).forEach { member ->
            ConversationParticipant().apply {
                conversation_ = conversation
                user_ = member
                joinedAt_ = now
                muted_ = false
                archived_ = false
                pinned_ = false
            }.save()
        }
        return conversation
    }
    private fun directMap(conversation: Conversation, peer: User): Map<String, Any?> = mapOf(
        "id" to conversation.id,
        "service" to "other",
        "serviceKey" to "message",
        "subject" to null,
        "context" to null,
        "closedReason" to null,
        "kind" to "direct",
        "peerId" to peer.directoryId_,
        "title" to peer.name_,
        "subtitle" to peer.bio_,
        "avatar" to null,
        "contextLabel" to null,
        "contextRoute" to null,
        "lastMessage" to null,
        "lastMessageAt" to null,
        "lastMessageIsMine" to false,
        "lastMessageDelivery" to null,
        "unreadCount" to 0,
        "isMarkedUnread" to false,
        "isMuted" to false,
        "isArchived" to false,
        "isPinned" to false,
        "isBlocked" to false,
        "draft" to null,
        "canSend" to true,
        "quickReplies" to emptyList<String>(),
        "quickReplyParams" to emptyMap<String, String>(),
        "maxTextLength" to null,
        "inputMethods" to emptyList<String>(),
        "callMethods" to emptyList<String>(),
    )

    private fun respond(result: MethodChannel.Result, tag: String, block: () -> Map<String, Any?>) {
        try {
            val value = block()
            activity.runOnUiThread { result.success(value) }
        } catch (e: MessagingError) {
            activity.runOnUiThread { result.error(e.code, e.message, null) }
        } catch (e: Exception) {
            Log.e(TAG, "$tag failed", e)
            activity.runOnUiThread { result.error(CODE_UNREACHABLE, "Cette personne n'est pas joignable pour l'instant.", null) }
        }
    }

    companion object {
        const val CHANNEL = "com.ngoma/messaging"
        private const val TAG = "NGomaMessaging"
        private const val CODE_BAD_INPUT = "MESSAGING_BAD_INPUT"
        private const val CODE_UNREACHABLE = "MESSAGING_UNREACHABLE"
        private const val CODE_AUTH_REQUIRED = "MESSAGING_AUTH_REQUIRED"
    }
}

class MessagingError(val code: String, message: String) : Exception(message)