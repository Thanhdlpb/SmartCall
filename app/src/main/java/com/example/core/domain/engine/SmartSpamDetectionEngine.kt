package com.example.core.domain.engine

import com.example.core.common.NormalizedPhoneNumber
import com.example.core.common.PhoneNumberNormalizer
import com.example.core.common.PhoneNumberType
import com.example.core.database.entity.AppSettingsEntity
import com.example.core.database.entity.BlocklistEntity
import com.example.core.database.entity.NumberReputationEntity
import com.example.core.database.entity.UserRuleEntity
import com.example.core.database.entity.WhitelistEntity
import com.example.core.domain.model.BlockingMode
import com.example.core.domain.model.CallClassification
import com.example.core.domain.model.CallerCategory
import com.example.core.domain.model.IdentitySourceType
import com.example.core.domain.model.ReasonCode
import com.example.core.domain.model.RuleAction
import com.example.core.domain.model.ScreeningAction
import com.example.core.domain.model.ScreeningDecision
import com.example.core.domain.model.UserRuleType
import com.example.core.domain.model.WhitelistTrustType

data class DetectionInput(
    val rawNumber: String?,
    val normalized: NormalizedPhoneNumber = PhoneNumberNormalizer.normalize(rawNumber),
    val settings: AppSettingsEntity,
    val whitelistMatch: WhitelistEntity? = null,
    val blocklistEntries: List<BlocklistEntity> = emptyList(),
    val reputation: NumberReputationEntity? = null,
    val enabledRules: List<UserRuleEntity> = emptyList(),
    val recentCallCount15Min: Int = 0,
    val nowMs: Long = System.currentTimeMillis()
)

/**
 * Deterministic, low-latency, offline-capable spam classification and screening engine.
 * Designed to execute in <10ms on local snapshots without network I/O.
 */
class SmartSpamDetectionEngine {

