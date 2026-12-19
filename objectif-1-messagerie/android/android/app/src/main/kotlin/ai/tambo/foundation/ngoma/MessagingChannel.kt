package ai.tambo.foundation.ngoma

import ai.tambo.foundation.ngoma.models.Conversation
import ai.tambo.foundation.ngoma.models.ConversationParticipant
import ai.tambo.foundation.ngoma.models.Message
import ai.tambo.foundation.ngoma.models.User
import ai.tambo.foundation.ngoma.models.UserDirectory
import ai.tambo.tmodeler.field.operation.eq
import ai.tambo.tmodeler.field.operation.unaryPlus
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

/**
 * Native side of com.ngoma/messaging (direct conversations between directory users).
 * Conversation and message ids are their creation time in milliseconds.
 *
 * Delete has two modes, as in WhatsApp:
 *  - for me: the message is hidden for the signed-in user only (hiddenFor);
 *  - for everyone: the author replaces it with a tombstone, within DELETE_EVERYONE_WINDOW_MS.
 * Edit is allowed to the author only, within EDIT_WINDOW_MS.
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
                    directMap(findOrCreateDirect(me, peer), peer)
                }
            }

            "loadMessages" -> TGate.data {
                respond(result, call.method) {
                    val me = signedInUser()
                    val conversation = findDirectById(call.argument<Number>("conversationId")?.toLong(), me)
                    loadMessagesMap(conversation, me)
                }
            }

            "sendMessage" -> TGate.data {
                respond(result, call.method) {
                    val me = signedInUser()
                    val conversation = findDirectById(call.argument<Number>("conversationId")?.toLong(), me)
                    val body = (call.argument<String>("text") ?: "").trim()
                    if (body.isEmpty()) throw MessagingError(CODE_BAD_INPUT, "Message vide.")
                    val message = Message().apply {
                        conversation_ = conversation
                        author_ = me
                        content_ = body
                        createdAt_ = nowLocal()
                    }
                    message.save()
                    messageMap(message, conversation, me)
                }
            }

            "editMessage" -> TGate.data {
                respond(result, call.method) {
                    val me = signedInUser()
                    val conversation = findDirectById(call.argument<Number>("conversationId")?.toLong(), me)
                    val message = findMessage(conversation, call.argument<Number>("messageId")?.toLong())
                    requireAuthor(message, me)
                    if (message.isDeleted_) throw MessagingError(CODE_BAD_INPUT, "Message supprimé, modification impossible.")
                    if (nowLocal().toEpochMillis() - message.createdAt_.toEpochMillis() > EDIT_WINDOW_MS) {
                        throw MessagingError(CODE_WINDOW_CLOSED, "Délai de modification dépassé (15 minutes).")
                    }
                    val body = (call.argument<String>("text") ?: "").trim()
                    if (body.isEmpty()) throw MessagingError(CODE_BAD_INPUT, "Message vide.")
                    message.content_ = body
                    message.editedAt_ = nowLocal()
                    message.save()
                    messageMap(message, conversation, me)
                }
            }

            "deleteMessage" -> TGate.data {
                respond(result, call.method) {
                    val me = signedInUser()
                    val conversation = findDirectById(call.argument<Number>("conversationId")?.toLong(), me)
                    val message = findMessage(conversation, call.argument<Number>("messageId")?.toLong())
                    val forEveryone = call.argument<Boolean>("forEveryone") ?: false
                    if (forEveryone) {
                        requireAuthor(message, me)
                        if (nowLocal().toEpochMillis() - message.createdAt_.toEpochMillis() > DELETE_EVERYONE_WINDOW_MS) {
                            throw MessagingError(CODE_WINDOW_CLOSED, "Suppression pour tous impossible après 24 heures.")
                        }
                        message.isDeleted_ = true
                        message.content_ = ""
                        message.save()
                    } else {
                        val hidden = hiddenIds(message).toMutableSet()
                        hidden.add(me.directoryId_.toString())
                        message.hiddenFor_ = hidden.joinToString(",")
                        message.save()
                    }
                    null
                }
            }

            "reactToMessage" -> TGate.data {
                respond(result, call.method) {
                    val me = signedInUser()
                    val conversation = findDirectById(call.argument<Number>("conversationId")?.toLong(), me)
                    val message = findMessage(conversation, call.argument<Number>("messageId")?.toLong())
                    val key = call.argument<String>("key")?.trim()?.takeIf { it.isNotEmpty() }
                    val mine = me.directoryId_.toString()
                    val entries = reactionEntries(message).filterNot { it.second == mine }.toMutableList()
                    if (key != null) entries.add(key to mine)
                    message.reactions_ = entries.joinToString(",") { "${it.first}|${it.second}" }
                    message.save()
                    messageMap(message, conversation, me)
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

        val now = nowLocal()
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

    /** The direct conversation whose id matches, if the signed-in user is one of its members. */
    context(scope: TmsScope)
    private fun findDirectById(conversationId: Long?, me: User): Conversation {
        val id = conversationId ?: throw MessagingError(CODE_BAD_INPUT, "Conversation invalide.")
        val ct = Conversation.tms.lambda
        val conv = Conversation.tms.with(ct).lazy()
            .filter(ct.kind eq "DIRECT")
            .build()
            .firstOrNull { it.createdAt_.toEpochMillis() == id }
            ?: throw MessagingError(CODE_UNREACHABLE, "Conversation introuvable.")
        if (!isMember(conv, me)) throw MessagingError(CODE_AUTH_REQUIRED, "Accès refusé.")
        return conv
    }

    context(scope: TmsScope)
    private fun isMember(conv: Conversation, me: User): Boolean {
        val pt = ConversationParticipant.tms.lambda
        return ConversationParticipant.tms.with(pt).lazy()
            .filter(pt.conversation eq conv)
            .build()
            .any { it.user_?.directoryId_ == me.directoryId_ }
    }

    /** The message with this id, from any conversation the caller has already been checked against. */
    context(scope: TmsScope)
    private fun findMessage(conversation: Conversation, messageId: Long?): Message {
        val id = messageId ?: throw MessagingError(CODE_BAD_INPUT, "Message invalide.")
        val mt = Message.tms.lambda
        return Message.tms.with(mt).lazy()
            .filter(mt.conversation eq conversation)
            .build()
            .firstOrNull { it.createdAt_.toEpochMillis() == id }
            ?: throw MessagingError(CODE_UNREACHABLE, "Message introuvable.")
    }

    private fun requireAuthor(message: Message, me: User) {
        if (message.author_?.directoryId_ != me.directoryId_) {
            throw MessagingError(CODE_NOT_AUTHOR, "Action réservée à l'auteur du message.")
        }
    }

    private fun hiddenIds(message: Message): Set<String> =
        message.hiddenFor_.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    context(scope: TmsScope)
    private fun loadMessagesMap(conversation: Conversation, me: User): List<Map<String, Any?>> {
        val mt = Message.tms.lambda
        val myId = me.directoryId_.toString()
        return Message.tms.with(mt).lazy()
            .filter(mt.conversation eq conversation)
            .order(+mt.createdAt)
            .build()
            .filter { myId !in hiddenIds(it) }
            .map { messageMap(it, conversation, me) }
    }

    private fun reactionEntries(message: Message): List<Pair<String, String>> =
        message.reactions_.split(",").mapNotNull { raw ->
            val cut = raw.lastIndexOf('|')
            if (cut <= 0) null else raw.substring(0, cut) to raw.substring(cut + 1)
        }.filter { it.second.isNotEmpty() }
    private fun messageMap(message: Message, conversation: Conversation, me: User): Map<String, Any?> {
        val author = message.author_
        return mapOf(
            "id" to message.createdAt_.toEpochMillis(),
            "clientMessageId" to null,
            "conversationId" to conversation.createdAt_.toEpochMillis(),
            "content" to if (message.isDeleted_) "" else message.content_,
            "type" to "text",
            "senderLabel" to (author?.name_ ?: ""),
            "isMine" to (author?.directoryId_ == me.directoryId_),
            "createdAt" to message.createdAt_.toInstant(TimeZone.UTC).toString(),
            "editedAt" to message.editedAt_?.toInstant(TimeZone.UTC)?.toString(),
            "isDeleted" to message.isDeleted_,
            "isForwarded" to false,
            "delivery" to "sent",
            "media" to null,
            "replyToId" to null,
            "replyTo" to null,
            "reactions" to reactionEntries(message).groupBy { it.first }.map { (key, users) ->
                mapOf("key" to key, "count" to users.size, "isMine" to users.any { it.second == me.directoryId_.toString() })
            },
        )
    }

    private fun directMap(conversation: Conversation, peer: User): Map<String, Any?> = mapOf(
        "id" to conversation.createdAt_.toEpochMillis(),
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
        "callMethods" to listOf("audio", "video"),
    )

    private fun nowLocal(): LocalDateTime = Clock.System.now().toLocalDateTime(TimeZone.UTC)

    private fun LocalDateTime.toEpochMillis(): Long = this.toInstant(TimeZone.UTC).toEpochMilliseconds()

    private fun respond(result: MethodChannel.Result, tag: String, block: () -> Any?) {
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
        private const val EDIT_WINDOW_MS = 15L * 60L * 1000L
        private const val DELETE_EVERYONE_WINDOW_MS = 24L * 60L * 60L * 1000L
        private const val CODE_BAD_INPUT = "MESSAGING_BAD_INPUT"
        private const val CODE_UNREACHABLE = "MESSAGING_UNREACHABLE"
        private const val CODE_AUTH_REQUIRED = "MESSAGING_AUTH_REQUIRED"
        private const val CODE_NOT_AUTHOR = "MESSAGING_NOT_AUTHOR"
        private const val CODE_WINDOW_CLOSED = "MESSAGING_WINDOW_CLOSED"
    }
}

class MessagingError(val code: String, message: String) : Exception(message)