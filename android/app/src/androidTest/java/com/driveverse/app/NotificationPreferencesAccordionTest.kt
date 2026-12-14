package com.driveverse.app

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.driveverse.app.core.datastore.AppThemeMode
import com.driveverse.app.ui.screens.NotificationPreferencesAccordion
import com.driveverse.app.ui.theme.DriveVerseTheme
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NotificationPreferencesAccordionTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun collapsedByDefaultExpandsAndCollapsesWithoutResettingPreferences() {
        val preferences = mutableStateMapOf("MILESTONE" to false)
        var permissionRequested by mutableStateOf(false)
        composeRule.setContent {
            DriveVerseTheme(AppThemeMode.LIGHT) {
                NotificationPreferencesAccordion(
                    preferences = preferences,
                    enabled = true,
                    onPreferenceChange = { category, enabled -> preferences[category] = enabled },
                    onRequestNotificationPermission = { permissionRequested = true },
                )
            }
        }

        val header = composeRule.onNodeWithTag("notification-preferences-header")
        header.assertHasClickAction()
        header.assertHeightIsAtLeast(48.dp)
        assertEquals("Collapsed", header.fetchSemanticsNode().config[SemanticsProperties.StateDescription])
        composeRule.onNodeWithTag("notification-preferences-content").assertDoesNotExist()

        header.performClick()
        assertEquals("Expanded", header.fetchSemanticsNode().config[SemanticsProperties.StateDescription])
        listOf(
            "Convoy invitations",
            "Trip announcements",
            "Milestones",
            "Pit stop reminders",
            "Vehicle separation",
            "Safety updates",
            "Group communication",
            "Vehicle maintenance",
        ).forEach { label -> composeRule.onNodeWithText(label).assertExists() }

        val milestoneToggle = composeRule.onNodeWithTag("notification-milestone-toggle")
        milestoneToggle.assertIsOff()
        milestoneToggle.performClick()
        milestoneToggle.assertIsOn()

        composeRule.onNodeWithTag("notification-enable-android").performClick()
        assertTrue(permissionRequested)

        header.performClick()
        composeRule.onNodeWithTag("notification-preferences-content").assertDoesNotExist()
        header.performClick()
        composeRule.onNodeWithTag("notification-milestone-toggle").assertIsOn()
    }

    @Test
    fun expandedStateSurvivesSaveableConfigurationRestoration() {
        val restorationTester = StateRestorationTester(composeRule)
        val preferences = mutableStateMapOf("EMERGENCY" to true)
        restorationTester.setContent {
            DriveVerseTheme(AppThemeMode.DARK) {
                NotificationPreferencesAccordion(
                    preferences = preferences,
                    enabled = true,
                    onPreferenceChange = { category, enabled -> preferences[category] = enabled },
                    onRequestNotificationPermission = {},
                )
            }
        }

        composeRule.onNodeWithTag("notification-preferences-header").performClick()
        composeRule.onNodeWithText("Safety updates").assertExists()
        restorationTester.emulateSavedInstanceStateRestore()

        assertEquals(
            "Expanded",
            composeRule.onNodeWithTag("notification-preferences-header").fetchSemanticsNode().config[SemanticsProperties.StateDescription],
        )
        composeRule.onNodeWithText("Safety updates").assertExists()
        composeRule.onNodeWithTag("notification-emergency-toggle").assertIsOn()
    }
}
