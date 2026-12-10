package com.example.core.security

import com.example.core.common.PhoneNumberNormalizer
import com.example.core.database.SscmDatabase
import com.example.core.database.entity.BlocklistEntity
import com.example.core.database.entity.UserRuleEntity
import com.example.core.database.entity.WhitelistEntity
import com.example.core.domain.model.RuleAction
import com.example.core.domain.model.UserRuleType
import com.example.core.domain.model.WhitelistTrustType
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupBlocklistItem(
    val numberOrPrefix: String,
    val isPrefix: Boolean = false,
    val label: String = "",
    val groupName: String = "Custom",
    val reason: String = "Imported",
    val expiresAt: Long? = null
)

@Serializable
data class BackupWhitelistItem(
    val number: String,
    val displayName: String,
    val trustType: String = WhitelistTrustType.CUSTOM.name,
    val priorityOverride: Boolean = true
)

@Serializable
data class BackupRuleItem(
    val name: String,
    val ruleType: String,
    val pattern: String,
    val action: String,
    val priority: Int = 100,
    val isEnabled: Boolean = true
)

@Serializable
data class SscmBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAt: Long,
    val blocklist: List<BackupBlocklistItem> = emptyList(),
    val whitelist: List<BackupWhitelistItem> = emptyList(),
    val rules: List<BackupRuleItem> = emptyList()
)

data class BackupImportSummary(
    val importedBlocklist: Int,
    val importedWhitelist: Int,
    val importedRules: Int,
    val skippedMalformed: Int
)

/**
 * Validates, exports, and restores user blocklist, whitelist, and custom rules.
 * Protects against malformed or oversized imported payloads.
 */
