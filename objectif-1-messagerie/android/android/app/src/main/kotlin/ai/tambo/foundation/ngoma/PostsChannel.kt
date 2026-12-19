package ai.tambo.foundation.ngoma

import ai.tambo.foundation.ngoma.models.Comment
import ai.tambo.foundation.ngoma.models.CommentLike
import ai.tambo.foundation.ngoma.models.Post
import ai.tambo.foundation.ngoma.models.PostLike
import ai.tambo.foundation.ngoma.models.User
import ai.tambo.foundation.ngoma.models.UserDirectory
import ai.tambo.tmodeler.field.operation.eq
import ai.tambo.tmodeler.ms.ext.filter
import ai.tambo.tmodeler.ms.ext.lazy
import ai.tambo.tmodeler.scheduler.TGate
import ai.tambo.tmodeler.scheduler.TmsScope
import android.app.Activity
import android.util.Log
import io.flutter.plugin.common.BinaryMessenger
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/** A failure the Flutter side can show. Its message is safe to display. */
class PostError(val code: String, message: String) : Exception(message)

/**
 * Native side of com.ngoma/posts: posts, comments and likes of signed-in accounts.
 * Ids are creation times in epoch milliseconds. Deletes are soft (isDeleted), so a
 * deleted comment keeps its place in the thread. Edit and delete are author only.
 * Likes are toggled with an active flag, so a row is never removed.
 */
class PostsChannel(private val activity: Activity) {

    /** Returns the account id of the signed-in user, or null when signed out. */
    var currentAccountId: (() -> String?)? = null

    fun attach(messenger: BinaryMessenger) {
        MethodChannel(messenger, CHANNEL).setMethodCallHandler { call, result -> handle(call, result) }
    }

    private fun handle(call: MethodCall, result: MethodChannel.Result) {
        when (call.method) {
            "feed" -> TGate.data { respond(result, call.method) { feed() } }
            "publish" -> TGate.data { respond(result, call.method) { publish(call, signedInUser()) } }
            "editPost" -> TGate.data { respond(result, call.method) { editPost(call, signedInUser()); null } }
            "removePost" -> TGate.data { respond(result, call.method) { removePost(call, signedInUser()); null } }
            "toggleLike" -> TGate.data { respond(result, call.method) { toggleLike(call, signedInUser()); null } }
            "addComment" -> TGate.data { respond(result, call.method) { addComment(call, signedInUser()) } }
            "editComment" -> TGate.data { respond(result, call.method) { editComment(call, signedInUser()); null } }
            "removeComment" -> TGate.data { respond(result, call.method) { removeComment(call, signedInUser()); null } }
            "toggleCommentLike" -> TGate.data { respond(result, call.method) { toggleCommentLike(call, signedInUser()); null } }
            else -> result.notImplemented()
        }
    }

    context(scope: TmsScope)
    private fun signedInUser(): User {
        val accountId = currentAccountId?.invoke() ?: throw PostError(CODE_AUTH_REQUIRED, "Connexion requise.")
        return UserDirectory.findByAccountId(accountId) ?: throw PostError(CODE_AUTH_REQUIRED, "Connexion requise.")
    }

    context(scope: TmsScope)
    private fun feed(): List<Map<String, Any?>> {
        val t = Post.tms.lambda
        return Post.tms.with(t).lazy()
            .filter(t.isDeleted eq false)
            .build()
            .sortedByDescending { it.createdAt_ }
            .map { postMap(it) }
    }

    context(scope: TmsScope)
    private fun publish(call: MethodCall, me: User): Map<String, Any?> {
        val caption = (call.argument<String>("caption") ?: "").trim()
        if (caption.isEmpty()) throw PostError(CODE_BAD_INPUT, "Légende vide.")
        val now = nowLocal()
        val post = Post().apply {
            author_ = me
            caption_ = caption
            createdAt_ = now
            updatedAt_ = now
            isEdited_ = false
            isDeleted_ = false
        }
        post.save()
        return postMap(post)
    }