    fun evaluate(input: DetectionInput): ScreeningDecision {
        val startNs = System.nanoTime()
        val settings = input.settings
        val normalized = input.normalized
        val reasons = mutableListOf<ReasonCode>()

        // 0. Emergency numbers ALWAYS pass regardless of settings
        if (normalized.numberType == PhoneNumberType.SHORTCODE &&
            normalized.e164 in setOf("112", "113", "114", "115", "911")
        ) {
            return buildDecision(
                startNs = startNs,
                action = ScreeningAction.ALLOWED,
                category = CallerCategory.SAFE,
                confidence = 1.0f,
                reasons = listOf(ReasonCode.EMERGENCY_BYPASS),
                dataSource = "System Emergency Plan",
                identityType = IdentitySourceType.VERIFIED,
                callerLabel = "Emergency Services",
                reportCount = 0,
                nowMs = input.nowMs,
                normalizedNumber = normalized.e164,
                shouldNotify = false
            )
        }

        // 1. Master toggle off -> fail open
        if (!settings.protectionEnabled || settings.blockingMode == BlockingMode.DISABLED) {
            return buildDecision(
                startNs = startNs,
                action = ScreeningAction.ALLOWED,
                category = CallerCategory.UNKNOWN,
                confidence = 0.0f,
                reasons = listOf(ReasonCode.PROTECTION_DISABLED),
                dataSource = "Local Policy",
                identityType = IdentitySourceType.UNKNOWN,
                callerLabel = null,
                reportCount = 0,
                nowMs = input.nowMs,
                normalizedNumber = normalized.e164,
                shouldNotify = false
            )
        }

        // 2. Whitelist priority (higher priority than ordinary spam classification unless override disabled)
        val whitelist = input.whitelistMatch
        if (whitelist != null && (settings.allowWhitelistOverride || whitelist.trustType == WhitelistTrustType.EMERGENCY)) {
            return buildDecision(
                startNs = startNs,
                action = ScreeningAction.ALLOWED,
                category = CallerCategory.SAFE,
                confidence = 1.0f,
                reasons = listOf(ReasonCode.WHITELIST_PRIORITY),
                dataSource = "User Whitelist (${whitelist.trustType.name})",
                identityType = IdentitySourceType.VERIFIED,
                callerLabel = whitelist.displayName,
                reportCount = 0,
                nowMs = input.nowMs,
                normalizedNumber = normalized.e164,
                shouldNotify = false
            )
        }

        // 3. Hidden / Restricted / Unavailable numbers
        if (normalized.isHiddenOrPrivate) {
            val hiddenRule = input.enabledRules.firstOrNull { it.ruleType == UserRuleType.HIDDEN }
            val shouldBlockHidden = settings.blockHiddenNumbers || hiddenRule?.action == RuleAction.BLOCK
            val shouldWarnHidden = !shouldBlockHidden && hiddenRule?.action == RuleAction.WARN
            val action = when {
                shouldBlockHidden && settings.blockingMode != BlockingMode.WARNING_ONLY ->
                    ScreeningAction.BLOCKED_REJECTED
                shouldBlockHidden || shouldWarnHidden ->
                    ScreeningAction.WARNED
                else -> ScreeningAction.ALLOWED
            }
            val category = if (action == ScreeningAction.ALLOWED) {
                CallerCategory.UNKNOWN
            } else {
                CallerCategory.SUSPECTED_SPAM
            }
            return buildDecision(
                startNs = startNs,
                action = action,
                category = category,
                confidence = if (action == ScreeningAction.ALLOWED) 0.2f else 0.78f,
                reasons = listOf(
                    if (action == ScreeningAction.ALLOWED) ReasonCode.UNKNOWN_DEFAULT_ALLOW
                    else ReasonCode.CUSTOM_RULE_HIDDEN
                ),
                dataSource = "Call Presentation Rule",
                identityType = IdentitySourceType.UNKNOWN,
                callerLabel = "Private / Hidden Number",
                reportCount = 0,
                nowMs = input.nowMs,
                normalizedNumber = normalized.e164,
                shouldNotify = action != ScreeningAction.ALLOWED
            )
        }

        // 4. User Blacklist (exact match or prefix match, respecting expiration)
        val activeBlacklist = input.blocklistEntries.filter {
            it.isActive && (it.expiresAt == null || it.expiresAt > input.nowMs)
        }
        val exactBlock = activeBlacklist.firstOrNull {
            !it.isPrefix && it.normalizedNumberOrPrefix == normalized.e164
        }
        if (exactBlock != null) {
            return buildDecision(
                startNs = startNs,
                action = if (settings.blockingMode == BlockingMode.WARNING_ONLY) {
                    ScreeningAction.WARNED
                } else {
                    ScreeningAction.BLOCKED_REJECTED
                },
                category = CallerCategory.USER_BLOCKED,
                confidence = 1.0f,
                reasons = listOf(ReasonCode.USER_BLACKLIST_EXACT),
                dataSource = "User Blocklist (${exactBlock.groupName})",
                identityType = IdentitySourceType.VERIFIED,
                callerLabel = exactBlock.label.ifBlank { null },
                reportCount = 1,
                nowMs = input.nowMs,
                normalizedNumber = normalized.e164,
                shouldNotify = true
            )
        }

        val prefixBlock = activeBlacklist.firstOrNull {
            it.isPrefix && PhoneNumberNormalizer.matchesPrefix(normalized.e164, it.normalizedNumberOrPrefix)
        }
        if (prefixBlock != null) {
            return buildDecision(
                startNs = startNs,
                action = if (settings.blockingMode == BlockingMode.WARNING_ONLY) {
                    ScreeningAction.WARNED
                } else {
                    ScreeningAction.BLOCKED_REJECTED
                },
                category = CallerCategory.USER_BLOCKED,
                confidence = 0.96f,
                reasons = listOf(ReasonCode.USER_BLACKLIST_PREFIX),
                dataSource = "User Blocklist Prefix (${prefixBlock.normalizedNumberOrPrefix})",
                identityType = IdentitySourceType.VERIFIED,
                callerLabel = prefixBlock.label.ifBlank { null },
                reportCount = 1,
                nowMs = input.nowMs,
                normalizedNumber = normalized.e164,
                shouldNotify = true
            )
        }

        // 5. Evaluate Local Reputation + Community Reports + Algorithmic Signals + Custom Rules
        var riskScore = 0.0f
        var detectedCategory = CallerCategory.UNKNOWN
        var identityType = IdentitySourceType.UNKNOWN
        var dataSource = "Local Intelligence"
        var callerLabel: String? = null
        var reportCount = 0

        val rep = input.reputation
        if (rep != null) {
            reportCount = rep.reportCount
            callerLabel = rep.callerLabel
            dataSource = rep.dataSource
            identityType = rep.identityType

            // False positive dampening: if users corrected this number often, reduce confidence
            val fpPenalty = (rep.falsePositiveReports * 0.25f).coerceAtMost(0.6f)
            val adjustedConfidence = (rep.confidenceScore - fpPenalty).coerceIn(0.0f, 1.0f)

            if (adjustedConfidence > 0.25f) {
                riskScore = maxOf(riskScore, adjustedConfidence)
                detectedCategory = rep.category
                when (rep.category) {
                    CallerCategory.SCAM -> reasons += ReasonCode.CONFIRMED_SCAM_DB
                    CallerCategory.CONFIRMED_SPAM -> reasons += ReasonCode.CONFIRMED_SPAM_DB
                    CallerCategory.TELEMARKETING -> reasons += ReasonCode.TELEMARKETING_PATTERN
                    CallerCategory.SUSPECTED_SPAM -> reasons += ReasonCode.COMMUNITY_THRESHOLD_EXCEEDED
                    else -> Unit
                }
            }
        }

        // International rule check
        if (settings.blockInternationalNumbers && normalized.countryCode.isNotEmpty() && normalized.countryCode != "84") {
            reasons += ReasonCode.CUSTOM_RULE_INTERNATIONAL
            riskScore = maxOf(riskScore, 0.85f)
            if (detectedCategory == CallerCategory.UNKNOWN) {
                detectedCategory = CallerCategory.SUSPECTED_SPAM
                identityType = IdentitySourceType.ALGORITHMIC_SUSPECTED
            }
        }

        // Repeated caller check
        if (settings.blockRepeatedCallers && input.recentCallCount15Min >= settings.repeatedCallerThreshold) {
            reasons += ReasonCode.REPEATED_UNWANTED_CALLER
            riskScore = maxOf(riskScore, 0.78f)
            if (detectedCategory == CallerCategory.UNKNOWN) {
                detectedCategory = CallerCategory.SUSPECTED_SPAM
                identityType = IdentitySourceType.ALGORITHMIC_SUSPECTED
            }
        }

        // Custom user rules (sorted by priority ascending)
        var forcedRuleAction: RuleAction? = null
        for (rule in input.enabledRules.sortedBy { it.priority }) {
            val matched = when (rule.ruleType) {
                UserRuleType.PREFIX ->
                    PhoneNumberNormalizer.matchesPrefix(normalized.e164, rule.pattern)
                UserRuleType.INTERNATIONAL ->
                    normalized.countryCode.isNotEmpty() &&
                        normalized.countryCode != "84" &&
                        (rule.pattern == "*" || normalized.e164.startsWith(rule.pattern))
                UserRuleType.RANGE -> matchesNumericRange(normalized.e164, rule.pattern)
                UserRuleType.REPEATED_CALLER ->
                    input.recentCallCount15Min >= settings.repeatedCallerThreshold
                UserRuleType.HIDDEN -> false
            }
            if (matched) {
                reasons += when (rule.ruleType) {
                    UserRuleType.PREFIX -> ReasonCode.CUSTOM_RULE_PREFIX
                    UserRuleType.RANGE -> ReasonCode.CUSTOM_RULE_RANGE
                    UserRuleType.INTERNATIONAL -> ReasonCode.CUSTOM_RULE_INTERNATIONAL
                    UserRuleType.REPEATED_CALLER -> ReasonCode.REPEATED_UNWANTED_CALLER
                    UserRuleType.HIDDEN -> ReasonCode.CUSTOM_RULE_HIDDEN
                }
                forcedRuleAction = rule.action
                if (detectedCategory == CallerCategory.UNKNOWN) {
                    detectedCategory = if (rule.action == RuleAction.ALLOW) {
                        CallerCategory.SAFE
                    } else {
                        CallerCategory.SUSPECTED_SPAM
                    }
                    identityType = IdentitySourceType.ALGORITHMIC_SUSPECTED
                }
                riskScore = when (rule.action) {
                    RuleAction.ALLOW -> 0.0f
                    RuleAction.WARN -> maxOf(riskScore, 0.65f)
                    RuleAction.BLOCK -> maxOf(riskScore, 0.90f)
                }
                break
            }
        }

        // Algorithmic Vietnamese/International heuristic (never claims verified identity)
        if (normalized.numberType == PhoneNumberType.PREMIUM_SERVICE) {
            reasons += ReasonCode.SHORTCODE_PREMIUM_RISK
            riskScore = maxOf(riskScore, 0.58f)
            if (detectedCategory == CallerCategory.UNKNOWN) {
                detectedCategory = CallerCategory.TELEMARKETING
                identityType = IdentitySourceType.ALGORITHMIC_SUSPECTED
                dataSource = "Vietnamese Numbering Plan Heuristic"
            }
        } else if (normalized.numberType == PhoneNumberType.VOIP_VIRTUAL && riskScore < 0.45f) {
            reasons += ReasonCode.ALGORITHMIC_PREFIX_RISK
            riskScore = maxOf(riskScore, 0.48f)
            if (detectedCategory == CallerCategory.UNKNOWN) {
                detectedCategory = CallerCategory.SUSPECTED_SPAM
                identityType = IdentitySourceType.ALGORITHMIC_SUSPECTED
                dataSource = "Virtual Carrier Prefix Heuristic"
            }
        }

        // Category enablement policy check
        val categoryAllowedToBlock = when (detectedCategory) {
            CallerCategory.SCAM -> settings.blockScam
            CallerCategory.CONFIRMED_SPAM -> settings.blockKnownSpam
            CallerCategory.TELEMARKETING -> settings.blockTelemarketing
            CallerCategory.SUSPECTED_SPAM -> settings.blockKnownSpam || settings.blockRepeatedCallers
            CallerCategory.USER_BLOCKED -> true
            CallerCategory.SAFE, CallerCategory.UNKNOWN -> false
        }

        // Determine final action based on BlockingMode & Sensitivity threshold
        val threshold = (1.0f - settings.sensitivityLevel).coerceIn(0.25f, 0.85f)
        val finalAction = when {
            forcedRuleAction == RuleAction.ALLOW -> ScreeningAction.ALLOWED
            forcedRuleAction == RuleAction.BLOCK && settings.blockingMode != BlockingMode.WARNING_ONLY ->
                ScreeningAction.BLOCKED_REJECTED
            forcedRuleAction == RuleAction.WARN -> ScreeningAction.WARNED
            settings.blockingMode == BlockingMode.WARNING_ONLY && riskScore >= threshold ->
                ScreeningAction.WARNED
            settings.blockingMode == BlockingMode.AGGRESSIVE &&
                (categoryAllowedToBlock || riskScore >= threshold * 0.75f) &&
                riskScore >= 0.45f ->
                ScreeningAction.BLOCKED_REJECTED
            (settings.blockingMode == BlockingMode.AUTOMATIC || settings.blockingMode == BlockingMode.CUSTOM) &&
                categoryAllowedToBlock &&
                riskScore >= maxOf(threshold, 0.65f) ->
                ScreeningAction.BLOCKED_REJECTED
            riskScore >= maxOf(threshold, 0.45f) && detectedCategory != CallerCategory.UNKNOWN ->
                ScreeningAction.WARNED
            else -> ScreeningAction.ALLOWED
        }

        if (reasons.isEmpty()) {
            reasons += ReasonCode.UNKNOWN_DEFAULT_ALLOW
        }

        return buildDecision(
            startNs = startNs,
            action = finalAction,
            category = detectedCategory,
            confidence = riskScore,
            reasons = reasons.distinct(),
            dataSource = dataSource,
            identityType = identityType,
            callerLabel = callerLabel,
            reportCount = reportCount,
            nowMs = input.nowMs,
            normalizedNumber = normalized.e164,
            shouldNotify = finalAction != ScreeningAction.ALLOWED
        )
    }

