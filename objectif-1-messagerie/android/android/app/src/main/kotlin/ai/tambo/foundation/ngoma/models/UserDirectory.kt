package ai.tambo.foundation.ngoma.models

import ai.tambo.tmodeler.field.operation.eq
import ai.tambo.tmodeler.field.operation.like
import ai.tambo.tmodeler.field.operation.unaryMinus
import ai.tambo.tmodeler.field.operation.unaryPlus
import ai.tambo.tmodeler.ms.ext.filter
import ai.tambo.tmodeler.ms.ext.lazy
import ai.tambo.tmodeler.scheduler.TmsScope
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import ai.tambo.foundation.ngoma.PasswordHasher

/** Real users receive directoryId values from this number upward. Seeds use 1 and 101-105. */
private const val REAL_ID_START = 1000L

/**
 * User-directory CRUD for the SI-M01 user module.
 * Every function requires the TmsScope context: call from inside TGate.data { }.
 * Ownership is always passed in from the active account session (sessionAccountId),
 * never from a caller-chosen directoryId.
 */
object UserDirectory {

    private fun now() = Clock.System.now().toLocalDateTime(TimeZone.UTC)

    /** Soft-deletes the account: inactive, so it leaves the directory, but its messages stay for the other person. */
    context(scope: TmsScope)
    fun deactivateAccount(accountId: String) {
        val user = findByAccountId(accountId) ?: return
        user.isActive_ = false
        user.updatedAt_ = now()
        user.save()
    }

    /** Fixed salt used when no account matches, so a failed login costs the same time. */
    private val DUMMY_SALT = PasswordHasher.newSalt()

    /** The active account with this email and password, or null. Same work either way. */
    context(scope: TmsScope)
    fun verifyLogin(identifier: String, password: String): User? {
        val user = findByAccountId(identifier.trim().lowercase())
        if (user == null || !user.isActive_ || user.passwordSalt_.isEmpty()) {
            PasswordHasher.hash(password, DUMMY_SALT)
            return null
        }
        return if (PasswordHasher.matches(password, user.passwordSalt_, user.passwordHash_)) user else null
    }

    /** Creates an active account keyed by its lowercase email. Returns null if the email is taken. */
    context(scope: TmsScope)
    fun createAccount(email: String, fullName: String, password: String): User? {
        val accountId = email.trim().lowercase()
        if (findByAccountId(accountId) != null) return null
        val salt = PasswordHasher.newSalt()
        val row = User().apply {
            accountId_ = accountId
            directoryId_ = nextRealDirectoryId()
            isSeed_ = false
            name_ = fullName.trim()
            email_ = accountId
            bio_ = ""
            isActive_ = true
            passwordSalt_ = salt
            passwordHash_ = PasswordHasher.hash(password, salt)
            createdAt_ = now()
            updatedAt_ = now()
        }
        row.save()
        return row
    }

    /** Finds the directory row for a Foundation account, or null. */
    context(scope: TmsScope)
    fun findByAccountId(accountId: String): User? {
        val t = User.tms.lambda
        return User.tms.with(t).lazy()
            .filter(t.accountId eq accountId)
            .build().firstOrNull()
    }

    /** Finds a row by its messaging/social directoryId, or null. */
    context(scope: TmsScope)
    fun findByDirectoryId(directoryId: Long): User? {
        val t = User.tms.lambda
        return User.tms.with(t).lazy()
            .filter(t.directoryId eq directoryId)
            .build().firstOrNull()
    }

    /**
     * Creates or updates the row for the signed-in account (session sync).
     * Creates at most one row per accountId; a repeat call updates it.
     */
    context(scope: TmsScope)
    fun upsertSessionUser(accountId: String, name: String, email: String): User {
        require(accountId.isNotBlank()) { "accountId is required" }
        val stamp = now()
        val existing = findByAccountId(accountId)
        if (existing != null) {
            existing.name_ = name
            existing.email_ = email
            existing.updatedAt_ = stamp
            existing.update()
            return existing
        }
        val created = User().apply {
            accountId_ = accountId
            directoryId_ = nextRealDirectoryId()
            isSeed_ = false
            name_ = name
            email_ = email
            isActive_ = true
            createdAt_ = stamp
            updatedAt_ = stamp
        }
        created.save()
        return created
    }

    /**
     * Updates name and bio of the signed-in account's own row.
     * Returns null if the session has no row. Blank names are ignored, as in the mock.
     */
    context(scope: TmsScope)
    fun updateOwnProfile(sessionAccountId: String, name: String?, bio: String?): User? {
        val user = findByAccountId(sessionAccountId) ?: return null
        name?.trim()?.takeIf { it.isNotEmpty() }?.let { user.name_ = it }
        bio?.let { user.bio_ = it.trim() }
        user.updatedAt_ = now()
        user.update()
        return user
    }

    /**
     * People search over active rows, sorted by name. Returns full rows, including email:
     * the caller must map to a DTO without email before it reaches Flutter.
     */
    context(scope: TmsScope)
    fun searchUsers(query: String): List<User> {
        val t = User.tms.lambda
        val pattern = "%${query.trim()}%"
        return User.tms.with(t).lazy()
            .filter((t.isActive eq true) and (t.name like pattern))
            .order(+t.name)
            .build().toList()
    }

    /** Active user by directoryId, or null. Missing and inactive users both return null. */
    context(scope: TmsScope)
    fun findActiveByDirectoryId(directoryId: Long): User? {
        val t = User.tms.lambda
        return User.tms.with(t).lazy()
            .filter((t.directoryId eq directoryId) and (t.isActive eq true))
            .build().firstOrNull()
    }
    /** Largest directoryId among real users, plus one. Seeds are excluded. */
    context(scope: TmsScope)
    private fun nextRealDirectoryId(): Long {
        val t = User.tms.lambda
        val top = User.tms.with(t).lazy()
            .filter(t.isSeed eq false)
            .order(-t.directoryId)
            .sub(1, 0)
            .build().firstOrNull()
        val current = top?.directoryId_ ?: (REAL_ID_START - 1)
        return maxOf(current + 1, REAL_ID_START)
    }
}

/** Directory view of a row. Email is excluded by design. Used by the channel and by the checks. */
fun User.toDirectoryMap(): Map<String, Any?> = mapOf(
    "directoryId" to directoryId_,
    "name" to name_,
    "bio" to bio_,
)