class BackupManager(private val database: SscmDatabase) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exportToJson(): String {
        val blocklist = database.blocklistDao().getActiveEntries().map {
            BackupBlocklistItem(
                numberOrPrefix = it.normalizedNumberOrPrefix,
                isPrefix = it.isPrefix,
                label = it.label,
                groupName = it.groupName,
                reason = it.reason,
                expiresAt = it.expiresAt
            )
        }
        val whitelist = database.whitelistDao().observeAll().firstOrNull().orEmpty()
            .map {
                BackupWhitelistItem(
                    number = it.normalizedNumber,
                    displayName = it.displayName,
                    trustType = it.trustType.name,
                    priorityOverride = it.priorityOverride
                )
            }
        val rules = database.userRuleDao().getEnabledRules().map {
            BackupRuleItem(
                name = it.name,
                ruleType = it.ruleType.name,
                pattern = it.pattern,
                action = it.action.name,
                priority = it.priority,
                isEnabled = it.isEnabled
            )
        }
        val payload = SscmBackupPayload(
            schemaVersion = 1,
            exportedAt = System.currentTimeMillis(),
            blocklist = blocklist,
            whitelist = whitelist,
            rules = rules
        )
        return json.encodeToString(payload)
    }

    suspend fun importFromJson(rawJson: String): Result<BackupImportSummary> {
        if (rawJson.length > MAX_IMPORT_BYTES) {
            return Result.failure(
                com.example.core.common.SscmLocalizedException(
                    com.example.R.string.msg_backup_too_large,
                    fallbackMessage = "Backup file exceeds safe 2MB limit."
                )
            )
        }
        val payload = runCatching { json.decodeFromString<SscmBackupPayload>(rawJson) }
            .getOrElse {
                return Result.failure(
                    com.example.core.common.SscmLocalizedException(
                        com.example.R.string.msg_backup_malformed,
                        fallbackMessage = "Malformed backup JSON."
                    )
                )
            }

        if (payload.schemaVersion !in 1..1) {
            return Result.failure(
                com.example.core.common.SscmLocalizedException(
                    com.example.R.string.msg_backup_unsupported_version,
                    formatArg = payload.schemaVersion,
                    fallbackMessage = "Unsupported backup schema version: ${payload.schemaVersion}"
                )
            )
        }

        val now = System.currentTimeMillis()
        var skipped = 0
        val validBlocks = mutableListOf<BlocklistEntity>()
        for (item in payload.blocklist.take(MAX_ITEMS_PER_LIST)) {
            val cleanPattern = item.numberOrPrefix.trim().take(32)
            if (cleanPattern.isEmpty()) {
                skipped++
                continue
            }
            val normalizedKey = if (item.isPrefix) {
                cleanPattern.filter { it.isDigit() || it == '+' }
            } else {
                val n = PhoneNumberNormalizer.normalize(cleanPattern)
                if (!n.isValid) {
                    skipped++
                    continue
                }
                n.e164
            }
            if (normalizedKey.isEmpty()) {
                skipped++
                continue
            }
            validBlocks += BlocklistEntity(
                normalizedNumberOrPrefix = normalizedKey,
                isPrefix = item.isPrefix,
                label = item.label.trim().take(80),
                groupName = item.groupName.trim().take(40).ifEmpty { "Custom" },
                reason = item.reason.trim().take(120).ifEmpty { "Imported" },
                expiresAt = item.expiresAt,
                createdAt = now,
                isActive = true
            )
        }

        val validWhites = mutableListOf<WhitelistEntity>()
        for (item in payload.whitelist.take(MAX_ITEMS_PER_LIST)) {
            val n = PhoneNumberNormalizer.normalize(item.number)
            if (!n.isValid) {
                skipped++
                continue
            }
            val trustType = runCatching { WhitelistTrustType.valueOf(item.trustType) }
                .getOrDefault(WhitelistTrustType.CUSTOM)
            validWhites += WhitelistEntity(
                normalizedNumber = n.e164,
                displayName = item.displayName.trim().take(80).ifEmpty { n.nationalDisplay },
                trustType = trustType,
                priorityOverride = item.priorityOverride,
                createdAt = now
            )
        }

        val validRules = mutableListOf<UserRuleEntity>()
        for (item in payload.rules.take(MAX_ITEMS_PER_LIST)) {
            val rType = runCatching { UserRuleType.valueOf(item.ruleType) }.getOrNull()
            val rAction = runCatching { RuleAction.valueOf(item.action) }.getOrNull()
            val cleanPattern = item.pattern.trim().take(40)
            if (rType == null || rAction == null || cleanPattern.isEmpty()) {
                skipped++
                continue
            }
            validRules += UserRuleEntity(
                name = item.name.trim().take(80).ifEmpty { "Imported Rule" },
                ruleType = rType,
                pattern = cleanPattern,
                action = rAction,
                priority = item.priority.coerceIn(1, 1000),
                isEnabled = item.isEnabled,
                createdAt = now
            )
        }

        if (validBlocks.isNotEmpty()) database.blocklistDao().upsertAll(validBlocks)
        if (validWhites.isNotEmpty()) database.whitelistDao().upsertAll(validWhites)
        if (validRules.isNotEmpty()) database.userRuleDao().upsertAll(validRules)

        return Result.success(
            BackupImportSummary(
                importedBlocklist = validBlocks.size,
                importedWhitelist = validWhites.size,
                importedRules = validRules.size,
                skippedMalformed = skipped
            )
        )
    }

    suspend fun deleteAllUserData() {
        database.callScreeningEventDao().deleteAll()
        database.blocklistDao().deleteAll()
        database.whitelistDao().deleteAll()
        database.spamReportDao().deleteAll()
        database.communityReportDao().deleteAll()
        database.numberReputationDao().deleteAll()
        database.phoneNumberDao().deleteAll()
        database.userRuleDao().deleteAll()
        database.databaseSyncDao().deleteAll()
    }

    companion object {
        private const val MAX_IMPORT_BYTES = 2 * 1024 * 1024
        private const val MAX_ITEMS_PER_LIST = 5000
    }
}
