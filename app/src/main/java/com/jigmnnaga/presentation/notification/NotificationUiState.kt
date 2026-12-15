package com.jigmnnaga.presentation.notification

import com.jigmnnaga.presentation.common.error.ErrorType

/** 알림 유형. 유형마다 카드 왼쪽에 보여 주는 아이콘이 다르다. */
enum class ActivityNotificationType { INVITED, DEPARTED, ARRIVED, JOINED, MESSAGE, REMINDER }

/**
 * 알림 목록의 카드 한 장. 초대 알림도 같은 모양으로 보여 준다.
 *
 * @param message "지우가 도착했어요"처럼 알림 본문
 * @param appointmentName "금요일 저녁 모임"처럼 알림이 속한 약속 이름. 알 수 없으면 null이고 카드에 보이지 않는다.
 * @param time "32분 전"처럼 상대 시간. 시각을 모르면 빈 문자열이고 카드에 보이지 않는다.
 * @param unread 아직 읽지 않은 알림이면 true. 카드를 빨간 테두리로 보여 준다.
 */
data class ActivityNotificationItem(
    val id: Long,
    val type: ActivityNotificationType,
    val message: String,
    val appointmentName: String? = null,
    val time: String = "",
    val appointmentId: Long? = null,
    val unread: Boolean = false
)

/** 알림 목록을 서버에서 가져오는 상태. */
enum class NotificationLoadStatus { LOADING, LOADED, ERROR }

/**
 * 알림 화면 UI 상태. 서버가 준 순서(최신순) 그대로 초대·활동 알림을 한 목록에 담는다.
 */
data class NotificationUiState(
    val items: List<ActivityNotificationItem> = emptyList(),
    val loadStatus: NotificationLoadStatus = NotificationLoadStatus.LOADED,
    /** null이면 정상, non-null이면 초기 로드 오류 유형. */
    val loadError: ErrorType? = null,
    val hasNext: Boolean = false,
    val isLoadingMore: Boolean = false
) {
    /** 보여 줄 알림이 없으면 true. */
    val isEmpty: Boolean
        get() = items.isEmpty()
}
