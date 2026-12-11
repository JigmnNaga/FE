package com.jigmnnaga.di

import com.jigmnnaga.core.websocket.StompClient
import com.jigmnnaga.data.remote.api.NotificationApi
import com.jigmnnaga.data.repository.NotificationRepositoryImpl
import com.jigmnnaga.data.repository.StompNotificationRealtime
import com.jigmnnaga.domain.repository.NotificationRealtime
import com.jigmnnaga.domain.repository.NotificationRepository
import com.jigmnnaga.presentation.notification.UnreadNotificationBadge
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class NotificationModule {

    @Binds
    @Singleton
    abstract fun bindNotificationRepository(
        impl: NotificationRepositoryImpl
    ): NotificationRepository

    companion object {
        @Provides
        @Singleton
        fun provideNotificationApi(retrofit: Retrofit): NotificationApi =
            retrofit.create(NotificationApi::class.java)

        @Provides
        @Singleton
        fun provideNotificationRealtime(stompClient: StompClient, json: Json): NotificationRealtime =
            StompNotificationRealtime(stompClient, json)

        @Provides
        @Singleton
        fun provideUnreadNotificationBadge(
            repository: NotificationRepository,
            realtime: NotificationRealtime
        ): UnreadNotificationBadge = UnreadNotificationBadge(
            repository = repository,
            realtime = realtime,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        )
    }
}

/**
 * Hilt가 직접 만들지 않는 [com.jigmnnaga.presentation.notification.NotificationViewModel]과
 * 홈·달력 헤더에 저장소·실시간 수신·안 읽은 알림 수를 넘겨 주기 위한 진입점이다.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface NotificationEntryPoint {
    fun notificationRepository(): NotificationRepository
    fun notificationRealtime(): NotificationRealtime
    fun unreadNotificationBadge(): UnreadNotificationBadge
}
