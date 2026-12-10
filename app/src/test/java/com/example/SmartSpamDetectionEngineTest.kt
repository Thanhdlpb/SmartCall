package com.example

import com.example.core.database.entity.AppSettingsEntity
import com.example.core.database.entity.BlocklistEntity
import com.example.core.database.entity.NumberReputationEntity
import com.example.core.database.entity.UserRuleEntity
import com.example.core.database.entity.WhitelistEntity
import com.example.core.domain.engine.DetectionInput
import com.example.core.domain.engine.SmartSpamDetectionEngine
import com.example.core.domain.model.BlockingMode
import com.example.core.domain.model.CallerCategory
import com.example.core.domain.model.IdentitySourceType
import com.example.core.domain.model.ReasonCode
import com.example.core.domain.model.RuleAction
import com.example.core.domain.model.ScreeningAction
import com.example.core.domain.model.UserRuleType
import com.example.core.domain.model.WhitelistTrustType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartSpamDetectionEngineTest {

    private val engine = SmartSpamDetectionEngine()

    @Test
    fun `whitelist overrides blacklist and spam classification`() {
        val decision = engine.evaluate(
            DetectionInput(
                rawNumber = "0901234567",
                settings = AppSettingsEntity(protectionEnabled = true, allowWhitelistOverride = true),
                whitelistMatch = WhitelistEntity(
                    normalizedNumber = "+84901234567",
                    displayName = "Trusted Contact",
                    trustType = WhitelistTrustType.TRUSTED_CONTACT,
                    createdAt = 1L
                ),
                blocklistEntries = listOf(
                    BlocklistEntity(
                        normalizedNumberOrPrefix = "+84901234567",
                        isPrefix = false,
                        label = "Blocked",
                        createdAt = 1L
                    )
                )
            )
        )
        assertEquals(ScreeningAction.ALLOWED, decision.action)
        assertEquals(CallerCategory.SAFE, decision.classification.category)
        assertTrue(ReasonCode.WHITELIST_PRIORITY in decision.classification.reasonCodes)
    }

    @Test
    fun `emergency number always bypasses blocking`() {
        val decision = engine.evaluate(
            DetectionInput(
                rawNumber = "113",
                settings = AppSettingsEntity(
                    protectionEnabled = true,
                    blockingMode = BlockingMode.AGGRESSIVE
                )
            )
        )
        assertEquals(ScreeningAction.ALLOWED, decision.action)
        assertTrue(ReasonCode.EMERGENCY_BYPASS in decision.classification.reasonCodes)
    }

    @Test
    fun `active blacklist and prefix block reject calls while expired block does not`() {
        val now = 1_000_000L
        val blocked = engine.evaluate(
            DetectionInput(
                rawNumber = "0248881234",
                settings = AppSettingsEntity(blockingMode = BlockingMode.AUTOMATIC),
                blocklistEntries = listOf(
                    BlocklistEntity(
                        normalizedNumberOrPrefix = "024888",
                        isPrefix = true,
                        label = "Telemarketer Prefix",
                        createdAt = 1L,
                        expiresAt = now + 10_000L
                    )
                ),
                nowMs = now
            )
        )
        assertEquals(ScreeningAction.BLOCKED_REJECTED, blocked.action)
        assertEquals(CallerCategory.USER_BLOCKED, blocked.classification.category)

        val expired = engine.evaluate(
            DetectionInput(
                rawNumber = "0248881234",
                settings = AppSettingsEntity(blockingMode = BlockingMode.AUTOMATIC),
                blocklistEntries = listOf(
                    BlocklistEntity(
                        normalizedNumberOrPrefix = "024888",
                        isPrefix = true,
                        label = "Expired Prefix",
                        createdAt = 1L,
                        expiresAt = now - 1L
                    )
                ),
                nowMs = now
            )
        )
        assertEquals(ScreeningAction.ALLOWED, expired.action)
    }

    @Test
    fun `confirmed scam warns in WARNING_ONLY mode and blocks in AUTOMATIC mode`() {
        val rep = NumberReputationEntity(
            normalizedNumber = "+84987654321",
            category = CallerCategory.SCAM,
            confidenceScore = 0.92f,
            reportCount = 15,
            scamReports = 14,
            telemarketingReports = 1,
            dataSource = "Community Reports",
            identityType = IdentitySourceType.COMMUNITY_REPORTED,
            callerLabel = "Fake Bank Support",
            lastVerifiedAt = 1L
        )
        val warnDecision = engine.evaluate(
            DetectionInput(
                rawNumber = "+84987654321",
                settings = AppSettingsEntity(blockingMode = BlockingMode.WARNING_ONLY),
                reputation = rep
            )
        )
        assertEquals(ScreeningAction.WARNED, warnDecision.action)

        val blockDecision = engine.evaluate(
            DetectionInput(
                rawNumber = "+84987654321",
                settings = AppSettingsEntity(blockingMode = BlockingMode.AUTOMATIC),
                reputation = rep
            )
        )
        assertEquals(ScreeningAction.BLOCKED_REJECTED, blockDecision.action)
    }

    @Test
    fun `repeated caller and range rules evaluate accurately and unknown fails open`() {
        val repeated = engine.evaluate(
            DetectionInput(
                rawNumber = "0912345678",
                settings = AppSettingsEntity(
                    blockingMode = BlockingMode.AUTOMATIC,
                    blockRepeatedCallers = true,
                    repeatedCallerThreshold = 3
                ),
                recentCallCount15Min = 3
            )
        )
        assertEquals(ScreeningAction.BLOCKED_REJECTED, repeated.action)
        assertTrue(ReasonCode.REPEATED_UNWANTED_CALLER in repeated.classification.reasonCodes)

        val ranged = engine.evaluate(
            DetectionInput(
                rawNumber = "0912345550",
                settings = AppSettingsEntity(blockingMode = BlockingMode.AUTOMATIC),
                enabledRules = listOf(
                    UserRuleEntity(
                        name = "Range Block",
                        ruleType = UserRuleType.RANGE,
                        pattern = "5500-5599",
                        action = RuleAction.BLOCK,
                        createdAt = 1L
                    )
                )
            )
        )
        assertEquals(ScreeningAction.BLOCKED_REJECTED, ranged.action)
        assertTrue(ReasonCode.CUSTOM_RULE_RANGE in ranged.classification.reasonCodes)

        val unknown = engine.evaluate(
            DetectionInput(
                rawNumber = "0912000111",
                settings = AppSettingsEntity(blockingMode = BlockingMode.AUTOMATIC)
            )
        )
        assertEquals(ScreeningAction.ALLOWED, unknown.action)
        assertEquals(CallerCategory.UNKNOWN, unknown.classification.category)
        assertTrue(ReasonCode.UNKNOWN_DEFAULT_ALLOW in unknown.classification.reasonCodes)
    }
}