    context(scope: TmsScope)
    private fun editPost(call: MethodCall, me: User) {
        val post = findPost(call.long("postId"))
        requireAuthor(post.author_, me)
        val caption = (call.argument<String>("caption") ?: "").trim()
        if (caption.isEmpty()) throw PostError(CODE_BAD_INPUT, "Légende vide.")
        post.caption_ = caption
        post.isEdited_ = true
        post.updatedAt_ = nowLocal()
        post.save()
    }

    context(scope: TmsScope)
    private fun removePost(call: MethodCall, me: User) {
        val post = findPost(call.long("postId"))
        requireAuthor(post.author_, me)
        post.isDeleted_ = true
        post.caption_ = ""
        post.updatedAt_ = nowLocal()
        post.save()
    }

    context(scope: TmsScope)
    private fun toggleLike(call: MethodCall, me: User) {
        val post = findPost(call.long("postId"))
        val t = PostLike.tms.lambda
        val mine = PostLike.tms.with(t).lazy()
            .filter(t.post eq post)
            .build()
            .firstOrNull { it.user_?.directoryId_ == me.directoryId_ }
        if (mine == null) {
            PostLike().apply {
                post_ = post
                user_ = me
                createdAt_ = nowLocal()
                active_ = true
            }.save()
        } else {
            mine.active_ = !mine.active_
            mine.save()
        }
    }

    context(scope: TmsScope)
    private fun addComment(call: MethodCall, me: User): Map<String, Any?> {
        val post = findPost(call.long("postId"))
        val text = (call.argument<String>("text") ?: "").trim()
        if (text.isEmpty()) throw PostError(CODE_BAD_INPUT, "Commentaire vide.")
        val parent = call.long("parentId")?.let { pid -> findComment(pid, post) }
        val now = nowLocal()
        val comment = Comment().apply {
            post_ = post
            author_ = me
            parent?.let { parent_ = it }
            content_ = text
            createdAt_ = now
            updatedAt_ = now
            isEdited_ = false
            isDeleted_ = false
        }
        comment.save()
        return commentMap(comment)
    }

    context(scope: TmsScope)
    private fun editComment(call: MethodCall, me: User) {
        val comment = findComment(call.long("commentId"), null)
        requireAuthor(comment.author_, me)
        val text = (call.argument<String>("text") ?: "").trim()
        if (text.isEmpty()) throw PostError(CODE_BAD_INPUT, "Commentaire vide.")
        comment.content_ = text
        comment.isEdited_ = true
        comment.updatedAt_ = nowLocal()
        comment.save()
    }

    context(scope: TmsScope)
    private fun removeComment(call: MethodCall, me: User) {
        val comment = findComment(call.long("commentId"), null)
        requireAuthor(comment.author_, me)
        comment.isDeleted_ = true
        comment.content_ = ""
        comment.updatedAt_ = nowLocal()
        comment.save()
    }

    context(scope: TmsScope)
    private fun toggleCommentLike(call: MethodCall, me: User) {
        val comment = findComment(call.long("commentId"), null)
        val t = CommentLike.tms.lambda
        val mine = CommentLike.tms.with(t).lazy()
            .filter(t.comment eq comment)
            .build()
            .firstOrNull { it.user_?.directoryId_ == me.directoryId_ }
        if (mine == null) {
            CommentLike().apply {
                comment_ = comment
                user_ = me
                createdAt_ = nowLocal()
                active_ = true
            }.save()
        } else {
            mine.active_ = !mine.active_
            mine.save()
        }
    }

    context(scope: TmsScope)
    private fun findPost(id: Long?): Post {
        val pid = id ?: throw PostError(CODE_BAD_INPUT, "Publication invalide.")
        val t = Post.tms.lambda
        return Post.tms.with(t).lazy()
            .filter(t.isDeleted eq false)
            .build()
            .firstOrNull { it.createdAt_.epochMillis() == pid }
            ?: throw PostError(CODE_NOT_FOUND, "Publication introuvable.")
    }

