package com.example.core.database

import com.example.core.database.entity.AppSettingsEntity
import com.example.core.database.entity.CategoryEntity
import com.example.core.database.entity.UserRuleEntity
import com.example.core.domain.model.BlockingMode
import com.example.core.domain.model.RuleAction
import com.example.core.domain.model.UserRuleType

/**
 * Seeds deterministic system defaults (categories, initial settings with Vietnamese default,
 * and non-personal carrier/prefix intelligence rules). Never populates fake user
 * call logs or personal contact records.
 */
object SscmDatabaseSeeder {

    suspend fun ensureInitialized(database: SscmDatabase, initialLanguageCode: String = "vi") {
        val settingsDao = database.appSettingsDao()
        if (settingsDao.getSettings() == null) {
            settingsDao.upsert(AppSettingsEntity(languageCode = initialLanguageCode))
        }

        val categoryDao = database.categoryDao()
        categoryDao.upsertAll(
            listOf(
                CategoryEntity(
                    code = "SCAM",
                    displayNameEn = "Confirmed Scam / Fraud",
                    displayNameVi = "Lừa đảo đã xác nhận",
                    defaultBlockingMode = BlockingMode.AUTOMATIC,
                    riskWeight = 1.0f
                ),
                CategoryEntity(
                    code = "CONFIRMED_SPAM",
                    displayNameEn = "Confirmed Spam",
                    displayNameVi = "Spam đã xác nhận",
                    defaultBlockingMode = BlockingMode.AUTOMATIC,
                    riskWeight = 0.9f
                ),
                CategoryEntity(
                    code = "TELEMARKETING",
                    displayNameEn = "Telemarketing / Sales",
                    displayNameVi = "Tiếp thị, quảng cáo",
                    defaultBlockingMode = BlockingMode.WARNING_ONLY,
                    riskWeight = 0.7f
                ),
                CategoryEntity(
                    code = "SUSPECTED_SPAM",
                    displayNameEn = "Suspected Spam",
                    displayNameVi = "Nghi ngờ spam",
                    defaultBlockingMode = BlockingMode.WARNING_ONLY,
                    riskWeight = 0.6f
                ),
                CategoryEntity(
                    code = "SAFE",
                    displayNameEn = "Trusted / Verified Safe",
                    displayNameVi = "An toàn / Tin cậy",
                    defaultBlockingMode = BlockingMode.DISABLED,
                    riskWeight = 0.0f
                )
            )
        )

        val ruleDao = database.userRuleDao()
        if (ruleDao.getEnabledRules().isEmpty()) {
            val now = System.currentTimeMillis()
            ruleDao.upsertAll(
                listOf(
                    UserRuleEntity(
                        name = "Cảnh báo đầu số dịch vụ 1900",
                        ruleType = UserRuleType.PREFIX,
                        pattern = "+841900",
                        action = RuleAction.WARN,
                        priority = 20,
                        isEnabled = true,
                        createdAt = now
                    ),
                    UserRuleEntity(
                        name = "Bảo vệ cuộc gọi lặp lại làm phiền",
                        ruleType = UserRuleType.REPEATED_CALLER,
                        pattern = "3/15m",
                        action = RuleAction.WARN,
                        priority = 30,
                        isEnabled = true,
                        createdAt = now
                    )
                )
            )
        }
    }
}
