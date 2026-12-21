package com.jigmnnaga.presentation.notification

import com.jigmnnaga.data.mapper.parseServerDateTime
import com.jigmnnaga.domain.model.AppNotification
import com.jigmnnaga.domain.model.NotificationType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class NotificationUiMapperTest {

    private val now = 1_000_000_000_000L

    private fun notification(
        id: Long = 1,
        type: NotificationType,
        title: String = "",
        body: String = "",
        read: Boolean = false,
        createdAt: Long? = now - 5 * 60_000L,
        appointmentId: Long? = 9L
    ) = AppNotification(id, type, title, body, appointmentId, read, createdAt)

    @Test
    fun `상대 시간 표기`() {
        assertEquals("방금", formatRelativeTime(now - 10_000L, now))
        assertEquals("5분 전", formatRelativeTime(now - 5 * 60_000L, now))
        assertEquals("3시간 전", formatRelativeTime(now - 3 * 3_600_000L, now))
        assertEquals("어제", formatRelativeTime(now - 30 * 3_600_000L, now))
        assertEquals("", formatRelativeTime(null, now))
    }

    @Test
    fun `초대 알림도 다른 알림과 같은 줄 모양으로 바뀐다`() {
        val item = notification(
            type = NotificationType.INVITED,
            title = "태양님이 '금요일 저녁 모임' 약속에 초대했어요"
        ).toActivityItem(now)
        assertEquals(ActivityNotificationType.INVITED, item.type)
        assertEquals("태양님이 '금요일 저녁 모임' 약속에 초대했어요", item.message)
        assertEquals("금요일 저녁 모임", item.appointmentName)
        assertEquals("5분 전", item.time)
        assertEquals(true, item.unread)
        assertEquals(9L, item.appointmentId)
    }

    @Test
    fun `읽은 초대 알림은 안 읽음 표시가 꺼진다`() {
        val item = notification(type = NotificationType.INVITED, title = "x", read = true).toActivityItem(now)
        assertEquals(false, item.unread)
    }

    @Test
    fun `활동 알림 유형과 부제`() {
        val item = notification(
            type = NotificationType.ATTENDANCE_REQUESTED,
            title = "도착했나요?",
            body = "'스터디 모임' 약속 장소에 도착했는지 알려주세요"
        ).toActivityItem(now)
        assertEquals(ActivityNotificationType.ARRIVED, item.type)
        assertEquals("도착했나요?", item.message)
        assertEquals("스터디 모임", item.appointmentName)
        assertEquals("5분 전", item.time)

        assertEquals(
            ActivityNotificationType.REMINDER,
            notification(type = NotificationType.KICKED).toActivityItem(now).type
        )
    }

    @Test
    fun `약속 이름을 알 수 없으면 비워 두고 시각을 모르면 시간도 비운다`() {
        val item = notification(
            type = NotificationType.KICKED,
            title = "약속방에서 내보내졌어요",
            body = "약속방에서 내보내졌어요.",
            createdAt = null
        ).toActivityItem(now)
        assertNull(item.appointmentName)
        assertEquals("", item.time)
    }

    @Test
    fun `활동 알림은 읽지 않았으면 안 읽음 표시가 켜진다`() {
        assertEquals(true, notification(type = NotificationType.KICKED, read = false).toActivityItem(now).unread)
        assertEquals(false, notification(type = NotificationType.KICKED, read = true).toActivityItem(now).unread)
    }

    @Test
    fun `초대와 다른 알림을 탭 없이 받은 순서 그대로 한 목록에 담는다`() {
        val items = listOf(
            notification(id = 3, type = NotificationType.APPOINTMENT_CONFIRMED, title = "b"),
            notification(id = 2, type = NotificationType.INVITED, title = "a"),
            notification(id = 1, type = NotificationType.KICKED, title = "c")
        ).toItems(now)
        assertEquals(listOf(3L, 2L, 1L), items.map { it.id })
        assertEquals(ActivityNotificationType.INVITED, items[1].type)
    }

    @Test
    fun `서버 시각 문자열을 읽고 잘못된 값은 null`() {
        assertNotNull(parseServerDateTime("2026-11-14T13:20:15.123456"))
        assertNull(parseServerDateTime("not a date"))
        assertNull(parseServerDateTime("2026-13-45T99:00:00"))
    }

    @Test
    fun `도착 승인 알림은 도착 아이콘으로 보이고 약속 이름을 꺼낸다`() {
        NotificationType.ArrivalApprovalTypes.forEach { type ->
            val item = notification(
                type = type,
                title = "태양님이 도착했다고 알렸어요",
                body = "'금요일 저녁 모임'에서 도착 시각을 확인해 주세요."
            ).toActivityItem(now)
            assertEquals(type.name, ActivityNotificationType.ARRIVED, item.type)
            assertEquals("금요일 저녁 모임", item.appointmentName)
        }
    }
}
