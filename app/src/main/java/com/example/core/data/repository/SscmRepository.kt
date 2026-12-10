package com.example.core.data.repository

import com.example.R
import com.example.core.common.PhoneNumberNormalizer
import com.example.core.common.SscmLocalizedException
import com.example.core.database.SscmDatabase
import com.example.core.database.SscmDatabaseSeeder
import com.example.core.database.entity.AppSettingsEntity
import com.example.core.database.entity.BlocklistEntity
import com.example.core.database.entity.CallScreeningEventEntity
import com.example.core.database.entity.CommunityReportEntity
import com.example.core.database.entity.DatabaseSyncEntity
import com.example.core.database.entity.NumberReputationEntity
import com.example.core.database.entity.PhoneNumberEntity
import com.example.core.database.entity.SpamReportEntity
import com.example.core.database.entity.UserRuleEntity
import com.example.core.database.entity.WhitelistEntity
import com.example.core.domain.engine.DetectionInput
import com.example.core.domain.engine.SmartSpamDetectionEngine
import com.example.core.domain.model.CallerCategory
import com.example.core.domain.model.IdentitySourceType
import com.example.core.domain.model.LookupResult
import com.example.core.domain.model.RuleAction
import com.example.core.domain.model.ScreeningAction
import com.example.core.domain.model.ScreeningDecision
import com.example.core.domain.model.UserRuleType
import com.example.core.domain.model.WhitelistTrustType
import com.example.core.network.CommunityReportPayload
import com.example.core.network.CommunityReportProvider
import com.example.core.network.ProviderResult
import com.example.core.network.SpamDatabaseSyncProvider
import com.example.core.network.SpamReputationProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

