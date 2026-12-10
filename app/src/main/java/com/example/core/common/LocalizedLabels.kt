package com.example.core.common

import android.content.Context
import androidx.annotation.StringRes
import com.example.R
import com.example.core.domain.model.BlockingMode
import com.example.core.domain.model.CallerCategory
import com.example.core.domain.model.IdentitySourceType
import com.example.core.domain.model.ReasonCode
import com.example.core.domain.model.RuleAction
import com.example.core.domain.model.ScreeningAction
import com.example.core.domain.model.UserRuleType
import com.example.core.domain.model.WhitelistTrustType

class SscmLocalizedException(
    @StringRes val stringResId: Int,
    val formatArg: Any? = null,
    fallbackMessage: String
) : IllegalArgumentException(fallbackMessage)

object LocalizedLabels {

    @StringRes
    fun categoryRes(category: CallerCategory): Int = when (category) {
        CallerCategory.SAFE -> R.string.cat_safe
        CallerCategory.UNKNOWN -> R.string.cat_unknown
        CallerCategory.SUSPECTED_SPAM -> R.string.cat_suspected_spam
        CallerCategory.TELEMARKETING -> R.string.cat_telemarketing
        CallerCategory.SCAM -> R.string.cat_scam
        CallerCategory.CONFIRMED_SPAM -> R.string.cat_confirmed_spam
        CallerCategory.USER_BLOCKED -> R.string.cat_user_blocked
    }

    @StringRes
    fun identitySourceRes(type: IdentitySourceType): Int = when (type) {
        IdentitySourceType.VERIFIED -> R.string.identity_verified
        IdentitySourceType.COMMUNITY_REPORTED -> R.string.identity_community
        IdentitySourceType.ALGORITHMIC_SUSPECTED -> R.string.identity_algorithmic
        IdentitySourceType.UNKNOWN -> R.string.identity_unknown
    }

    @StringRes
    fun screeningActionRes(action: ScreeningAction): Int = when (action) {
        ScreeningAction.ALLOWED -> R.string.action_allowed
        ScreeningAction.WARNED -> R.string.action_warned
        ScreeningAction.BLOCKED_SILENT -> R.string.action_blocked_silent
        ScreeningAction.BLOCKED_REJECTED -> R.string.action_blocked_rejected
    }

    @StringRes
    fun blockingModeRes(mode: BlockingMode): Int = when (mode) {
        BlockingMode.DISABLED -> R.string.mode_disabled
        BlockingMode.WARNING_ONLY -> R.string.mode_warning_only
        BlockingMode.AUTOMATIC -> R.string.mode_automatic
        BlockingMode.AGGRESSIVE -> R.string.mode_aggressive
        BlockingMode.CUSTOM -> R.string.mode_custom
    }

    @StringRes
    fun ruleTypeRes(type: UserRuleType): Int = when (type) {
        UserRuleType.PREFIX -> R.string.rule_type_prefix
        UserRuleType.RANGE -> R.string.rule_type_range
        UserRuleType.INTERNATIONAL -> R.string.rule_type_international
        UserRuleType.HIDDEN -> R.string.rule_type_hidden
        UserRuleType.REPEATED_CALLER -> R.string.rule_type_repeated
    }

    @StringRes
    fun ruleActionRes(action: RuleAction): Int = when (action) {
        RuleAction.ALLOW -> R.string.rule_action_allow
        RuleAction.WARN -> R.string.rule_action_warn
        RuleAction.BLOCK -> R.string.rule_action_block
    }

    @StringRes
    fun trustTypeRes(type: WhitelistTrustType): Int = when (type) {
        WhitelistTrustType.TRUSTED_CONTACT -> R.string.trust_trusted_contact
        WhitelistTrustType.FAVORITE -> R.string.trust_favorite
        WhitelistTrustType.EMERGENCY -> R.string.trust_emergency
        WhitelistTrustType.CUSTOM -> R.string.trust_custom
    }

