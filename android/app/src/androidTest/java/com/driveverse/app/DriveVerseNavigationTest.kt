package com.driveverse.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.espresso.Espresso
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DriveVerseNavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun onboardingLeadsToRestorablePrimaryDestinationsAndThemeControl() {
        composeRule.waitUntil(15_000) {
            composeRule.onAllNodes(hasText("Good evening, Alex")).fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodes(hasText("Plan your journey.")).fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodes(hasText("Plan your journey.")).fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("Skip").performClick()
        }

        composeRule.onNodeWithText("Good evening, Alex").assertIsDisplayed()
        composeRule.onNodeWithTag("nav-vehicles").performClick()
        composeRule.onNodeWithText("Your vehicles").assertIsDisplayed()
        composeRule.onNodeWithTag("nav-trips").performClick()
        composeRule.onNodeWithText("Create a trip").assertIsDisplayed()
        composeRule.onNodeWithTag("nav-convoy").performClick()
        composeRule.onNodeWithText("QR code entry point").assertIsDisplayed()
        composeRule.onNodeWithText("Create convoy").performClick()
        composeRule.onNodeWithText("Not implemented yet").assertIsDisplayed()
        Espresso.pressBack()
        composeRule.onNodeWithText("QR code entry point").assertIsDisplayed()
        composeRule.onNodeWithTag("nav-profile").performClick()
        composeRule.waitUntil(15_000) {
            composeRule.onAllNodes(hasTestTag("auth-sign-in")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Your DriveVerse account").assertExists()
        composeRule.onNodeWithText("Create a new account").performScrollTo().performClick()
        composeRule.onNodeWithTag("auth-email").performScrollTo().performTextInput("not-an-email")
        composeRule.onNodeWithTag("auth-register").performScrollTo().performClick()
        composeRule.onNodeWithText("Enter a valid email address.").performScrollTo()
        composeRule.onNodeWithText("Enter a valid email address.").assertIsDisplayed()
        composeRule.onNodeWithText("Appearance").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("theme-DARK", useUnmergedTree = true).performScrollTo()
        composeRule.onNodeWithTag("theme-DARK", useUnmergedTree = true).performClick()
        composeRule.waitUntil(15_000) {
            composeRule.onAllNodes(hasTestTag("theme-DARK") and isSelected(), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasTestTag("theme-DARK"), useUnmergedTree = true).assertIsSelected()

        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()
        composeRule.waitUntil(15_000) {
            composeRule.onAllNodes(hasTestTag("theme-DARK") and isSelected(), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Appearance").assertIsDisplayed()
        composeRule.onNode(hasTestTag("theme-DARK"), useUnmergedTree = true).assertIsSelected()
    }
}
