package com.jigmnnaga.domain.model

/** 서버가 보내는 알림 유형. 모르는 값은 [OTHER]로 받는다. */
enum class NotificationType {
    INVITED,
    SCHEDULE_INPUT_REQUESTED,
    APPOINTMENT_CONFIRMED,
    APPOINTMENT_CHANGED,
    APPOINTMENT_CANCELED,
    ATTENDANCE_REQUESTED,
    DEPARTURE_INPUT_REQUESTED,
    DEPARTURE_PREPARATION_REMINDER,
    DEPARTURE_START_TIME_REMINDER,
    DEPARTED,
    LATE_EXPECTED,
    ARRIVED,
    HOST_DELEGATED,
    KICKED,
    VOTE_DEADLINE_SOON,
    RESPONSE_DEADLINE_CLOSED,
    APPOINTMENT_SOON,
    RESCHEDULE_REQUESTED,

    /** 다른 참여자가 도착 확인을 요청했다. */
    ARRIVAL_APPROVAL_REQUESTED,

    /** 내 도착 확인 요청이 승인됐다. */
    ARRIVAL_APPROVED,

    /** 내 도착 확인 요청이 거절됐다. */
    ARRIVAL_REJECTED,

    /** 다른 참여자의 도착 확인 요청이 취소됐다(직접 취소 또는 참여자 이탈로 자동 취소). */
    ARRIVAL_APPROVAL_CANCELLED,

    /** 다른 참여자가 도착 시각 수정을 요청했다. */
    CORRECTION_REQUESTED,

    /** 내 도착 시각 수정 요청이 승인됐다. */
    CORRECTION_APPROVED,

    /** 내 도착 시각 수정 요청이 거절됐다. */
    CORRECTION_REJECTED,
    OTHER;

    companion object {
        /** 서버 알림 종류 문자열(대소문자 무시)을 알림 종류로. 모르는 값이나 null은 [OTHER]다. */
        fun from(value: String?): NotificationType {
            val name = value?.uppercase() ?: return OTHER
            return entries.firstOrNull { it.name == name } ?: OTHER
        }

        /** 수동 도착 승인 알림 종류. 모두 약속방 지도·현황 탭에서 처리한다. */
        val ArrivalApprovalTypes: Set<NotificationType> = setOf(
            ARRIVAL_APPROVAL_REQUESTED,
            ARRIVAL_APPROVED,
            ARRIVAL_REJECTED,
            ARRIVAL_APPROVAL_CANCELLED,
            CORRECTION_REQUESTED,
            CORRECTION_APPROVED,
            CORRECTION_REJECTED
        )
    }
}

/**
 * 알림 한 건.
 *
 * @param createdAtMillis 서버가 준 생성 시각을 기기 시간대 기준 epoch 밀리초로 바꾼 값. 읽지 못하면 null
 */
data class AppNotification(
    val id: Long,
    val type: NotificationType,
    val title: String,
    val body: String,
    val appointmentId: Long?,
    val read: Boolean,
    val createdAtMillis: Long?
)

data class NotificationPage(
    val items: List<AppNotification>,
    val nextCursor: Long?,
    val hasNext: Boolean
)

/** 알림 API 호출 결과. */
sealed interface NotificationResult<out T> {
    data class Success<T>(val value: T) : NotificationResult<T>
    data object LoginRequired : NotificationResult<Nothing>
    data class Failure(val retryable: Boolean, val isNetworkError: Boolean = false) : NotificationResult<Nothing>
}
