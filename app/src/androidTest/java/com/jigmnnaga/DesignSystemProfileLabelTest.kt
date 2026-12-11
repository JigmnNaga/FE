package com.jigmnnaga

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jigmnnaga.core.designsystem.component.MainHeader
import com.jigmnnaga.core.designsystem.theme.JigmnnagaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DesignSystemProfileLabelTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun mainHeaderShowsProfileAvatarWithNickname() {
        composeRule.setContent {
            JigmnnagaTheme {
                MainHeader(onNotificationClick = {}, onProfileClick = {}, profileNickname = "김민지입니다아주아주긴이름")
            }
        }

        composeRule.onNodeWithContentDescription("프로필").assertExists()
        composeRule.onNodeWithContentDescription("프로필").assertHasClickAction()
    }

    @Test
    fun mainHeaderShowsProfileAvatarWithLeadingWhitespaceNickname() {
        composeRule.setContent {
            JigmnnagaTheme {
                MainHeader(onNotificationClick = {}, onProfileClick = {}, profileNickname = "  지민")
            }
        }

        composeRule.onNodeWithContentDescription("프로필").assertExists()
        composeRule.onNodeWithContentDescription("프로필").assertHasClickAction()
    }

    @Test
    fun mainHeaderShowsProfileAvatarWithoutNickname() {
        composeRule.setContent {
            JigmnnagaTheme {
                MainHeader(onNotificationClick = {}, onProfileClick = {})
            }
        }

        composeRule.onAllNodesWithContentDescription("프로필").assertCountEquals(1)
    }
}