class SscmRepository(
    private val database: SscmDatabase,
    private val detectionEngine: SmartSpamDetectionEngine,
    private val reputationProvider: SpamReputationProvider,
    private val communityReportProvider: CommunityReportProvider,
    private val syncProvider: SpamDatabaseSyncProvider
) {
    private val phoneDao = database.phoneNumberDao()
    private val reputationDao = database.numberReputationDao()
    private val blocklistDao = database.blocklistDao()
    private val whitelistDao = database.whitelistDao()
    private val eventDao = database.callScreeningEventDao()
    private val ruleDao = database.userRuleDao()
    private val spamReportDao = database.spamReportDao()
    private val communityReportDao = database.communityReportDao()
    private val syncDao = database.databaseSyncDao()
    private val settingsDao = database.appSettingsDao()

    val settingsFlow: Flow<AppSettingsEntity> = settingsDao.observeSettings()
        .map { it ?: AppSettingsEntity() }

    val recentEventsFlow: Flow<List<CallScreeningEventEntity>> = eventDao.observeAll()
    val latestAlertsFlow: Flow<List<CallScreeningEventEntity>> = eventDao.observeRecent(10)
    val totalScreenedFlow: Flow<Int> = eventDao.observeTotalCount()
    val blockedCountFlow: Flow<Int> = eventDao.observeCountByActions(
        listOf(ScreeningAction.BLOCKED_REJECTED, ScreeningAction.BLOCKED_SILENT)
    )
    val spamDetectedCountFlow: Flow<Int> = eventDao.observeCountByCategories(
        listOf(
            CallerCategory.SCAM,
            CallerCategory.CONFIRMED_SPAM,
            CallerCategory.SUSPECTED_SPAM,
            CallerCategory.TELEMARKETING
        )
    )
    val blocklistFlow: Flow<List<BlocklistEntity>> = blocklistDao.observeAll()
    val whitelistFlow: Flow<List<WhitelistEntity>> = whitelistDao.observeAll()
    val whitelistCountFlow: Flow<Int> = whitelistDao.observeCount()
    val rulesFlow: Flow<List<UserRuleEntity>> = ruleDao.observeAll()
    val reputationsFlow: Flow<List<NumberReputationEntity>> = reputationDao.observeAll()
    val reputationCountFlow: Flow<Int> = reputationDao.observeCount()
    val communityReportsFlow: Flow<List<CommunityReportEntity>> = communityReportDao.observeAll()
    val syncLogsFlow: Flow<List<DatabaseSyncEntity>> = syncDao.observeAll()

    suspend fun ensureSeeded() {
        SscmDatabaseSeeder.ensureInitialized(database)
    }

    suspend fun getSettings(): AppSettingsEntity {
        ensureSeeded()
        return settingsDao.getSettings() ?: AppSettingsEntity()
    }

    suspend fun updateSettings(transform: (AppSettingsEntity) -> AppSettingsEntity) {
        val current = getSettings()
        val updated = transform(current).copy(updatedAt = System.currentTimeMillis())
        settingsDao.upsert(updated)
    }

    /**
     * Local-only, zero-network call evaluation for CallScreeningService and dry-run testing.
     */
    suspend fun screenIncomingCall(
        rawNumber: String?,
        recordEvent: Boolean = true
    ): ScreeningDecision {
        val now = System.currentTimeMillis()
        val normalized = PhoneNumberNormalizer.normalize(rawNumber)
        val settings = getSettings()

        val whitelistMatch = if (!normalized.isHiddenOrPrivate && normalized.isValid) {
            whitelistDao.findByNumber(normalized.e164)
        } else null

        val activeBlocks = blocklistDao.getActiveEntries()
        val reputation = if (!normalized.isHiddenOrPrivate && normalized.isValid) {
            reputationDao.getByNumber(normalized.e164)
        } else null

        val enabledRules = ruleDao.getEnabledRules()
        val recentCount = if (!normalized.isHiddenOrPrivate && normalized.isValid) {
            eventDao.countRecentCallsFromNumber(normalized.e164, now - 15 * 60 * 1000L)
        } else 0

        val decision = detectionEngine.evaluate(
            DetectionInput(
                rawNumber = rawNumber,
                normalized = normalized,
                settings = settings,
                whitelistMatch = whitelistMatch,
                blocklistEntries = activeBlocks,
                reputation = reputation,
                enabledRules = enabledRules,
                recentCallCount15Min = recentCount,
                nowMs = now
            )
        )

        if (recordEvent) {
            if (!normalized.isHiddenOrPrivate && normalized.isValid) {
                phoneDao.upsert(
                    PhoneNumberEntity(
                        normalizedNumber = normalized.e164,
                        displayNumber = normalized.nationalDisplay,
                        countryCode = normalized.countryCode,
                        regionLabel = normalized.regionLabel,
                        carrierHint = normalized.carrierHint,
                        numberType = normalized.numberType.name,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
            eventDao.insert(
                CallScreeningEventEntity(
                    rawNumber = rawNumber.orEmpty().ifBlank { "Private / Unavailable" },
                    normalizedNumber = decision.classification.normalizedNumber,
                    screeningAction = decision.action,
                    classificationCategory = decision.classification.category,
                    confidenceScore = decision.classification.confidenceScore,
                    reasonCodesCsv = decision.classification.reasonCodes.joinToString(",") { it.name },
                    identityType = decision.classification.identityType,
                    callerName = decision.classification.callerLabel,
                    timestamp = now
                )
            )
        }

        return decision
    }

    suspend fun lookupNumber(rawNumber: String, allowExternalQuery: Boolean): LookupResult {
        val normalized = PhoneNumberNormalizer.normalize(rawNumber)
        val settings = getSettings()
        var externalChecked = false
        var externalNote: String? = null

        if (allowExternalQuery && settings.onlineLookupEnabled && settings.privacyConsentGiven && normalized.isValid) {
            when (val remote = reputationProvider.lookupReputation(normalized.e164)) {
                is ProviderResult.Success -> {
                    externalChecked = true
                    remote.data?.let { rec ->
                        reputationDao.upsert(
                            NumberReputationEntity(
                                normalizedNumber = rec.normalizedNumber,
                                category = rec.category,
                                confidenceScore = rec.confidenceScore,
                                reportCount = rec.reportCount,
                                scamReports = if (rec.category == CallerCategory.SCAM) rec.reportCount else 0,
                                telemarketingReports = if (rec.category == CallerCategory.TELEMARKETING) rec.reportCount else 0,
                                dataSource = "Remote Provider (${rec.schemaVersion})",
                                identityType = rec.identityType,
                                callerLabel = rec.callerLabel,
                                lastVerifiedAt = System.currentTimeMillis()
                            )
                        )
                    }
                    externalNote = if (remote.data == null) "No external reports found" else "Synced from external provider"
                }
                is ProviderResult.OfflineOrUnconfigured -> {
                    externalNote = remote.reason
                }
                is ProviderResult.RateLimited -> {
                    externalNote = "Rate limited; showing local intelligence"
                }
                is ProviderResult.Error -> {
                    externalNote = "External lookup unavailable (${remote.message}); showing local intelligence"
                }
            }
        }

        val decision = screenIncomingCall(rawNumber, recordEvent = false)
        val isWhite = normalized.isValid && whitelistDao.findByNumber(normalized.e164) != null
        val activeBlocks = blocklistDao.getActiveEntries()
        val isBlack = activeBlocks.any {
            if (it.isPrefix) PhoneNumberNormalizer.matchesPrefix(normalized.e164, it.normalizedNumberOrPrefix)
            else it.normalizedNumberOrPrefix == normalized.e164
        }

        return LookupResult(
            normalized = normalized,
            classification = decision.classification,
            isWhitelisted = isWhite,
            isBlacklisted = isBlack,
            externalChecked = externalChecked,
            externalStatusNote = externalNote
        )
    }

    suspend fun addBlocklistEntry(
        rawOrPrefix: String,
        isPrefix: Boolean,
        label: String,
        groupName: String = "Custom",
        reason: String = "Manual Block",
        durationHours: Int? = null
    ): Result<Unit> {
        val trimmed = rawOrPrefix.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(
                SscmLocalizedException(R.string.msg_empty_number_or_prefix, fallbackMessage = "Number or prefix cannot be empty.")
            )
        }

        val key = if (isPrefix) {
            val cleaned = trimmed.filter { it.isDigit() || it == '+' }
            if (cleaned.length < 2) {
                return Result.failure(
                    SscmLocalizedException(R.string.msg_prefix_too_short, fallbackMessage = "Prefix must have at least 2 characters.")
                )
            }
            cleaned
        } else {
            val norm = PhoneNumberNormalizer.normalize(trimmed)
            if (!norm.isValid) {
                return Result.failure(
                    SscmLocalizedException(R.string.msg_invalid_phone_format, fallbackMessage = "Invalid phone number format.")
                )
            }
            norm.e164
        }

        val now = System.currentTimeMillis()
        val expiresAt = durationHours?.let { now + it * 3600_000L }
        blocklistDao.upsert(
            BlocklistEntity(
                normalizedNumberOrPrefix = key,
                isPrefix = isPrefix,
                label = label.trim().ifEmpty { key },
                groupName = groupName,
                reason = reason,
                expiresAt = expiresAt,
                createdAt = now,
                isActive = true
            )
        )
        return Result.success(Unit)
    }

    suspend fun removeBlocklistByIds(ids: List<Long>) {
        if (ids.isNotEmpty()) blocklistDao.deleteByIds(ids)
    }

    suspend fun removeBlocklistByNumber(number: String) {
        blocklistDao.deleteByNumber(number)
    }

    suspend fun addWhitelistEntry(
        rawNumber: String,
        displayName: String,
        trustType: WhitelistTrustType = WhitelistTrustType.CUSTOM,
        priorityOverride: Boolean = true
    ): Result<Unit> {
        val norm = PhoneNumberNormalizer.normalize(rawNumber)
        if (!norm.isValid) {
            return Result.failure(
                SscmLocalizedException(R.string.msg_invalid_phone_format, fallbackMessage = "Invalid phone number format.")
            )
        }
        whitelistDao.upsert(
            WhitelistEntity(
                normalizedNumber = norm.e164,
                displayName = displayName.trim().ifEmpty { norm.nationalDisplay },
                trustType = trustType,
                priorityOverride = priorityOverride,
                createdAt = System.currentTimeMillis()
            )
        )
        // Ensure whitelisted number is not also in exact blocklist
        blocklistDao.deleteByNumber(norm.e164)
        return Result.success(Unit)
    }

    suspend fun removeWhitelistByIds(ids: List<Long>) {
        if (ids.isNotEmpty()) whitelistDao.deleteByIds(ids)
    }

    suspend fun submitCommunityReport(
        rawNumber: String,
        category: CallerCategory,
        comment: String
    ): Result<String> {
        val norm = PhoneNumberNormalizer.normalize(rawNumber)
        if (!norm.isValid) {
            return Result.failure(
                SscmLocalizedException(R.string.msg_invalid_phone_format, fallbackMessage = "Invalid phone number.")
            )
        }

        val now = System.currentTimeMillis()
        // Duplicate prevention: disallow reporting same number more than once within 1 hour locally
        val dupCount = communityReportDao.countRecentDuplicate(norm.e164, now - 3600_000L)
        if (dupCount > 0) {
            return Result.failure(
                SscmLocalizedException(R.string.msg_duplicate_report_throttled, fallbackMessage = "Duplicate report throttled for this number.")
            )
        }

        val clientHash = sha256Short("${norm.e164}:${now / 3600_000L}")
        spamReportDao.insert(
            SpamReportEntity(
                normalizedNumber = norm.e164,
                category = category,
                reasonCode = "USER_REPORT_${category.name}",
                notes = comment.take(280),
                reporterType = "LOCAL_USER",
                createdAt = now,
                synced = false
            )
        )

        val existingRep = reputationDao.getByNumber(norm.e164)
        val newReportCount = (existingRep?.reportCount ?: 0) + 1
        val newScam = (existingRep?.scamReports ?: 0) + if (category == CallerCategory.SCAM) 1 else 0
        val newTele = (existingRep?.telemarketingReports ?: 0) + if (category == CallerCategory.TELEMARKETING) 1 else 0
        val baseConfidence = when {
            category == CallerCategory.SCAM && newReportCount >= 2 -> 0.92f
            category == CallerCategory.SCAM -> 0.80f
            newReportCount >= 3 -> 0.85f
            else -> 0.72f
        }

        reputationDao.upsert(
            NumberReputationEntity(
                normalizedNumber = norm.e164,
                category = category,
                confidenceScore = maxOf(existingRep?.confidenceScore ?: 0f, baseConfidence),
                reportCount = newReportCount,
                scamReports = newScam,
                telemarketingReports = newTele,
                falsePositiveReports = existingRep?.falsePositiveReports ?: 0,
                dataSource = "Local & Community Reports",
                identityType = IdentitySourceType.COMMUNITY_REPORTED,
                callerLabel = existingRep?.callerLabel ?: comment.trim().take(48).ifEmpty { null },
                lastVerifiedAt = now
            )
        )

        val settings = getSettings()
        var syncStatus = "AGGREGATED"
        if (settings.onlineLookupEnabled && settings.privacyConsentGiven) {
            val remoteRes = communityReportProvider.submitReport(
                CommunityReportPayload(
                    normalizedNumber = norm.e164,
                    category = category,
                    comment = comment,
                    clientHash = clientHash,
                    timestampMs = now
                )
            )
            if (remoteRes is ProviderResult.Success) {
                syncStatus = "VERIFIED"
            }
        }

        communityReportDao.insert(
            CommunityReportEntity(
                normalizedNumber = norm.e164,
                category = category,
                comment = comment.take(280),
                clientHash = clientHash,
                status = syncStatus,
                createdAt = now
            )
        )
        return Result.success(syncStatus)
    }

    suspend fun reportFalsePositive(eventId: Long?, rawNumber: String, note: String = "User reported safe"): Result<Unit> {
        val norm = PhoneNumberNormalizer.normalize(rawNumber)
        if (!norm.isValid) {
            return Result.failure(
                SscmLocalizedException(R.string.msg_invalid_phone_format, fallbackMessage = "Invalid number.")
            )
        }
        val now = System.currentTimeMillis()
        eventId?.let { eventDao.markFalsePositive(it) }

        spamReportDao.insert(
            SpamReportEntity(
                normalizedNumber = norm.e164,
                category = CallerCategory.SAFE,
                reasonCode = "FALSE_POSITIVE_CORRECTION",
                notes = note.take(280),
                reporterType = "FALSE_POSITIVE_CORRECTION",
                createdAt = now
            )
        )

        val existing = reputationDao.getByNumber(norm.e164)
        if (existing != null) {
            val fpCount = existing.falsePositiveReports + 1
            val adjusted = (existing.confidenceScore - 0.30f).coerceAtLeast(0.1f)
            reputationDao.upsert(
                existing.copy(
                    category = if (adjusted < 0.4f) CallerCategory.SAFE else existing.category,
                    confidenceScore = adjusted,
                    falsePositiveReports = fpCount,
                    lastVerifiedAt = now
                )
            )
        }
        return Result.success(Unit)
    }

    suspend fun addCustomRule(
        name: String,
        ruleType: UserRuleType,
        pattern: String,
        action: RuleAction
    ): Result<Unit> {
        val cleanName = name.trim()
        val cleanPattern = pattern.trim()
        if (cleanName.isEmpty() || cleanPattern.isEmpty()) {
            return Result.failure(
                SscmLocalizedException(R.string.msg_rule_name_pattern_required, fallbackMessage = "Rule name and pattern are required.")
            )
        }
        ruleDao.upsert(
            UserRuleEntity(
                name = cleanName,
                ruleType = ruleType,
                pattern = cleanPattern,
                action = action,
                priority = 50,
                isEnabled = true,
                createdAt = System.currentTimeMillis()
            )
        )
        return Result.success(Unit)
    }

    suspend fun toggleRule(id: Long, enabled: Boolean) = ruleDao.setEnabled(id, enabled)
    suspend fun deleteRule(id: Long) = ruleDao.deleteById(id)
    suspend fun deleteEvent(id: Long) = eventDao.deleteById(id)

    suspend fun runMaintenanceAndSync() {
        val now = System.currentTimeMillis()
        blocklistDao.purgeExpired(now)
        val settings = getSettings()
        if (!settings.autoSyncEnabled || !settings.privacyConsentGiven) {
            syncDao.upsert(
                DatabaseSyncEntity(
                    providerId = syncProvider.providerId,
                    lastSyncAt = now,
                    syncedRecordCount = 0,
                    status = "OFFLINE_SKIPPED",
                    errorMessage = "Auto-sync disabled or no consent"
                )
            )
            return
        }
        when (val result = syncProvider.fetchUpdates(now - 7 * 86_400_000L)) {
            is ProviderResult.Success -> {
                val entities = result.data.records.map {
                    NumberReputationEntity(
                        normalizedNumber = it.normalizedNumber,
                        category = it.category,
                        confidenceScore = it.confidenceScore,
                        reportCount = it.reportCount,
                        scamReports = 0,
                        telemarketingReports = 0,
                        dataSource = "Sync (${it.schemaVersion})",
                        identityType = it.identityType,
                        callerLabel = it.callerLabel,
                        lastVerifiedAt = result.data.syncedAtMs
                    )
                }
                if (entities.isNotEmpty()) reputationDao.upsertAll(entities)
                syncDao.upsert(
                    DatabaseSyncEntity(
                        providerId = syncProvider.providerId,
                        lastSyncAt = now,
                        syncedRecordCount = entities.size,
                        status = "SUCCESS"
                    )
                )
            }
            is ProviderResult.OfflineOrUnconfigured -> {
                syncDao.upsert(
                    DatabaseSyncEntity(
                        providerId = syncProvider.providerId,
                        lastSyncAt = now,
                        syncedRecordCount = 0,
                        status = "OFFLINE_SKIPPED",
                        errorMessage = result.reason
                    )
                )
            }
            is ProviderResult.RateLimited -> {
                syncDao.upsert(
                    DatabaseSyncEntity(
                        providerId = syncProvider.providerId,
                        lastSyncAt = now,
                        syncedRecordCount = 0,
                        status = "FAILED",
                        errorMessage = "Rate limited"
                    )
                )
            }
            is ProviderResult.Error -> {
                syncDao.upsert(
                    DatabaseSyncEntity(
                        providerId = syncProvider.providerId,
                        lastSyncAt = now,
                        syncedRecordCount = 0,
                        status = "FAILED",
                        errorMessage = result.message
                    )
                )
            }
        }
    }

    private fun sha256Short(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.take(8).joinToString("") { "%02x".format(it) }
    }
}
