package com.jigmnnaga.data.repository

import com.jigmnnaga.core.websocket.StompClient
import com.jigmnnaga.data.mapper.toDomain
import com.jigmnnaga.data.remote.dto.NotificationDto
import com.jigmnnaga.domain.model.AppNotification
import com.jigmnnaga.domain.repository.NotificationRealtime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.serialization.json.Json

/** 공통 [StompClient] 위에서 내 알림 목적지를 구독한다. */
class StompNotificationRealtime(
    private val stomp: StompClient,
    private val json: Json
) : NotificationRealtime {

    override fun connect() = stomp.connect()

    override fun incoming(): Flow<AppNotification> =
        stomp.subscribe(NOTIFICATION_DESTINATION).mapNotNull { message ->
            try {
                json.decodeFromString<NotificationDto>(message.body).toDomain()
            } catch (e: Exception) {
                null
            }
        }

    private companion object {
        const val NOTIFICATION_DESTINATION = "/user/queue/notifications"
    }
}
