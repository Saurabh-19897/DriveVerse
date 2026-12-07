package com.driveverse.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
        composeRule.onNodeWithText("Appearance").assertIsDisplayed()
        composeRule.onNodeWithTag("theme-DARK", useUnmergedTree = true).performClick()
        composeRule.onNode(hasTestTag("theme-DARK"), useUnmergedTree = true).assertIsSelected()

        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Appearance").assertIsDisplayed()
        composeRule.onNode(hasTestTag("theme-DARK"), useUnmergedTree = true).assertIsSelected()
    }
}
