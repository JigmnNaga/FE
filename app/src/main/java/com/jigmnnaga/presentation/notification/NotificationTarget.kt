package com.jigmnnaga.presentation.notification

import com.jigmnnaga.domain.model.NotificationType
import com.jigmnnaga.presentation.appointment.AppointmentDateTimeDestination
import com.jigmnnaga.presentation.appointment.AppointmentFinalConfirmationDestination
import com.jigmnnaga.presentation.appointment.AppointmentManageDestination
import com.jigmnnaga.presentation.appointment.AppointmentRoomDestination
import com.jigmnnaga.presentation.appointment.AppointmentRoomInitialTab
import com.jigmnnaga.presentation.appointment.HostAppointmentConfirmationDestination

/** 알림을 눌렀을 때 이동할 화면. */
enum class NotificationTarget {
    /** 약속방(채팅 탭). */
    ROOM,

    /** 약속방의 지도·현황 탭. */
    ROOM_MAP_STATUS,

    /** 희망 날짜·시간 선택 화면. */
    DATE_TIME,

    /** 최종 참석 여부 화면. */
    FINAL_CONFIRMATION,

    /** 방장 약속 확정 화면. */
    HOST_CONFIRMATION,

    /** 방장 약속방 관리 화면. */
    MANAGE,

    /** 이동하지 않는다. 읽음 처리만 한다. */
    NONE
}

/** 알림 종류에 맞는 이동 화면을 정한다. */
internal fun NotificationType.toNotificationTarget(): NotificationTarget = when (this) {
    NotificationType.SCHEDULE_INPUT_REQUESTED,
    NotificationType.VOTE_DEADLINE_SOON -> NotificationTarget.DATE_TIME

    NotificationType.ATTENDANCE_REQUESTED -> NotificationTarget.FINAL_CONFIRMATION

    NotificationType.DEPARTURE_INPUT_REQUESTED,
    NotificationType.DEPARTURE_PREPARATION_REMINDER,
    NotificationType.DEPARTURE_START_TIME_REMINDER,
    NotificationType.DEPARTED,
    NotificationType.LATE_EXPECTED,
    NotificationType.ARRIVED,
    NotificationType.ARRIVAL_APPROVAL_REQUESTED,
    NotificationType.ARRIVAL_APPROVED,
    NotificationType.ARRIVAL_REJECTED,
    NotificationType.ARRIVAL_APPROVAL_CANCELLED,
    NotificationType.CORRECTION_REQUESTED,
    NotificationType.CORRECTION_APPROVED,
    NotificationType.CORRECTION_REJECTED -> NotificationTarget.ROOM_MAP_STATUS

    NotificationType.RESPONSE_DEADLINE_CLOSED -> NotificationTarget.HOST_CONFIRMATION

    NotificationType.RESCHEDULE_REQUESTED -> NotificationTarget.MANAGE

    NotificationType.APPOINTMENT_CANCELED,
    NotificationType.KICKED -> NotificationTarget.NONE

    NotificationType.INVITED,
    NotificationType.APPOINTMENT_CONFIRMED,
    NotificationType.APPOINTMENT_CHANGED,
    NotificationType.APPOINTMENT_SOON,
    NotificationType.HOST_DELEGATED,
    NotificationType.OTHER -> NotificationTarget.ROOM
}

/**
 * 푸시 알림을 눌러 약속방으로 들어갈 때 열 탭. 출발·도착·도착 승인처럼 지도·현황 탭에서 처리하는 알림이면 지도·현황 탭,
 * 채팅 메시지를 포함한 나머지는 채팅 탭이다. [type]은 FCM data의 `type` 문자열이다.
 */
internal fun pushRoomTab(type: String?): AppointmentRoomInitialTab =
    if (NotificationType.from(type).toNotificationTarget() == NotificationTarget.ROOM_MAP_STATUS) {
        AppointmentRoomInitialTab.MAP_STATUS
    } else {
        AppointmentRoomInitialTab.CHAT
    }

/** [appointmentId] 약속의 이 화면으로 가는 목적지. [NotificationTarget.NONE]은 호출하지 않는다. */
internal fun NotificationTarget.toDestination(appointmentId: Long): Any = when (this) {
    NotificationTarget.ROOM,
    NotificationTarget.NONE -> AppointmentRoomDestination(appointmentId)

    NotificationTarget.ROOM_MAP_STATUS ->
        AppointmentRoomDestination(appointmentId, AppointmentRoomInitialTab.MAP_STATUS)

    NotificationTarget.DATE_TIME -> AppointmentDateTimeDestination(appointmentId)
    NotificationTarget.FINAL_CONFIRMATION -> AppointmentFinalConfirmationDestination(appointmentId)
    NotificationTarget.HOST_CONFIRMATION -> HostAppointmentConfirmationDestination(appointmentId)
    NotificationTarget.MANAGE -> AppointmentManageDestination(appointmentId)
}
