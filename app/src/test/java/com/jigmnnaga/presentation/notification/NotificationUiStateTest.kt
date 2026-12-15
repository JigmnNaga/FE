package com.jigmnnaga.presentation.notification

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationUiStateTest {

    private val invite = ActivityNotificationItem(
        id = 1,
        type = ActivityNotificationType.INVITED,
        message = "태양님이 약속에 초대했어요",
        appointmentName = "금요일 저녁 모임",
        time = "방금"
    )

    private val activity = ActivityNotificationItem(
        id = 2,
        type = ActivityNotificationType.ARRIVED,
        message = "지우가 도착했어요",
        appointmentName = "금요일 저녁 모임",
        time = "32분 전"
    )

    @Test
    fun `초기 상태는 알림이 없다`() {
        assertTrue(NotificationUiState().isEmpty)
    }

    @Test
    fun `초대 알림만 있어도 비어 있지 않다`() {
        assertFalse(NotificationUiState(items = listOf(invite)).isEmpty)
    }

    @Test
    fun `활동 알림만 있어도 비어 있지 않다`() {
        assertFalse(NotificationUiState(items = listOf(activity)).isEmpty)
    }
}
