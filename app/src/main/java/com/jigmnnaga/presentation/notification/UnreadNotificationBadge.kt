package com.jigmnnaga.presentation.notification

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jigmnnaga.di.NotificationEntryPoint
import com.jigmnnaga.domain.model.NotificationResult
import com.jigmnnaga.domain.repository.NotificationRealtime
import com.jigmnnaga.domain.repository.NotificationRepository
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 헤더 종 아이콘에 보여 줄 안 읽은 알림 수. 앱 전체에서 하나를 같이 쓴다.
 *
 * 헤더가 있는 화면(홈·달력)이 보이는 동안 [attach]로 붙어 있으면 새 알림이 올 때마다 수를 하나씩 올리고,
 * 화면에 들어오거나 앱으로 돌아올 때 [refresh]로 서버 값에 맞춘다. 알림을 읽으면 서버 값이 줄어 점이 사라진다.
 */
class UnreadNotificationBadge(
    private val repository: NotificationRepository,
    private val realtime: NotificationRealtime,
    private val scope: CoroutineScope
) {
    private val lock = Any()
    private var holders = 0
    private var listening: Job? = null

    private val _count = MutableStateFlow(0L)
    val count: StateFlow<Long> = _count.asStateFlow()

    /** 새 알림 수신을 시작한다. [attach]한 만큼 [detach]해야 수신을 멈춘다. */
    fun attach() {
        synchronized(lock) {
            if (++holders == 1) {
                listening = scope.launch {
                    realtime.incoming().collect { notification ->
                        if (!notification.read) _count.update { it + 1 }
                    }
                }
            }
        }
        realtime.connect()
    }

    fun detach() {
        val job = synchronized(lock) {
            if (holders == 0) return
            holders--
            if (holders == 0) listening.also { listening = null } else null
        }
        job?.cancel()
    }

    /** 서버의 안 읽은 알림 수로 맞춘다. 실패하면 지금 값을 그대로 둔다. */
    fun refresh() {
        scope.launch {
            val result = repository.getUnreadCount()
            if (result is NotificationResult.Success) _count.value = result.value
        }
    }
}

/**
 * 헤더 종 아이콘에 안 읽은 알림 점을 보여야 하면 true. 홈·달력 Route에서 부른다.
 * 화면이 보이는 동안 새 알림을 받고, 화면이 다시 보일 때마다 서버 값으로 맞춘다.
 */
@Composable
fun rememberHasUnreadNotification(): Boolean {
    val applicationContext = LocalContext.current.applicationContext
    val badge = remember(applicationContext) {
        EntryPointAccessors.fromApplication(applicationContext, NotificationEntryPoint::class.java)
            .unreadNotificationBadge()
    }
    DisposableEffect(badge) {
        badge.attach()
        onDispose { badge.detach() }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { badge.refresh() }
    val count by badge.count.collectAsStateWithLifecycle()
    return count > 0
}
