package com.jigmnnaga.presentation.notification

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.jigmnnaga.core.designsystem.theme.JigmnnagaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class NotificationScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val invite = ActivityNotificationItem(
        id = 1,
        type = ActivityNotificationType.INVITED,
        message = "태양님이 약속에 초대했어요",
        appointmentName = "금요일 저녁 모임",
        time = "방금",
        unread = true
    )

    private val activities = listOf(
        ActivityNotificationItem(
            id = 7,
            type = ActivityNotificationType.ARRIVED,
            message = "지우가 도착했어요",
            appointmentName = "금요일 저녁 모임",
            time = "32분 전"
        )
    )

    private fun show(
        state: NotificationUiState,
        onBackClick: () -> Unit = {},
        onItemClick: (Long) -> Unit = {}
    ) {
        composeRule.setContent {
            JigmnnagaTheme {
                NotificationScreen(
                    state = state,
                    onBackClick = onBackClick,
                    onItemClick = onItemClick
                )
            }
        }
    }

    @Test
    fun invitationAndActivityAreShownTogetherWithoutTabs() {
        show(NotificationUiState(items = listOf(invite) + activities))

        composeRule.onNodeWithText("태양님이 약속에 초대했어요").assertIsDisplayed()
        composeRule.onNodeWithText("지우가 도착했어요").assertIsDisplayed()
        composeRule.onNodeWithText("초대").assertDoesNotExist()
        composeRule.onNodeWithText("활동").assertDoesNotExist()
        composeRule.onNodeWithTag("notification-tab-invite").assertDoesNotExist()
        composeRule.onNodeWithTag("notification-tab-activity").assertDoesNotExist()
    }

    @Test
    fun invitationRowForwardsClick() {
        var clickedId: Long? = null
        show(NotificationUiState(items = listOf(invite)), onItemClick = { clickedId = it })

        composeRule.onNodeWithTag("notification-activity-1").performClick()

        assertEquals(1L, clickedId)
    }

    @Test
    fun itemsShowAndForwardClick() {
        var clickedId: Long? = null
        show(NotificationUiState(items = activities), onItemClick = { clickedId = it })

        composeRule.onNodeWithText("지우가 도착했어요").assertIsDisplayed()
        composeRule.onNodeWithTag("notification-activity-7").performClick()

        assertEquals(7L, clickedId)
    }

    @Test
    fun cardShowsAppointmentNameMessageAndTime() {
        show(NotificationUiState(items = activities))

        composeRule.onNodeWithText("금요일 저녁 모임").assertIsDisplayed()
        composeRule.onNodeWithText("지우가 도착했어요").assertIsDisplayed()
        composeRule.onNodeWithText("32분 전").assertIsDisplayed()
    }

    @Test
    fun unreadActivityHasUnreadStateAndReadActivityDoesNot() {
        show(
            NotificationUiState(
                items = listOf(
                    ActivityNotificationItem(
                        1, ActivityNotificationType.DEPARTED, "민준이 출발했어요", "스터디 모임", "14분 전", unread = true
                    ),
                    ActivityNotificationItem(
                        2, ActivityNotificationType.ARRIVED, "지우가 도착했어요", "금요일 저녁 모임", "32분 전", unread = false
                    )
                )
            )
        )

        // 안 읽은 알림은 빨간 테두리로 보이므로, 화면 읽기에서도 "안 읽은 알림"으로 알려 준다.
        composeRule.onNodeWithTag("notification-activity-1")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "안 읽은 알림"))
        composeRule.onNodeWithTag("notification-activity-2")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))
    }

    @Test
    fun emptyListShowsEmptyMessage() {
        show(NotificationUiState())

        composeRule.onNodeWithTag("notification-empty").assertIsDisplayed()
        composeRule.onNodeWithText("아직 알림이 없어요").assertIsDisplayed()
    }

    @Test
    fun backButtonInvokesCallback() {
        var backClicked = false
        show(NotificationUiState(), onBackClick = { backClicked = true })

        composeRule.onNodeWithText("알림").assertIsDisplayed()
        composeRule.onNodeWithTag("notification-screen").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("뒤로가기").performClick()

        assertEquals(true, backClicked)
    }
}
