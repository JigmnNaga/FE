package com.jigmnnaga.presentation.notification

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.jigmnnaga.presentation.common.error.ErrorScreen

/**
 * 알림 화면 진입점. 화면이 보일 때마다 목록을 불러오거나 새로 맞추고, ViewModel이 보내는 이벤트를 호스트에 넘긴다.
 * 로그인이 필요하면 [onLoginRequired]에 로그인 뒤 다시 불러오는 동작을 넘긴다.
 */
@Composable
fun NotificationRoute(
    viewModel: NotificationViewModel,
    onBack: () -> Unit,
    onOpenAppointment: (appointmentId: Long, target: NotificationTarget) -> Unit,
    onLoginRequired: (resumeAfterLogin: () -> Unit) -> Unit
) {
    val state by viewModel.state.collectAsState()
    val event by viewModel.event.collectAsState()

    // 처음 들어올 때는 불러오고, 다른 화면에 다녀오거나 앱으로 돌아오면 목록을 최신으로 맞춘다.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    LaunchedEffect(event) {
        when (val current = event) {
            NotificationEvent.LoginRequired -> onLoginRequired(viewModel::load)
            is NotificationEvent.OpenAppointment -> onOpenAppointment(current.appointmentId, current.target)
            null -> return@LaunchedEffect
        }
        viewModel.consumeEvent()
    }

    // 초기 로드 실패 → 전체 화면 오류 표시
    state.loadError?.takeIf { state.isCurrentTabEmpty }?.let { errorType ->
        ErrorScreen(type = errorType, onActionClick = viewModel::load)
        return
    }

    NotificationScreen(
        state = state,
        onBackClick = onBack,
        onTabSelect = viewModel::onTabSelect,
        onInviteConfirmClick = viewModel::onNotificationClick,
        onActivityClick = viewModel::onNotificationClick,
        onLoadMore = viewModel::loadMore,
        onRetryClick = viewModel::load
    )
}