    @StringRes
    fun reasonCodeRes(code: ReasonCode): Int = when (code) {
        ReasonCode.PROTECTION_DISABLED -> R.string.reason_protection_disabled
        ReasonCode.EMERGENCY_BYPASS -> R.string.reason_emergency_bypass
        ReasonCode.WHITELIST_PRIORITY -> R.string.reason_whitelist_priority
        ReasonCode.USER_BLACKLIST_EXACT -> R.string.reason_user_blacklist_exact
        ReasonCode.USER_BLACKLIST_PREFIX -> R.string.reason_user_blacklist_prefix
        ReasonCode.CUSTOM_RULE_PREFIX -> R.string.reason_custom_rule_prefix
        ReasonCode.CUSTOM_RULE_RANGE -> R.string.reason_custom_rule_range
        ReasonCode.CUSTOM_RULE_INTERNATIONAL -> R.string.reason_custom_rule_international
        ReasonCode.CUSTOM_RULE_HIDDEN -> R.string.reason_custom_rule_hidden
        ReasonCode.REPEATED_UNWANTED_CALLER -> R.string.reason_repeated_unwanted_caller
        ReasonCode.CONFIRMED_SCAM_DB -> R.string.reason_confirmed_scam_db
        ReasonCode.CONFIRMED_SPAM_DB -> R.string.reason_confirmed_spam_db
        ReasonCode.COMMUNITY_THRESHOLD_EXCEEDED -> R.string.reason_community_threshold_exceeded
        ReasonCode.TELEMARKETING_PATTERN -> R.string.reason_telemarketing_pattern
        ReasonCode.ALGORITHMIC_PREFIX_RISK -> R.string.reason_algorithmic_prefix_risk
        ReasonCode.SHORTCODE_PREMIUM_RISK -> R.string.reason_shortcode_premium_risk
        ReasonCode.FAIL_OPEN_UNAVAILABLE -> R.string.reason_fail_open_unavailable
        ReasonCode.UNKNOWN_DEFAULT_ALLOW -> R.string.reason_unknown_default_allow
    }

    fun formatReasons(context: Context, reasonCodes: List<ReasonCode>): String {
        return reasonCodes.joinToString(", ") { context.getString(reasonCodeRes(it)) }
    }

    fun formatReasonsCsv(context: Context, csv: String): String {
        val codes = csv.split(",")
            .mapNotNull { token -> runCatching { ReasonCode.valueOf(token.trim()) }.getOrNull() }
        return if (codes.isEmpty()) csv else formatReasons(context, codes)
    }

    fun formatRegion(context: Context, normalized: NormalizedPhoneNumber): String {
        return when {
            normalized.isHiddenOrPrivate -> context.getString(R.string.region_unavailable)
            normalized.numberType == PhoneNumberType.SHORTCODE &&
                normalized.e164 in setOf("112", "113", "114", "115", "911") ->
                context.getString(R.string.region_emergency)
            normalized.countryCode == "84" -> context.getString(R.string.region_vietnam)
            normalized.numberType == PhoneNumberType.INTERNATIONAL ->
                context.getString(R.string.region_international_format, normalized.countryCode)
            else -> context.getString(R.string.region_unknown)
        }
    }

    fun formatCarrier(context: Context, carrierHint: String?): String? {
        if (carrierHint == null) return null
        return when (carrierHint) {
            "Emergency" -> context.getString(R.string.carrier_emergency)
            "Toll-Free 1800" -> context.getString(R.string.carrier_toll_free)
            "Service Hotline 1900" -> context.getString(R.string.carrier_service_1900)
            "Landline (Hanoi)" -> context.getString(R.string.carrier_landline_hn)
            "Landline (Ho Chi Minh City)" -> context.getString(R.string.carrier_landline_hcm)
            "Landline (Vietnam)" -> context.getString(R.string.carrier_landline_vn)
            "Virtual Mobile (MVNO)" -> context.getString(R.string.carrier_mvno)
            "Vietnam Carrier" -> context.getString(R.string.carrier_vn_default)
            else -> carrierHint // Viettel, Vinaphone, MobiFone, Vietnamobile, Gmobile are brand names
        }
    }

    fun formatSyncStatus(context: Context, status: String): String = when (status) {
        "SUCCESS" -> context.getString(R.string.sync_status_success)
        "FAILED" -> context.getString(R.string.sync_status_failed)
        "OFFLINE_SKIPPED" -> context.getString(R.string.sync_status_offline_skipped)
        else -> context.getString(R.string.sync_status_idle)
    }

