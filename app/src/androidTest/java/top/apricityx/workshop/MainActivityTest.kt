package top.apricityx.workshop

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class MainActivityTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun dismissUsageNoticeIfShown() {
        if (composeRule.onAllNodesWithText("Got it").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("Got it").performClick()
        }
    }

    @Test
    fun libraryTabs_areVisibleByDefault() {
        dismissUsageNoticeIfShown()
        composeRule.onNodeWithTag("gameLibraryTab").assertIsDisplayed()
        composeRule.onNodeWithTag("modLibraryTab").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Add Game").assertIsDisplayed()
    }

    @Test
    fun modLibraryDisplayModeToggle_switchesMode() {
        dismissUsageNoticeIfShown()
        composeRule.onNodeWithTag("modLibraryTab").performClick()
        composeRule.onNodeWithContentDescription("Check for mod updates").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Switch to overview").assertIsDisplayed()
        composeRule.onNodeWithTag("modLibraryDisplayModeToggle").performClick()
        composeRule.onNodeWithContentDescription("Switch to large preview").assertIsDisplayed()
        composeRule.onNodeWithTag("modLibraryDisplayModeToggle").performClick()
        composeRule.onNodeWithContentDescription("Switch to compact list").assertIsDisplayed()
    }
}
