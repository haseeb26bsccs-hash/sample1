package com.sportscoach.board

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.sportscoach.board.data.InMemoryCoachRepository
import com.sportscoach.board.ui.CoachBoardViewModel
import com.sportscoach.board.ui.SportsCoachApp
import com.sportscoach.board.ui.theme.SportsCoachBoardTheme
import org.junit.Rule
import org.junit.Test

class SportsCoachAppTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun appDisplaysCoachBoardTitleAndTabs() {
        val vm = CoachBoardViewModel(InMemoryCoachRepository())
        composeTestRule.setContent {
            SportsCoachBoardTheme {
                SportsCoachApp(viewModel = vm)
            }
        }
        composeTestRule.onNodeWithText("SportsCoach Board").assertExists()
        composeTestRule.onNodeWithText("Sessions").assertExists()
        composeTestRule.onNodeWithText("Tactics").assertExists()
        composeTestRule.onNodeWithText("Attendance").assertExists()
        composeTestRule.onNodeWithText("Fitness").assertExists()
    }
}