    fun formatPhoneDisplay(context: Context, number: String): String = when (number) {
        "HIDDEN", "PRIVATE" -> context.getString(R.string.num_hidden_display)
        else -> number
    }

    fun formatCallerLabel(context: Context, label: String?): String? = when (label) {
        null -> null
        "Emergency Services" -> context.getString(R.string.label_emergency_services)
        "Private / Hidden Number" -> context.getString(R.string.label_private_hidden)
        else -> label
    }

    fun formatDataSource(context: Context, source: String): String = when {
        source == "System Emergency Plan" -> context.getString(R.string.src_emergency_plan)
        source == "Local Policy" -> context.getString(R.string.src_local_policy)
        source == "Call Presentation Rule" -> context.getString(R.string.src_call_presentation)
        source == "Local Intelligence" -> context.getString(R.string.src_local_intelligence)
        source == "Vietnamese Numbering Plan Heuristic" -> context.getString(R.string.src_vn_numbering_heuristic)
        source == "Virtual Carrier Prefix Heuristic" -> context.getString(R.string.src_mvno_heuristic)
        source == "Local & Community Reports" -> context.getString(R.string.src_community_reports)
        source.startsWith("User Whitelist (") && source.endsWith(")") -> {
            val rawType = source.removePrefix("User Whitelist (").removeSuffix(")")
            val localizedType = runCatching {
                context.getString(trustTypeRes(WhitelistTrustType.valueOf(rawType)))
            }.getOrDefault(rawType)
            context.getString(R.string.src_user_whitelist, localizedType)
        }
        source.startsWith("User Blocklist (") && source.endsWith(")") -> {
            val grp = formatBlocklistGroup(context, source.removePrefix("User Blocklist (").removeSuffix(")"))
            context.getString(R.string.src_user_blocklist, grp)
        }
        source.startsWith("User Blocklist Prefix (") && source.endsWith(")") -> {
            val prefix = source.removePrefix("User Blocklist Prefix (").removeSuffix(")")
            context.getString(R.string.src_user_blocklist_prefix, prefix)
        }
        source.startsWith("Remote Provider (") && source.endsWith(")") -> {
            val ver = source.removePrefix("Remote Provider (").removeSuffix(")")
            context.getString(R.string.src_remote_provider, ver)
        }
        source.startsWith("Sync (") && source.endsWith(")") -> {
            val ver = source.removePrefix("Sync (").removeSuffix(")")
            context.getString(R.string.src_sync_provider, ver)
        }
        else -> source
    }

    fun formatBlocklistGroup(context: Context, groupName: String): String = when (groupName) {
        "Custom" -> context.getString(R.string.group_custom)
        else -> groupName
    }

    fun formatReportStatus(context: Context, status: String): String = when (status) {
        "VERIFIED" -> context.getString(R.string.report_status_verified)
        else -> context.getString(R.string.report_status_aggregated)
    }

    fun formatExternalNote(context: Context, note: String): String = when {
        note == "No external reports found" -> context.getString(R.string.msg_remote_no_reports)
        note == "Synced from external provider" -> context.getString(R.string.msg_remote_synced)
        note == "Rate limited; showing local intelligence" -> context.getString(R.string.msg_rate_limited)
        note == "Online lookup disabled or endpoint not configured." -> context.getString(R.string.msg_offline_disabled)
        note == "Configured provider URL must use HTTPS." -> context.getString(R.string.msg_https_required)
        note.startsWith("External lookup unavailable (") && note.contains(");") -> {
            val inner = note.substringAfter("External lookup unavailable (").substringBefore(");")
            context.getString(R.string.msg_remote_unavailable, inner)
        }
        else -> note
    }

    @StringRes
    fun themeModeRes(mode: String): Int = when (mode) {
        "LIGHT" -> R.string.theme_light
        "DARK" -> R.string.theme_dark
        else -> R.string.theme_system
    }

    fun resolveExceptionMessage(context: Context, error: Throwable, fallbackResId: Int): String {
        return if (error is SscmLocalizedException) {
            if (error.formatArg != null) {
                context.getString(error.stringResId, error.formatArg)
            } else {
                context.getString(error.stringResId)
            }
        } else {
            error.localizedMessage ?: context.getString(fallbackResId)
        }
    }
}
