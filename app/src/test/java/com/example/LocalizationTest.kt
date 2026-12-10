package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.core.common.LocaleHelper
import com.example.core.common.LocalizedLabels
import com.example.core.common.PhoneNumberNormalizer
import com.example.core.database.entity.AppSettingsEntity
import com.example.core.domain.model.CallerCategory
import com.example.core.domain.model.ReasonCode
import com.example.core.telephony.NotificationHelper
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalizationTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private lateinit var originalLocale: Locale

    @Before
    fun setUp() {
        originalLocale = Locale.getDefault()
        // Simulate a phone whose system language is English before launching the app
        Locale.setDefault(Locale.US)
    }

    @After
    fun tearDown() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        LocaleHelper.applyAppLocale(context, LocaleHelper.LANG_VI)
        Locale.setDefault(originalLocale)
    }

    @Test
    fun `fresh installation defaults to Vietnamese regardless of system locale`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(LocaleHelper.LANG_VI, LocaleHelper.getPersistedLanguage(context))
        assertEquals(LocaleHelper.LANG_VI, AppSettingsEntity().languageCode)

        val wrappedVi = LocaleHelper.wrapContext(context, LocaleHelper.LANG_VI)
        assertEquals("Cuộc gọi thông minh", wrappedVi.getString(R.string.app_name))
        assertEquals("Trang chủ", wrappedVi.getString(R.string.nav_home))
        assertEquals("Cuộc gọi", wrappedVi.getString(R.string.nav_calls))
        assertEquals("Bảo vệ", wrappedVi.getString(R.string.nav_protect))
        assertEquals("Tra cứu", wrappedVi.getString(R.string.nav_lookup))
        assertEquals("Trợ lý AI", wrappedVi.getString(R.string.nav_ai_chat))
        assertEquals("Đang bảo vệ", wrappedVi.getString(R.string.protection_active))
        assertEquals("Cuộc gọi đã chặn", wrappedVi.getString(R.string.channel_blocked_name))

        // Verify navigation bar renders Vietnamese labels on first launch
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Trang chủ").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cuộc gọi").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bảo vệ").assertIsDisplayed()
        composeTestRule.onNodeWithText("Tra cứu").assertIsDisplayed()
        composeTestRule.onNodeWithText("Trợ lý AI").assertIsDisplayed()
        composeTestRule.onNodeWithText("Đang bảo vệ").assertIsDisplayed()
    }

    @Test
    fun `language switch to English persists across reads and can switch back to Vietnamese`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        LocaleHelper.applyAppLocale(context, LocaleHelper.LANG_EN)
        assertEquals(LocaleHelper.LANG_EN, LocaleHelper.getPersistedLanguage(context))
        val wrappedEn = LocaleHelper.wrapContext(context)
        assertEquals("Smart Call", wrappedEn.getString(R.string.app_name))
        assertEquals("Protection Active", wrappedEn.getString(R.string.protection_active))
        assertEquals("Blocked Calls", wrappedEn.getString(R.string.channel_blocked_name))

        LocaleHelper.applyAppLocale(context, LocaleHelper.LANG_VI)
        assertEquals(LocaleHelper.LANG_VI, LocaleHelper.getPersistedLanguage(context))
        val wrappedVi = LocaleHelper.wrapContext(context)
        assertEquals("Cuộc gọi thông minh", wrappedVi.getString(R.string.app_name))
        assertEquals("Đang bảo vệ", wrappedVi.getString(R.string.protection_active))
    }

    @Test
    fun `user can toggle language inside Settings UI and back without English residue`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_settings_button").performClick()
        composeTestRule.waitForIdle()

        // Default Vietnamese Settings UI
        composeTestRule.onNodeWithText("Ngôn ngữ").assertIsDisplayed()
        composeTestRule.onNodeWithTag("lang_en_chip").performClick()
        composeTestRule.waitForIdle()

        // Switched to English immediately
        composeTestRule.onNodeWithText("Language").assertIsDisplayed()

        // Switch back to Vietnamese
        composeTestRule.onNodeWithTag("lang_vi_chip").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Ngôn ngữ").assertIsDisplayed()
    }

    @Test
    fun `localized labels, notification resources, and Vietnamese E164 formatting work cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val viCtx = LocaleHelper.wrapContext(context, LocaleHelper.LANG_VI)

        val vnMobile = PhoneNumberNormalizer.normalize("090 123 4567")
        assertEquals("+84901234567", vnMobile.e164)
        assertEquals("Việt Nam", LocalizedLabels.formatRegion(viCtx, vnMobile))
        assertEquals("MobiFone", LocalizedLabels.formatCarrier(viCtx, vnMobile.carrierHint))

        val hanoiLandline = PhoneNumberNormalizer.normalize("02438123456")
        assertEquals("+842438123456", hanoiLandline.e164)
        assertEquals("Máy bàn (Hà Nội)", LocalizedLabels.formatCarrier(viCtx, hanoiLandline.carrierHint))

        val hidden = PhoneNumberNormalizer.normalize("PRIVATE")
        assertFalse(hidden.isValid)
        assertEquals("Số ẩn / Riêng tư", LocalizedLabels.formatPhoneDisplay(viCtx, hidden.e164))

        val reasonsText = LocalizedLabels.formatReasons(
            viCtx,
            listOf(ReasonCode.CONFIRMED_SCAM_DB, ReasonCode.EMERGENCY_BYPASS)
        )
        assertTrue(reasonsText.contains("Cơ sở dữ liệu lừa đảo đã xác nhận"))
        assertTrue(reasonsText.contains("Số khẩn cấp luôn được cho phép"))

        assertEquals(R.string.cat_scam, NotificationHelper.categoryLabelRes(CallerCategory.SCAM))
        assertEquals("LỪA ĐẢO", viCtx.getString(NotificationHelper.categoryLabelRes(CallerCategory.SCAM)))
    }
}
