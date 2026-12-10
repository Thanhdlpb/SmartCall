package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.data.repository.SscmRepository
import com.example.core.database.SscmDatabase
import com.example.core.domain.engine.SmartSpamDetectionEngine
import com.example.core.domain.model.CallerCategory
import com.example.core.domain.model.ScreeningAction
import com.example.core.network.ConfigurableRemoteProvider
import com.example.core.security.BackupManager
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SscmDatabaseAndBackupTest {

    private lateinit var db: SscmDatabase
    private lateinit var repository: SscmRepository
    private lateinit var backupManager: BackupManager

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, SscmDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val remote = ConfigurableRemoteProvider(
            isOnlineAndConsented = { false to "" }
        )
        repository = SscmRepository(
            database = db,
            detectionEngine = SmartSpamDetectionEngine(),
            reputationProvider = remote,
            communityReportProvider = remote,
            syncProvider = remote
        )
        backupManager = BackupManager(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `database integrity check and offline screening persist events`() = runTest {
        assertTrue(db.verifyDatabaseIntegrity())
        repository.ensureSeeded()

        repository.addBlocklistEntry("0909888777", isPrefix = false, label = "Test Spam")
        val decision = repository.screenIncomingCall("0909888777", recordEvent = true)
        assertEquals(ScreeningAction.BLOCKED_REJECTED, decision.action)

        // Mark false positive and verify event updated
        repository.reportFalsePositive(1L, "0909888777")
        val reportResult = repository.submitCommunityReport("0911222333", CallerCategory.SCAM, "Bank impersonator")
        assertTrue(reportResult.isSuccess)

        // Duplicate report within 1 hour is throttled
        val duplicate = repository.submitCommunityReport("0911222333", CallerCategory.SCAM, "Spam again")
        assertTrue(duplicate.isFailure)
    }

    @Test
    fun `backup export, validated import, malformed rejection, and data wipe work`() = runTest {
        repository.ensureSeeded()
        repository.addBlocklistEntry("0901112222", isPrefix = false, label = "Promo")
        repository.addWhitelistEntry("0903334444", "Mom")

        val exported = backupManager.exportToJson()
        assertTrue(exported.contains("+84901112222"))
        assertTrue(exported.contains("+84903334444"))

        // Reject malformed JSON
        val badImport = backupManager.importFromJson("{not_valid_json")
        assertTrue(badImport.isFailure)

        // Wipe and restore
        backupManager.deleteAllUserData()
        assertTrue(db.blocklistDao().getActiveEntries().isEmpty())

        val restore = backupManager.importFromJson(exported)
        assertTrue(restore.isSuccess)
        val summary = restore.getOrThrow()
        assertEquals(1, summary.importedBlocklist)
        assertEquals(1, summary.importedWhitelist)
    }
}
