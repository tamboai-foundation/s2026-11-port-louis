package ai.tambo.foundation.ngoma

import ai.tambo.foundation.ngoma.models.User
import ai.tambo.foundation.ngoma.models.UserDirectory
import ai.tambo.foundation.ngoma.models.toDirectoryMap
import ai.tambo.tmodeler.field.operation.eq
import ai.tambo.tmodeler.ms.ext.filter
import ai.tambo.tmodeler.ms.ext.lazy
import ai.tambo.tmodeler.scheduler.TmsScope
import android.util.Log

/**
 * Debug-only device checks for the SI-M01 security review.
 * Writes temporary rows and removes them. Called only from debuggable builds.
 */
object NGomaChecks {
    private const val TAG = "NGomaCheck"
    private const val PROBE_INACTIVE_ID = 990001L
    private const val PROBE_DUP_DIR_ID = 990002L

    private var evidence: java.io.File? = null

    /** Call once before run(). Truncates the evidence file so each run starts clean. */
    fun init(app: android.app.Application) {
        evidence = java.io.File(app.filesDir, "ngoma-checks.txt").also { it.writeText("") }
    }

    private fun report(line: String) {
        Log.i(TAG, line)
        runCatching { evidence?.appendText(line + "\n") }
    }

    context(scope: TmsScope)
    fun run() {
        checkSearchShape()    // 1.1
        checkInactiveHidden() // 1.2
        checkRealIds()        // 2.5
        checkGetUser()
        checkDuplicates()     // 3.1 and 3.2
    }

    context(scope: TmsScope)
    private fun checkGetUser() {
        val found = UserDirectory.findActiveByDirectoryId(101L)
        report("4.1 read101 found=${found != null} keys=${found?.toDirectoryMap()?.keys?.sorted()}")
        val missing = UserDirectory.findActiveByDirectoryId(999999L)
        report("4.2 read999999 found=${missing != null} expected=false")
        val probe = User().apply {
            accountId_ = "check:inactive-read"
            directoryId_ = 990003L
            isSeed_ = false
            name_ = "ZZInactiveRead"
            isActive_ = false
        }
        try {
            probe.save()
            report("4.3 readInactive found=${UserDirectory.findActiveByDirectoryId(990003L) != null} expected=false")
        } finally {
            runCatching { probe.delete() }
        }
    }
    context(scope: TmsScope)
    private fun checkSearchShape() {
        val rows = UserDirectory.searchUsers("")
        val keys = rows.firstOrNull()?.toDirectoryMap()?.keys?.sorted()
        val emailExposed = rows.any { it.toDirectoryMap().containsKey("email") }
        report("1.1 keys=$keys emailExposed=$emailExposed rows=${rows.size}")
    }

    context(scope: TmsScope)
    private fun checkInactiveHidden() {
        val marker = "ZZCheckInactive"
        val probe = User().apply {
            accountId_ = "check:inactive"
            directoryId_ = PROBE_INACTIVE_ID
            isSeed_ = false
            name_ = marker
            isActive_ = false
        }
        try {
            val probeReturn = probe.save()
            report("1.2 validInsertReturn=$probeReturn")
            val visible = UserDirectory.searchUsers(marker).size
            report("1.2 inactive visible=$visible expected=0")
        } catch (e: Exception) {
            report("1.2 failed: ${e.message}")
        } finally {
            runCatching { probe.delete() }
        }
    }

    context(scope: TmsScope)
    private fun checkRealIds() {
        val a = UserDirectory.upsertSessionUser("check:real-a", "Check A", "a@check.invalid")
        val b = UserDirectory.upsertSessionUser("check:real-b", "Check B", "b@check.invalid")
        try {
            val ids = listOf(a.directoryId_, b.directoryId_)
            report("2.5 ids=$ids distinct=${ids.distinct().size == 2} minOk=${ids.min() >= 1000L}")
        } finally {
            runCatching { a.delete() }
            runCatching { b.delete() }
        }
    }

    context(scope: TmsScope)
    private fun checkDuplicates() {
        val t = User.tms.lambda

        val accBefore = User.tms.with(t).lazy().filter(t.accountId eq "seed:101").build().size
        val dupAccount = User().apply {
            accountId_ = "seed:101"
            directoryId_ = PROBE_DUP_DIR_ID
            name_ = "dup-account"
        }
        val accOutcome = runCatching { dupAccount.save() }
        val accAfter = User.tms.with(t).lazy().filter(t.accountId eq "seed:101").build().size
        report("3.1 threw=${accOutcome.isFailure} saveReturn=${accOutcome.getOrNull()} error=${accOutcome.exceptionOrNull()?.javaClass?.simpleName} rowsBefore=$accBefore rowsAfter=$accAfter")
        runCatching { dupAccount.delete() }

        val dirBefore = User.tms.with(t).lazy().filter(t.directoryId eq 101L).build().size
        val dupDirectory = User().apply {
            accountId_ = "check:dupdir"
            directoryId_ = 101L
            name_ = "dup-directory"
        }
        val dirOutcome = runCatching { dupDirectory.save() }
        val dirAfter = User.tms.with(t).lazy().filter(t.directoryId eq 101L).build().size
        report("3.2 threw=${dirOutcome.isFailure} saveReturn=${dirOutcome.getOrNull()} error=${dirOutcome.exceptionOrNull()?.javaClass?.simpleName} rowsBefore=$dirBefore rowsAfter=$dirAfter")
        runCatching { dupDirectory.delete() }
    }
}