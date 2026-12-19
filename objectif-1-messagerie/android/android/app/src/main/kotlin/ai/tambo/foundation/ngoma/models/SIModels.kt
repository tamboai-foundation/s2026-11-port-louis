
package ai.tambo.foundation.ngoma.models

import ai.tambo.tmodeler.field.advanced.BoolField
import ai.tambo.tmodeler.field.advanced.ListField
import ai.tambo.tmodeler.field.advanced.ModelField
import ai.tambo.tmodeler.field.common.TextField
import ai.tambo.tmodeler.field.common.IntField
import ai.tambo.tmodeler.field.advanced.TimeField
import ai.tambo.tmodeler.field.media.FileField
import ai.tambo.tmodeler.model.TMignore
import ai.tambo.tmodeler.model.TModel
import ai.tambo.tmodeler.ms.Tms

// 1. User profile: identity remains linked to the existing account system.
class User : TModel<User>() {
    var accountId = TextField().unique()
    var directoryId = IntField().unique()          // messaging/social ID (seed 1, 101-105; real users from 1000)
    var isSeed = BoolField().default(false)        // true only for demo/seed rows
    var name = TextField().default("")
    var bio = TextField().default("")
    var email = TextField().default("")
    var passwordHash = TextField().default("")
    var passwordSalt = TextField().default("")
    var photo = FileField()
    var isActive = BoolField().default(true)
    var createdAt = TimeField()
    var updatedAt = TimeField()

    @TMignore var accountId_ by accountId
    @TMignore var directoryId_ by directoryId
    @TMignore var isSeed_ by isSeed
    @TMignore var name_ by name
    @TMignore var bio_ by bio
    @TMignore var email_ by email
    @TMignore var passwordHash_ by passwordHash
    @TMignore var passwordSalt_ by passwordSalt
    @TMignore var photo_ by photo
    @TMignore var isActive_ by isActive
    @TMignore var createdAt_ by createdAt
    @TMignore var updatedAt_ by updatedAt

    companion object {
        val tms by lazy { Tms(User::class) }
    }
}

// 2. Conversation
class Conversation : TModel<Conversation>() {
    var title = TextField().default("")
    var kind = TextField().default("DIRECT")
    var createdAt = TimeField()
    var updatedAt = TimeField()

    @TMignore var title_ by title
    @TMignore var kind_ by kind
    @TMignore var createdAt_ by createdAt
    @TMignore var updatedAt_ by updatedAt

    companion object {
        val tms by lazy { Tms(Conversation::class) }
    }
}

// 3. Conversation membership and per-user settings.
class ConversationParticipant : TModel<ConversationParticipant>() {
    var conversation = ModelField(Conversation::class)
    var user = ModelField(User::class)
    var joinedAt = TimeField()
    var muted = BoolField().default(false)
    var archived = BoolField().default(false)
    var pinned = BoolField().default(false)
    var lastReadAt = TimeField()

    @TMignore var conversation_ by conversation
    @TMignore var user_ by user
    @TMignore var joinedAt_ by joinedAt
    @TMignore var muted_ by muted
    @TMignore var archived_ by archived
    @TMignore var pinned_ by pinned
    @TMignore var lastReadAt_ by lastReadAt

    companion object {
        val tms by lazy { Tms(ConversationParticipant::class) }
    }
}

// 4. Messages belong to a conversation and have an author.
class Message : TModel<Message>() {
    var conversation = ModelField(Conversation::class)
    var author = ModelField(User::class)
    var replyTo = ModelField(Message::class).nullable()
    var hiddenFor = TextField().default("")
    var content = TextField().default("")
    var media = ListField(Media::class)
    var createdAt = TimeField()
    var editedAt = TimeField()
    var isDeleted = BoolField().default(false)

    @TMignore var conversation_ by conversation
    @TMignore var author_ by author
    @TMignore var replyTo_ by replyTo
    @TMignore var hiddenFor_ by hiddenFor
    var reactions = TextField().default("")
    @TMignore var reactions_ by reactions
    @TMignore var content_ by content
    @TMignore var media_ by media
    @TMignore var createdAt_ by createdAt
    @TMignore var editedAt_ by editedAt
    @TMignore var isDeleted_ by isDeleted

    companion object {
        val tms by lazy { Tms(Message::class) }
    }
}

// 5. Posts
class Post : TModel<Post>() {
    var author = ModelField(User::class)
    var caption = TextField().default("")
    var media = ListField(Media::class)
    var createdAt = TimeField()
    var updatedAt = TimeField()
    var isEdited = BoolField().default(false)
    var isDeleted = BoolField().default(false)

    @TMignore var author_ by author
    @TMignore var caption_ by caption
    @TMignore var media_ by media
    @TMignore var createdAt_ by createdAt
    @TMignore var updatedAt_ by updatedAt
    @TMignore var isEdited_ by isEdited
    @TMignore var isDeleted_ by isDeleted

    companion object {
        val tms by lazy { Tms(Post::class) }
    }
}

// 6. Comments and replies.
class Comment : TModel<Comment>() {
    var post = ModelField(Post::class)
    var author = ModelField(User::class)
    var parent = ModelField(Comment::class).nullable()
    var content = TextField().default("")
    var createdAt = TimeField()
    var updatedAt = TimeField()
    var isEdited = BoolField().default(false)
    var isDeleted = BoolField().default(false)

    @TMignore var post_ by post
    @TMignore var author_ by author
    @TMignore var parent_ by parent
    @TMignore var content_ by content
    @TMignore var createdAt_ by createdAt
    @TMignore var updatedAt_ by updatedAt
    @TMignore var isEdited_ by isEdited
    @TMignore var isDeleted_ by isDeleted

    companion object {
        val tms by lazy { Tms(Comment::class) }
    }
}

// 7. Post likes.
class PostLike : TModel<PostLike>() {
    var active = BoolField().default(true)
    @TMignore var active_ by active
    var post = ModelField(Post::class)
    var user = ModelField(User::class)
    var createdAt = TimeField()

    @TMignore var post_ by post
    @TMignore var user_ by user
    @TMignore var createdAt_ by createdAt

    companion object {
        val tms by lazy { Tms(PostLike::class) }
    }
}

// 8. Comment likes.
class CommentLike : TModel<CommentLike>() {
    var active = BoolField().default(true)
    @TMignore var active_ by active
    var comment = ModelField(Comment::class)
    var user = ModelField(User::class)
    var createdAt = TimeField()

    @TMignore var comment_ by comment
    @TMignore var user_ by user
    @TMignore var createdAt_ by createdAt

    companion object {
        val tms by lazy { Tms(CommentLike::class) }
    }
}

// 9. Shared media references. Store files through TModeler, not as byte arrays.
class Media : TModel<Media>() {
    var file = FileField()
    var type = TextField().default("")
    var label = TextField().default("")
    var createdAt = TimeField()

    @TMignore var file_ by file
    @TMignore var type_ by type
    @TMignore var label_ by label
    @TMignore var createdAt_ by createdAt

    companion object {
        val tms by lazy { Tms(Media::class) }
    }
}

class MessageReaction : TModel<MessageReaction>() {
    var message = ModelField(Message::class)
    var user = ModelField(User::class)
    var emoji = TextField().default("")

    @TMignore var message_ by message
    @TMignore var user_ by user
    @TMignore var emoji_ by emoji

    companion object {
        val tms by lazy { Tms(MessageReaction::class) }
    }
}
