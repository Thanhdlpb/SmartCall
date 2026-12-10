package com.example.core.domain.model

enum class CallerCategory {
    SAFE,
    UNKNOWN,
    SUSPECTED_SPAM,
    TELEMARKETING,
    SCAM,
    CONFIRMED_SPAM,
    USER_BLOCKED
}

enum class IdentitySourceType {
    VERIFIED,
    COMMUNITY_REPORTED,
    ALGORITHMIC_SUSPECTED,
    UNKNOWN
}

enum class BlockingMode {
    DISABLED,
    WARNING_ONLY,
    AUTOMATIC,
    AGGRESSIVE,
    CUSTOM
}

enum class ScreeningAction {
    ALLOWED,
    WARNED,
    BLOCKED_SILENT,
    BLOCKED_REJECTED
}

enum class WhitelistTrustType {
    TRUSTED_CONTACT,
    FAVORITE,
    EMERGENCY,
    CUSTOM
}

enum class UserRuleType {
    PREFIX,
    RANGE,
    INTERNATIONAL,
    HIDDEN,
    REPEATED_CALLER
}

enum class RuleAction {
    ALLOW,
    WARN,
    BLOCK
}

enum class ReasonCode {
    PROTECTION_DISABLED,
    EMERGENCY_BYPASS,
    WHITELIST_PRIORITY,
    USER_BLACKLIST_EXACT,
    USER_BLACKLIST_PREFIX,
    CUSTOM_RULE_PREFIX,
    CUSTOM_RULE_RANGE,
    CUSTOM_RULE_INTERNATIONAL,
    CUSTOM_RULE_HIDDEN,
    REPEATED_UNWANTED_CALLER,
    CONFIRMED_SCAM_DB,
    CONFIRMED_SPAM_DB,
    COMMUNITY_THRESHOLD_EXCEEDED,
    TELEMARKETING_PATTERN,
    ALGORITHMIC_PREFIX_RISK,
    SHORTCODE_PREMIUM_RISK,
    FAIL_OPEN_UNAVAILABLE,
    UNKNOWN_DEFAULT_ALLOW
}

data class CallClassification(
    val normalizedNumber: String,
    val category: CallerCategory,
    val confidenceScore: Float, // 0.0f .. 1.0f
    val reasonCodes: List<ReasonCode>,
    val dataSource: String,
    val identityType: IdentitySourceType,
    val callerLabel: String?,
    val communityReportCount: Int,
    val lastVerifiedAt: Long
)

data class ScreeningDecision(
    val action: ScreeningAction,
    val classification: CallClassification,
    val shouldNotify: Boolean,
    val shouldSkipCallLog: Boolean,
    val evaluationTimeMs: Long
)

data class LookupResult(
    val normalized: com.example.core.common.NormalizedPhoneNumber,
    val classification: CallClassification,
    val isWhitelisted: Boolean,
    val isBlacklisted: Boolean,
    val externalChecked: Boolean,
    val externalStatusNote: String?
)
