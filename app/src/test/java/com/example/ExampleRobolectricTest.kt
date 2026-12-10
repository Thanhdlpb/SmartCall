package com.example

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `app name and CallScreeningService manifest registration are valid`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Cuộc gọi thông minh", appName)

        val intent = Intent("android.telecom.CallScreeningService").apply {
            setPackage(context.packageName)
        }
        val services = context.packageManager.queryIntentServices(intent, PackageManager.GET_META_DATA)
        assertTrue("SscmCallScreeningService must be registered in manifest", services.isNotEmpty())
    }

    @Test
    fun `main screen renders protection toggle, AI card, and navigation tabs`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_protection_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_home").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_lookup").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_ai").assertIsDisplayed()

        composeTestRule.onNodeWithTag("home_list").performScrollToNode(hasTestTag("open_ai_analyst_card"))
        composeTestRule.onNodeWithTag("open_ai_analyst_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_ai").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ai_high_thinking_switch").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_chat_input").assertIsDisplayed()
    }
}
