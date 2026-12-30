package com.mockmate.ai

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.mockmate.ai.core.components.BottomNavTab
import com.mockmate.ai.core.components.MockMateBottomBar
import com.mockmate.ai.core.theme.MockMateTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MockMateUiSmokeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun bottomBar_displaysFiveDestinationsAndInvokesCallback() {
        var clickedTab: BottomNavTab? = null
        composeTestRule.setContent {
            MockMateTheme {
                MockMateBottomBar(
                    currentRoute = BottomNavTab.HOME.route,
                    onNavigate = { clickedTab = it }
                )
            }
        }

        composeTestRule.onNodeWithText("Home").assertIsDisplayed()
        composeTestRule.onNodeWithText("Interviews").assertIsDisplayed()
        composeTestRule.onNodeWithText("AI Coach").assertIsDisplayed()
        composeTestRule.onNodeWithText("Analytics").assertIsDisplayed()
        composeTestRule.onNodeWithText("Profile").assertIsDisplayed()

        composeTestRule.onNodeWithText("AI Coach").performClick()
        assertEquals(BottomNavTab.COACH, clickedTab)
    }
}
