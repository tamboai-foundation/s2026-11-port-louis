package ai.tambo.foundation.ngoma

import ai.tambo.foundation.ngoma.models.Comment
import ai.tambo.foundation.ngoma.models.CommentLike
import ai.tambo.foundation.ngoma.models.Conversation
import ai.tambo.foundation.ngoma.models.ConversationParticipant
import ai.tambo.foundation.ngoma.models.Media
import ai.tambo.foundation.ngoma.models.Message
import ai.tambo.foundation.ngoma.models.Note
import ai.tambo.foundation.ngoma.models.Post
import ai.tambo.foundation.ngoma.models.PostLike
import ai.tambo.foundation.ngoma.models.User
import ai.tambo.foundation.ngoma.models.UserDirectory
import ai.tambo.tmodeler.db.Tcontext
import ai.tambo.tmodeler.db.Tdb
import ai.tambo.tmodeler.modeler.TModeler
import ai.tambo.tmodeler.scheduler.TGate
import android.app.Application
import android.content.pm.ApplicationInfo
import android.util.Log

/**
 * TModeler initialisation (Maven Central: co.tamboai:TModeler).
 * Local SQLite only: the UI currently talks to mocks (see README.md).
 */
object NGomaTm {
    /** Increment to restart every device from an empty database. */
    const val DB_VERSION = 2
    private const val TAG = "NGomaSeed"

    private var started = false

    private fun isDebuggable(app: Application) =
        (app.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    @Synchronized
    fun start(app: Application) {
        if (started) return

        TModeler
            .start()
            .connect(
                Tdb.Builder()
                    .type(Tdb.Type.SQLITE)
                    .context(Tcontext(app))
                    .dbDir("db/")
                    .dbName("ngoma-$DB_VERSION")
                    .accept(Note().clazz().getPackage())
                    .start()!!
            )

        // Existing starter-project model.
        Note.tms.commit()

        // SI-M01 models.
        User.tms.commit()
        Conversation.tms.commit()
        Media.tms.commit()
        ConversationParticipant.tms.commit()
        Message.tms.commit()
        Post.tms.commit()
        Comment.tms.commit()
        PostLike.tms.commit()
        CommentLike.tms.commit()

        // Demo seed rows. Runs on the TModeler data thread, never the UI thread.
        // Inserts only missing rows; logs counts for verification.
        TGate.data(onError = { Log.e(TAG, "seed onError", it) }) {
            try {
                val inserted = UserDirectory.seedDemoUsers()
                Log.i(TAG, "seed: inserted=$inserted total=${User.tms.size}")
                if (isDebuggable(app)) { NGomaChecks.init(app); NGomaChecks.run() }
            } catch (e: Exception) {
                Log.e(TAG, "seed failed", e)
            }
        }

        started = true
    }
}