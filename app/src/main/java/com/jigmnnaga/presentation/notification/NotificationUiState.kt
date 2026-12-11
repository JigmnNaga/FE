package com.jigmnnaga.presentation.notification

import com.jigmnnaga.presentation.common.error.ErrorType

/** 알림 유형. 유형마다 앞에 붙는 이모지가 다르다. */
enum class ActivityNotificationType { INVITED, DEPARTED, ARRIVED, JOINED, MESSAGE, REMINDER }

/**
 * 알림 목록의 한 줄. 초대 알림도 같은 모양으로 보여 준다.
 *
 * @param message "지우가 도착했어요"처럼 알림 본문
 * @param subtitle "금요일 저녁 모임 · 32분 전"처럼 약속명과 시간을 합친 문구
 * @param unread 아직 읽지 않은 알림이면 true. 제목을 굵게 하고 오른쪽에 점을 보여 준다.
 */
data class ActivityNotificationItem(
    val id: Long,
    val type: ActivityNotificationType,
    val message: String,
    val subtitle: String,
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