    /** A live comment with this id. When [post] is given, the comment must belong to that post. */
    context(scope: TmsScope)
    private fun findComment(id: Long?, post: Post?): Comment {
        val cid = id ?: throw PostError(CODE_BAD_INPUT, "Commentaire invalide.")
        val t = Comment.tms.lambda
        return Comment.tms.with(t).lazy()
            .filter(t.isDeleted eq false)
            .build()
            .firstOrNull { it.createdAt_.epochMillis() == cid && (post == null || it.post_ == post) }
            ?: throw PostError(CODE_NOT_FOUND, "Commentaire introuvable.")
    }

    context(scope: TmsScope)
    private fun commentsOf(post: Post): List<Comment> {
        val t = Comment.tms.lambda
        return Comment.tms.with(t).lazy()
            .filter(t.post eq post)
            .build()
            .sortedBy { it.createdAt_ }
    }

    context(scope: TmsScope)
    private fun postMap(post: Post): Map<String, Any?> {
        val likers = PostLike.tms.lambda
        val likes = PostLike.tms.with(likers).lazy()
            .filter(likers.post eq post)
            .build()
            .filter { it.active_ }
            .mapNotNull { it.user_?.directoryId_ }
        return mapOf(
            "id" to post.createdAt_.epochMillis(),
            "authorId" to post.author_?.directoryId_,
            "caption" to post.caption_,
            "time" to post.createdAt_.toInstant(TimeZone.UTC).toString(),
            "edited" to post.isEdited_,
            "likes" to likes,
            "comments" to commentsOf(post).map { commentMap(it) },
        )
    }

    context(scope: TmsScope)
    private fun commentMap(comment: Comment): Map<String, Any?> {
        val likers = CommentLike.tms.lambda
        val likes = CommentLike.tms.with(likers).lazy()
            .filter(likers.comment eq comment)
            .build()
            .filter { it.active_ }
            .mapNotNull { it.user_?.directoryId_ }
        return mapOf(
            "id" to comment.createdAt_.epochMillis(),
            "postId" to comment.post_?.createdAt_?.epochMillis(),
            "authorId" to comment.author_?.directoryId_,
            "text" to if (comment.isDeleted_) "" else comment.content_,
            "time" to comment.createdAt_.toInstant(TimeZone.UTC).toString(),
            "parentId" to comment.parent_?.createdAt_?.epochMillis(),
            "edited" to comment.isEdited_,
            "deleted" to comment.isDeleted_,
            "likes" to likes,
        )
    }

    private fun requireAuthor(owner: User?, me: User) {
        if (owner?.directoryId_ != me.directoryId_) {
            throw PostError(CODE_NOT_AUTHOR, "Action réservée à l'auteur.")
        }
    }

    private fun MethodCall.long(key: String): Long? = argument<Number>(key)?.toLong()

    private fun nowLocal(): LocalDateTime = Clock.System.now().toLocalDateTime(TimeZone.UTC)

    private fun LocalDateTime.epochMillis(): Long = this.toInstant(TimeZone.UTC).toEpochMilliseconds()

    private fun respond(result: MethodChannel.Result, tag: String, block: () -> Any?) {
        try {
            val value = block()
            activity.runOnUiThread { result.success(value) }
        } catch (e: PostError) {
            activity.runOnUiThread { result.error(e.code, e.message, null) }
        } catch (e: Exception) {
            Log.e(TAG, "$tag failed", e)
            activity.runOnUiThread { result.error(CODE_UNAVAILABLE, "Publication indisponible pour le moment.", null) }
        }
    }

    companion object {
        const val CHANNEL = "com.ngoma/posts"
        private const val TAG = "NGomaPosts"
        private const val CODE_BAD_INPUT = "POSTS_BAD_INPUT"
        private const val CODE_NOT_FOUND = "POSTS_NOT_FOUND"
        private const val CODE_AUTH_REQUIRED = "POSTS_AUTH_REQUIRED"
        private const val CODE_NOT_AUTHOR = "POSTS_NOT_AUTHOR"
        private const val CODE_UNAVAILABLE = "POSTS_UNAVAILABLE"
    }
}