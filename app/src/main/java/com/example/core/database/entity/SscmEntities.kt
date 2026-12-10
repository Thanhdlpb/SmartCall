package com.example.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.core.domain.model.BlockingMode
import com.example.core.domain.model.CallerCategory
import com.example.core.domain.model.IdentitySourceType
import com.example.core.domain.model.RuleAction
import com.example.core.domain.model.ScreeningAction
import com.example.core.domain.model.UserRuleType
import com.example.core.domain.model.WhitelistTrustType

@Entity(
    tableName = "phone_numbers",
    indices = [
        Index(value = ["normalizedNumber"], unique = true),
        Index(value = ["countryCode"])
    ]
)
data class PhoneNumberEntity(
    @PrimaryKey val normalizedNumber: String,
    val displayNumber: String,
    val countryCode: String,
    val regionLabel: String,
    val carrierHint: String?,
    val numberType: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "spam_reports",
    indices = [
        Index(value = ["normalizedNumber"]),
        Index(value = ["createdAt"])
    ]
)
data class SpamReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val normalizedNumber: String,
    val category: CallerCategory,
    val reasonCode: String,
    val notes: String,
    val reporterType: String, // LOCAL_USER, FALSE_POSITIVE_CORRECTION, COMMUNITY_SYNC
    val createdAt: Long,
    val synced: Boolean = false
)

@Entity(
    tableName = "number_reputations",
    indices = [
        Index(value = ["normalizedNumber"], unique = true),
        Index(value = ["category"])
    ]
)
data class NumberReputationEntity(
    @PrimaryKey val normalizedNumber: String,
    val category: CallerCategory,
    val confidenceScore: Float,
    val reportCount: Int,
    val scamReports: Int,
    val telemarketingReports: Int,
    val falsePositiveReports: Int = 0,
    val dataSource: String,
    val identityType: IdentitySourceType,
    val callerLabel: String?,
    val lastVerifiedAt: Long
)

@Entity(
    tableName = "blocklist",
    indices = [
        Index(value = ["normalizedNumberOrPrefix"], unique = true),
        Index(value = ["isPrefix"]),
        Index(value = ["isActive"])
    ]
)
data class BlocklistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val normalizedNumberOrPrefix: String,
    val isPrefix: Boolean = false,
    val label: String,
    val groupName: String = "Custom",
    val reason: String = "User Blocked",
    val expiresAt: Long? = null, // null = permanent; non-null = temporary block expiry epoch ms
    val createdAt: Long,
    val isActive: Boolean = true
)

@Entity(
    tableName = "whitelist",
    indices = [
        Index(value = ["normalizedNumber"], unique = true),
        Index(value = ["trustType"])
    ]
)
data class WhitelistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val normalizedNumber: String,
    val displayName: String,
    val trustType: WhitelistTrustType = WhitelistTrustType.CUSTOM,
    val priorityOverride: Boolean = true,
    val createdAt: Long
)

@Entity(
    tableName = "call_screening_events",
    indices = [
        Index(value = ["normalizedNumber"]),
        Index(value = ["timestamp"]),
        Index(value = ["screeningAction"])
    ]
)
data class CallScreeningEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rawNumber: String,
    val normalizedNumber: String,
    val callDirection: String = "INCOMING",
    val screeningAction: ScreeningAction,
    val classificationCategory: CallerCategory,
    val confidenceScore: Float,
    val reasonCodesCsv: String,
    val identityType: IdentitySourceType,
    val callerName: String?,
    val timestamp: Long,
    val isFalsePositiveReported: Boolean = false
)

@Entity(
    tableName = "user_rules",
    indices = [
        Index(value = ["ruleType"]),
        Index(value = ["isEnabled"])
    ]
)
data class UserRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val ruleType: UserRuleType,
    val pattern: String, // e.g., "+841900", "024888*", "+855", "1000-1999"
    val action: RuleAction,
    val priority: Int = 100,
    val isEnabled: Boolean = true,
    val createdAt: Long
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val code: String,
    val displayNameEn: String,
    val displayNameVi: String,
    val defaultBlockingMode: BlockingMode,
    val riskWeight: Float
)

@Entity(
    tableName = "community_reports",
    indices = [
        Index(value = ["normalizedNumber"]),
        Index(value = ["createdAt"])
    ]
)
data class CommunityReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val normalizedNumber: String,
    val category: CallerCategory,
    val comment: String,
    val clientHash: String,
    val status: String, // PENDING, AGGREGATED, MODERATED_REJECTED, VERIFIED
    val createdAt: Long
)

@Entity(tableName = "database_sync")
data class DatabaseSyncEntity(
    @PrimaryKey val providerId: String,
    val lastSyncAt: Long,
    val syncedRecordCount: Int,
    val status: String, // IDLE, SUCCESS, FAILED, OFFLINE_SKIPPED
    val errorMessage: String? = null
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val protectionEnabled: Boolean = true,
    val blockingMode: BlockingMode = BlockingMode.AUTOMATIC,
    val sensitivityLevel: Float = 0.65f, // 0.3f (Relaxed) .. 0.9f (Strict)
    val blockKnownSpam: Boolean = true,
    val blockScam: Boolean = true,
    val blockTelemarketing: Boolean = true,
    val blockRepeatedCallers: Boolean = true,
    val repeatedCallerThreshold: Int = 3,
    val blockHiddenNumbers: Boolean = false,
    val blockInternationalNumbers: Boolean = false,
    val allowWhitelistOverride: Boolean = true,
    val onlineLookupEnabled: Boolean = false,
    val autoSyncEnabled: Boolean = false,
    val customProviderUrl: String = "",
    val languageCode: String = "vi", // "vi" (default) or "en"
    val themeMode: String = "SYSTEM", // SYSTEM, LIGHT, DARK
    val dynamicColorEnabled: Boolean = true,
    val privacyConsentGiven: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)
