package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase1AuthCujRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `onboarding to DPDP consent and OTP sandbox flow completes to home hub`() {
        composeRule.waitForIdle()

        // 1. Skip onboarding
        composeRule.onNodeWithTag("onboarding_skip_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // 2. DPDP consent button disabled until all 3 disclosures accepted
        composeRule.onNodeWithTag("dpdp_accept_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("dpdp_checkbox_profile").performClick()
        composeRule.onNodeWithTag("dpdp_checkbox_location").performClick()
        composeRule.onNodeWithTag("dpdp_checkbox_kyc").performClick()
        composeRule.onNodeWithTag("dpdp_accept_button").assertIsEnabled().performClick()
        composeRule.waitForIdle()

        // 3. Phone OTP entry
        composeRule.onNodeWithTag("phone_number_input").performTextInput("9876543210")
        composeRule.onNodeWithTag("send_otp_button").performClick()
        composeRule.waitForIdle()

        // 4. Verify OTP
        composeRule.onNodeWithTag("otp_code_input").performTextInput("123456")
        composeRule.onNodeWithTag("verify_otp_button").performClick()
        composeRule.waitForIdle()

        // 5. Complete Profile
        composeRule.onNodeWithTag("profile_name_input").performTextInput("Rohan Verma")
        composeRule.onNodeWithTag("profile_city_input").performTextInput("Bengaluru")
        composeRule.onNodeWithTag("save_profile_button").performClick()
        composeRule.waitForIdle()

        // 6. Verify Home Hub & DB & RLS tab
        composeRule.onNodeWithTag("category_card_ac-repair").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_schema_tab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("schema_table_profiles").assertIsDisplayed()
    }
}
