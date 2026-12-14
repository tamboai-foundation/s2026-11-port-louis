package ai.tambo.foundation.ngoma

import ai.tambo.foundation.ngoma.models.User
import ai.tambo.foundation.ngoma.models.UserDirectory
import ai.tambo.tmodeler.scheduler.TGate
import io.flutter.embedding.android.FlutterFragmentActivity
import io.flutter.embedding.engine.FlutterEngine
import android.util.Log
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterFragmentActivity() {

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)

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
                    else -> result.notImplemented()
                }
            }
    }

    // Email is deliberately excluded from directory results.
    private fun User.toDirectoryMap(): Map<String, Any?> = mapOf(
        "directoryId" to directoryId_,
        "name" to name_,
        "bio" to bio_,
    )

    companion object {
        const val USERS_CHANNEL = "com.ngoma/users"
    }
}