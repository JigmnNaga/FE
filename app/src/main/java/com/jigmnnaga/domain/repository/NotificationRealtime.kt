package com.jigmnnaga.domain.repository

import com.jigmnnaga.domain.model.AppNotification
import kotlinx.coroutines.flow.Flow

/**
 * 새 알림을 실시간(STOMP)으로 받는다. 서버가 내게만 보내는 `/user/queue/notifications`를 구독한다.
 *
 * 연결은 앱 전체가 하나라서 [connect]는 연결이 이미 있으면 아무것도 하지 않는다.
 * 채팅·위치 공유가 연결을 끊어도 다음 [connect]에서 다시 연결된다.
 */
interface NotificationRealtime {
    /** 연결을 요청한다. 이미 연결됐거나 연결 중이면 그대로 둔다. */
    fun connect()

    /** 새로 도착한 알림. 모으는 동안만 구독하고, 연결 전에 모아도 연결되면 받기 시작한다. */
    fun incoming(): Flow<AppNotification>
}
