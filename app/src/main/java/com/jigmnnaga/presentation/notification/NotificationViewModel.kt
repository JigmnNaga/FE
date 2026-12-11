package com.jigmnnaga.presentation.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jigmnnaga.domain.model.AppNotification
import com.jigmnnaga.domain.model.NotificationResult
import com.jigmnnaga.domain.repository.NotificationRealtime
import com.jigmnnaga.domain.repository.NotificationRepository
import com.jigmnnaga.presentation.common.error.ErrorType
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** 화면이 한 번만 처리해야 하는 일. */
sealed interface NotificationEvent {
    data object LoginRequired : NotificationEvent
    /** 알림이 가리키는 약속의 [target] 화면으로 이동한다. */
    data class OpenAppointment(
        val appointmentId: Long,
        val target: NotificationTarget = NotificationTarget.ROOM
    ) : NotificationEvent
}

class NotificationViewModel(
    private val repository: NotificationRepository,
    private val realtime: NotificationRealtime,
    private val now: () -> Long = System::currentTimeMillis
) : ViewModel() {

    private var notifications: List<AppNotification> = emptyList()
    private var nextCursor: Long? = null
    private var hasNext = false
    private var loadStatus = NotificationLoadStatus.LOADING
    private var loadError: ErrorType? = null
    private var selectedTab = NotificationTab.INVITE
    private var isLoadingMore = false
    private var loadJob: Job? = null

    private val _state = MutableStateFlow(NotificationUiState(loadStatus = NotificationLoadStatus.LOADING))
    val state: StateFlow<NotificationUiState> = _state.asStateFlow()

    private val _event = MutableStateFlow<NotificationEvent?>(null)
    val event: StateFlow<NotificationEvent?> = _event.asStateFlow()

    init {
        // 화면을 보는 동안 새 알림이 오면 목록 맨 위에 바로 끼워 넣는다.
        realtime.connect()
        viewModelScope.launch { realtime.incoming().collect(::onIncoming) }
    }

    /** 첫 페이지부터 다시 불러온다. 처음 들어올 때와 "다시 시도"에서 쓴다. */
    fun load() {
        loadStatus = NotificationLoadStatus.LOADING
        loadError = null
        render()
        loadJob = viewModelScope.launch {
            when (val result = repository.getNotifications(cursor = null, size = PAGE_SIZE)) {
                is NotificationResult.Success -> {
                    notifications = result.value.items
                    nextCursor = result.value.nextCursor
                    hasNext = result.value.hasNext
                    loadStatus = NotificationLoadStatus.LOADED
                    loadError = null
                }
                NotificationResult.LoginRequired -> {
                    loadStatus = NotificationLoadStatus.ERROR
                    _event.value = NotificationEvent.LoginRequired
                }
                is NotificationResult.Failure -> {
                    loadStatus = NotificationLoadStatus.ERROR
                    loadError = if (result.isNetworkError) ErrorType.Network else ErrorType.Service
                }
            }
            render()
        }
    }

    /**
     * 화면이 다시 보일 때 목록을 최신으로 맞춘다. 이미 불러온 목록은 로딩 표시 없이 첫 페이지만 새로 받아 앞에 합치고,
     * 아직 못 불러왔으면 [load]와 같다.
     */
    fun refresh() {
        if (loadStatus != NotificationLoadStatus.LOADED) {
            if (loadJob?.isActive != true) load()
            return
        }
        viewModelScope.launch {
            when (val result = repository.getNotifications(cursor = null, size = PAGE_SIZE)) {
                is NotificationResult.Success -> {
                    val fresh = result.value
                    val oldestFresh = fresh.items.minOfOrNull { it.id }
                    // 첫 페이지보다 더 불러온 오래된 알림은 그대로 두어 스크롤 위치와 다음 페이지 커서를 지킨다.
                    val tail = if (oldestFresh == null) emptyList() else notifications.filter { it.id < oldestFresh }
                    notifications = fresh.items + tail
                    if (tail.isEmpty()) {
                        nextCursor = fresh.nextCursor
                        hasNext = fresh.hasNext
                    }
                    render()
                }
                NotificationResult.LoginRequired -> _event.value = NotificationEvent.LoginRequired
                is NotificationResult.Failure -> Unit
            }
        }
    }

    /** 목록 끝에 닿으면 다음 페이지를 이어 붙인다. */
    fun loadMore() {
        val cursor = nextCursor
        if (!hasNext || cursor == null || isLoadingMore || loadStatus != NotificationLoadStatus.LOADED) return
        isLoadingMore = true
        render()
        viewModelScope.launch {
            when (val result = repository.getNotifications(cursor = cursor, size = PAGE_SIZE)) {
                is NotificationResult.Success -> {
                    val knownIds = notifications.map { it.id }.toSet()
                    notifications = notifications + result.value.items.filter { it.id !in knownIds }
                    nextCursor = result.value.nextCursor
                    hasNext = result.value.hasNext
                }
                NotificationResult.LoginRequired -> _event.value = NotificationEvent.LoginRequired
                is NotificationResult.Failure -> Unit
            }
            isLoadingMore = false
            render()
        }
    }

    fun onTabSelect(tab: NotificationTab) {
        selectedTab = tab
        render()
    }

    /** 알림을 누르면 읽음 처리를 하고, 약속이 연결된 알림이면 알림 종류에 맞는 화면으로 이동하게 한다. */
    fun onNotificationClick(notificationId: Long) {
        val clicked = notifications.firstOrNull { it.id == notificationId } ?: return
        if (!clicked.read) markRead(clicked)
        val appointmentId = clicked.appointmentId ?: return
        val target = clicked.type.toNotificationTarget()
        if (target == NotificationTarget.NONE) return
        _event.value = NotificationEvent.OpenAppointment(appointmentId, target)
    }

    fun consumeEvent() {
        _event.value = null
    }

    /** 실시간으로 받은 알림을 목록 맨 위에 넣는다. 이미 있는 알림이면 자리를 맨 위로 옮기고 내용을 바꾼다. */
    private fun onIncoming(notification: AppNotification) {
        if (loadStatus != NotificationLoadStatus.LOADED) return
        notifications = listOf(notification) + notifications.filter { it.id != notification.id }
        render()
    }

    private fun markRead(target: AppNotification) {
        updateRead(target.id, read = true)
        viewModelScope.launch {
            when (repository.readNotification(target.id)) {
                is NotificationResult.Success -> Unit
                NotificationResult.LoginRequired -> {
                    updateRead(target.id, read = false)
                    _event.value = NotificationEvent.LoginRequired
                }
                is NotificationResult.Failure -> updateRead(target.id, read = false)
            }
        }
    }

    private fun updateRead(id: Long, read: Boolean) {
        notifications = notifications.map { if (it.id == id) it.copy(read = read) else it }
        render()
    }

    private fun render() {
        val (invites, activities) = notifications.toTabItems(now())
        _state.value = NotificationUiState(
            selectedTab = selectedTab,
            invites = invites,
            activities = activities,
            loadStatus = loadStatus,
            loadError = loadError,
            hasNext = hasNext,
            isLoadingMore = isLoadingMore
        )
    }

    private companion object {
        const val PAGE_SIZE = 20
    }
}
