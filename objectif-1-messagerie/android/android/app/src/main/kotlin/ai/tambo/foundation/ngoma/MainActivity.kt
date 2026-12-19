package ai.tambo.foundation.ngoma

import ai.tambo.foundation.ngoma.models.User
import ai.tambo.foundation.ngoma.models.UserDirectory
import ai.tambo.foundation.ngoma.models.toDirectoryMap
import ai.tambo.tmodeler.scheduler.TGate
import io.flutter.embedding.android.FlutterFragmentActivity
import io.flutter.embedding.engine.FlutterEngine
import android.util.Log
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterFragmentActivity() {

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        val accounts = AccountChannel(this)
        accounts.attach(flutterEngine.dartExecutor.binaryMessenger)
        PostsChannel(this).also { it.currentAccountId = { accounts.currentAccountId } }.attach(flutterEngine.dartExecutor.binaryMessenger)
        MessagingChannel(this).also { it.currentAccountId = { accounts.currentAccountId } }
            .attach(flutterEngine.dartExecutor.binaryMessenger)

        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, USERS_CHANNEL)
            .setMethodCallHandler { call, result ->
                when (call.method) {
                    "searchUsers" -> {
                        val query = call.argument<String>("query") ?: ""
                        TGate.data {
                            try {
                                val rows = UserDirectory.searchUsers(query).map { it.toDirectoryMap() }
                                runOnUiThread { result.success(rows) }
                            } catch (e: Exception) {
                                Log.e("NGomaUsers", "searchUsers failed", e); runOnUiThread { result.error("NGOMA_SEARCH_FAILED", "Directory search is unavailable", null) }
                            }
                        }
                    }
                    "getUser" -> {
                    val id = call.argument<Number>("directoryId")?.toLong()
                    if (id == null || id < 1L) {
                        result.error("NGOMA_BAD_INPUT", "directoryId must be a positive number", null)
                    } else {
                        TGate.data {
                            try {
                                val row = UserDirectory.findActiveByDirectoryId(id)
                                runOnUiThread { result.success(row?.toDirectoryMap()) }
                            } catch (e: Exception) {
                                Log.e("NGomaUsers", "getUser failed", e)
                                runOnUiThread { result.error("NGOMA_READ_FAILED", "Directory read is unavailable", null) }
                            }
                        }
                    }
                }
                else -> result.notImplemented()
                }
            }
    }



    companion object {
        const val USERS_CHANNEL = "com.ngoma/users"
    }
}