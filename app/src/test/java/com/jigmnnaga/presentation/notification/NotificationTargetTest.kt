package com.jigmnnaga.presentation.notification

import com.jigmnnaga.domain.model.NotificationType
import com.jigmnnaga.presentation.appointment.AppointmentDateTimeDestination
import com.jigmnnaga.presentation.appointment.AppointmentFinalConfirmationDestination
import com.jigmnnaga.presentation.appointment.AppointmentManageDestination
import com.jigmnnaga.presentation.appointment.AppointmentRoomDestination
import com.jigmnnaga.presentation.appointment.AppointmentRoomInitialTab
import com.jigmnnaga.presentation.appointment.HostAppointmentConfirmationDestination
import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationTargetTest {

    private fun target(type: NotificationType) = type.toNotificationTarget()

    @Test
    fun `일정과 투표 알림은 날짜·시간 고르기로 간다`() {
        assertEquals(NotificationTarget.DATE_TIME, target(NotificationType.SCHEDULE_INPUT_REQUESTED))
        assertEquals(NotificationTarget.DATE_TIME, target(NotificationType.VOTE_DEADLINE_SOON))
    }

    @Test
    fun `참석 여부 알림은 최종 참석 여부로 간다`() {
        assertEquals(NotificationTarget.FINAL_CONFIRMATION, target(NotificationType.ATTENDANCE_REQUESTED))
    }

    @Test
    fun `출발과 도착 알림은 약속방 지도·현황 탭으로 간다`() {
        listOf(
            NotificationType.DEPARTURE_INPUT_REQUESTED,
            NotificationType.DEPARTURE_PREPARATION_REMINDER,
            NotificationType.DEPARTURE_START_TIME_REMINDER,
            NotificationType.DEPARTED,
            NotificationType.LATE_EXPECTED,
            NotificationType.ARRIVED
        ).forEach { assertEquals(it.name, NotificationTarget.ROOM_MAP_STATUS, target(it)) }
    }

    @Test
    fun `방장 알림은 방장 화면으로 간다`() {
        assertEquals(NotificationTarget.HOST_CONFIRMATION, target(NotificationType.RESPONSE_DEADLINE_CLOSED))
        assertEquals(NotificationTarget.MANAGE, target(NotificationType.RESCHEDULE_REQUESTED))
    }

    @Test
    fun `취소와 내보내기 알림은 이동하지 않는다`() {
        assertEquals(NotificationTarget.NONE, target(NotificationType.APPOINTMENT_CANCELED))
        assertEquals(NotificationTarget.NONE, target(NotificationType.KICKED))
    }

    @Test
    fun `나머지 알림은 약속방으로 간다`() {
        listOf(
            NotificationType.INVITED,
            NotificationType.APPOINTMENT_CONFIRMED,
            NotificationType.APPOINTMENT_CHANGED,
            NotificationType.APPOINTMENT_SOON,
            NotificationType.HOST_DELEGATED,
            NotificationType.OTHER
        ).forEach { assertEquals(it.name, NotificationTarget.ROOM, target(it)) }
    }

    @Test
    fun `모든 알림 종류가 이동 화면을 가진다`() {
        // when이 모든 종류를 다루는지 컴파일뿐 아니라 실행으로도 확인한다.
        NotificationType.values().forEach { target(it) }
    }

    @Test
    fun `이동 화면마다 알맞은 목적지를 만든다`() {
        assertEquals(AppointmentRoomDestination(5L), NotificationTarget.ROOM.toDestination(5L))
        assertEquals(
            AppointmentRoomDestination(5L, AppointmentRoomInitialTab.MAP_STATUS),
            NotificationTarget.ROOM_MAP_STATUS.toDestination(5L)
        )
        assertEquals(AppointmentDateTimeDestination(5L), NotificationTarget.DATE_TIME.toDestination(5L))
        assertEquals(
            AppointmentFinalConfirmationDestination(5L),
            NotificationTarget.FINAL_CONFIRMATION.toDestination(5L)
        )
        assertEquals(
            HostAppointmentConfirmationDestination(5L),
            NotificationTarget.HOST_CONFIRMATION.toDestination(5L)
        )
        assertEquals(AppointmentManageDestination(5L), NotificationTarget.MANAGE.toDestination(5L))
    }

    @Test
    fun `도착 승인 알림은 약속방 지도·현황 탭으로 간다`() {
        NotificationType.ArrivalApprovalTypes.forEach {
            assertEquals(it.name, NotificationTarget.ROOM_MAP_STATUS, target(it))
        }
        assertEquals(7, NotificationType.ArrivalApprovalTypes.size)
    }

    @Test
    fun `서버 알림 종류 문자열을 알림 종류로 바꾼다`() {
        assertEquals(NotificationType.ARRIVAL_APPROVAL_REQUESTED, NotificationType.from("ARRIVAL_APPROVAL_REQUESTED"))
        assertEquals(NotificationType.CORRECTION_REJECTED, NotificationType.from("correction_rejected"))
        assertEquals(NotificationType.OTHER, NotificationType.from("CHAT_MESSAGE"))
        assertEquals(NotificationType.OTHER, NotificationType.from(null))
    }

    @Test
    fun `도착 승인 푸시를 누르면 지도·현황 탭, 채팅 푸시는 채팅 탭으로 들어간다`() {
        listOf(
            "ARRIVAL_APPROVAL_REQUESTED",
            "ARRIVAL_APPROVED",
            "ARRIVAL_REJECTED",
            "ARRIVAL_APPROVAL_CANCELLED",
            "CORRECTION_REQUESTED",
            "CORRECTION_APPROVED",
            "CORRECTION_REJECTED"
        ).forEach { assertEquals(it, AppointmentRoomInitialTab.MAP_STATUS, pushRoomTab(it)) }
        assertEquals(AppointmentRoomInitialTab.CHAT, pushRoomTab("CHAT_MESSAGE"))
        assertEquals(AppointmentRoomInitialTab.CHAT, pushRoomTab(null))
    }
}