    private fun matchesNumericRange(e164: String, rangePattern: String): Boolean {
        val parts = rangePattern.split("-", "..").map { it.trim() }
        if (parts.size != 2) return false
        val start = parts[0].filter { it.isDigit() }
        val end = parts[1].filter { it.isDigit() }
        val digits = e164.filter { it.isDigit() }
        if (start.isEmpty() || end.isEmpty() || digits.length < start.length) return false
        val comparable = digits.takeLast(start.length)
        return comparable in start..end
    }

    private fun buildDecision(
        startNs: Long,
        action: ScreeningAction,
        category: CallerCategory,
        confidence: Float,
        reasons: List<ReasonCode>,
        dataSource: String,
        identityType: IdentitySourceType,
        callerLabel: String?,
        reportCount: Int,
        nowMs: Long,
        normalizedNumber: String,
        shouldNotify: Boolean
    ): ScreeningDecision {
        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(0L)
        return ScreeningDecision(
            action = action,
            classification = CallClassification(
                normalizedNumber = normalizedNumber,
                category = category,
                confidenceScore = confidence.coerceIn(0.0f, 1.0f),
                reasonCodes = reasons,
                dataSource = dataSource,
                identityType = identityType,
                callerLabel = callerLabel,
                communityReportCount = reportCount,
                lastVerifiedAt = nowMs
            ),
            shouldNotify = shouldNotify,
            shouldSkipCallLog = false, // Never hide calls from user's system log unless explicitly requested; keep transparency
            evaluationTimeMs = elapsedMs
        )
    }
}
