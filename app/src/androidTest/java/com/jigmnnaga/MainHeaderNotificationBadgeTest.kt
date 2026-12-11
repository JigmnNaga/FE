package com.jigmnnaga

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jigmnnaga.core.designsystem.component.MainHeader
import com.jigmnnaga.core.designsystem.component.NOTIFICATION_BADGE_TEST_TAG
import com.jigmnnaga.core.designsystem.theme.JigmnnagaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainHeaderNotificationBadgeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun noBadgeWhenThereAreNoUnreadNotifications() {
        composeRule.setContent {
            JigmnnagaTheme {
                MainHeader(onNotificationClick = {}, onProfileClick = {}, hasUnreadNotification = false)
            }
        }

        composeRule.onNodeWithTag(NOTIFICATION_BADGE_TEST_TAG).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("알림").assertHasClickAction()
    }

    @Test
    fun badgeShowsWhenThereAreUnreadNotifications() {
        composeRule.setContent {
            JigmnnagaTheme {
                MainHeader(onNotificationClick = {}, onProfileClick = {}, hasUnreadNotification = true)
            }
        }

        composeRule.onNodeWithTag(NOTIFICATION_BADGE_TEST_TAG).assertExists()
        composeRule.onNodeWithContentDescription("알림, 안 읽은 알림이 있어요").assertHasClickAction()
    }

    @Test
    fun bellStillClickableWithBadge() {
        var clicks = 0
        composeRule.setContent {
            JigmnnagaTheme {
                MainHeader(onNotificationClick = { clicks++ }, onProfileClick = {}, hasUnreadNotification = true)
            }
        }

        composeRule.onNodeWithContentDescription("알림, 안 읽은 알림이 있어요").performClick()

        assertEquals(1, clicks)
    }

}
