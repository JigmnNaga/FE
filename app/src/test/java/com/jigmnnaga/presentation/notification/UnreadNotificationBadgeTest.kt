package com.jigmnnaga.presentation.notification

import com.jigmnnaga.domain.model.AppNotification
import com.jigmnnaga.domain.model.NotificationPage
import com.jigmnnaga.domain.model.NotificationResult
import com.jigmnnaga.domain.model.NotificationType
import com.jigmnnaga.domain.repository.NotificationRealtime
import com.jigmnnaga.domain.repository.NotificationRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class UnreadNotificationBadgeTest {

    private class FakeRepository : NotificationRepository {
        var unread: NotificationResult<Long> = NotificationResult.Success(0)

        override suspend fun getNotifications(cursor: Long?, size: Int): NotificationResult<NotificationPage> =
            NotificationResult.Failure(retryable = false)

        override suspend fun getUnreadCount(): NotificationResult<Long> = unread

        override suspend fun readNotification(notificationId: Long): NotificationResult<Unit> =
            NotificationResult.Success(Unit)

        override suspend fun readAllNotifications(): NotificationResult<Long> = NotificationResult.Success(0)
    }

    private class FakeRealtime : NotificationRealtime {
        val flow = MutableSharedFlow<AppNotification>(extraBufferCapacity = 8)
        var connectCalls = 0

        override fun connect() {
            connectCalls++
        }

        override fun incoming(): Flow<AppNotification> = flow
    }

    private val repo = FakeRepository()
    private val realtime = FakeRealtime()
    private val badge = UnreadNotificationBadge(repo, realtime, CoroutineScope(UnconfinedTestDispatcher()))

    private fun notification(id: Long, read: Boolean = false) =
        AppNotification(id, NotificationType.INVITED, "초대", "", 1L, read, null)

    @Test
    fun `처음에는 0이고 새로 맞추면 서버 값이 된다`() {
        assertEquals(0L, badge.count.value)

        repo.unread = NotificationResult.Success(4)
        badge.refresh()

        assertEquals(4L, badge.count.value)
    }

    @Test
    fun `새로 맞추기에 실패하면 지금 값을 그대로 둔다`() {
        repo.unread = NotificationResult.Success(2)
        badge.refresh()

        repo.unread = NotificationResult.Failure(retryable = true)
        badge.refresh()
        assertEquals(2L, badge.count.value)

        repo.unread = NotificationResult.LoginRequired
        badge.refresh()
        assertEquals(2L, badge.count.value)
    }

    @Test
    fun `붙어 있는 동안 안 읽은 새 알림이 오면 하나씩 늘어난다`() {
        badge.attach()

        realtime.flow.tryEmit(notification(1))
        realtime.flow.tryEmit(notification(2))

        assertEquals(2L, badge.count.value)
        assertEquals(1, realtime.connectCalls)
    }

    @Test
    fun `이미 읽은 알림은 세지 않는다`() {
        badge.attach()

        realtime.flow.tryEmit(notification(1, read = true))

        assertEquals(0L, badge.count.value)
    }

    @Test
    fun `떼어 내면 새 알림을 세지 않고 다시 붙이면 다시 센다`() {
        badge.attach()
        badge.detach()
        realtime.flow.tryEmit(notification(1))
        assertEquals(0L, badge.count.value)

        badge.attach()
        realtime.flow.tryEmit(notification(2))
        assertEquals(1L, badge.count.value)
    }

    @Test
    fun `붙인 화면이 둘이면 둘 다 떼어야 멈춘다`() {
        badge.attach()
        badge.attach()
        badge.detach()

        realtime.flow.tryEmit(notification(1))
        assertEquals(1L, badge.count.value)

        badge.detach()
        realtime.flow.tryEmit(notification(2))
        assertEquals(1L, badge.count.value)
    }

    @Test
    fun `붙이지 않고 떼어도 문제없다`() {
        badge.detach()
        badge.attach()
        realtime.flow.tryEmit(notification(1))
        assertEquals(1L, badge.count.value)
    }
}
