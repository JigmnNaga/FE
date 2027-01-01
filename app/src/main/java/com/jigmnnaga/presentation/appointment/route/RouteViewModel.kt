package com.jigmnnaga.presentation.appointment.route

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jigmnnaga.domain.model.ArrivalApproval
import com.jigmnnaga.domain.model.ArrivalApprovalCooldown
import com.jigmnnaga.domain.model.ArrivalApprovalEvent
import com.jigmnnaga.domain.model.ArrivalApprovalStatus
import com.jigmnnaga.domain.model.ArrivalApprovalType
import com.jigmnnaga.domain.model.LocationShareEnd
import com.jigmnnaga.domain.model.LocationShareEndReason
import com.jigmnnaga.domain.model.LocationShareError
import com.jigmnnaga.domain.model.MemberArrival
import com.jigmnnaga.domain.model.DepartureEstimate
import com.jigmnnaga.domain.model.MemberDeparture
import com.jigmnnaga.domain.model.MemberDepartureStatus
import com.jigmnnaga.domain.model.MemberEtaUpdate
import com.jigmnnaga.domain.model.MemberLocationResult
import com.jigmnnaga.domain.model.MemberLocationSnapshot
import com.jigmnnaga.domain.model.MemberLocationUpdate
import com.jigmnnaga.domain.model.PlaceSearchPage
import com.jigmnnaga.domain.model.PlaceSearchResult
import com.jigmnnaga.domain.model.PlaceSearchType
import com.jigmnnaga.domain.model.SearchedPlace
import com.jigmnnaga.domain.model.TravelRejectReason
import com.jigmnnaga.domain.model.TravelResult
import com.jigmnnaga.domain.repository.ArrivalApprovalRepository
import com.jigmnnaga.domain.repository.LocationRealtime
import com.jigmnnaga.domain.repository.MemberLocationRepository
import com.jigmnnaga.domain.repository.PlaceSearchRepository
import com.jigmnnaga.domain.repository.TravelRepository
import com.jigmnnaga.presentation.appointment.AppointmentRefreshSignal
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 이동 경로 화면(ROU-001)의 단계 전환, 출발 위치 선택, 이동 API 연동을 맡는다.
 * 고른 출발 위치를 약속에 등록하고 이동수단 후보를 불러오며, "지금 출발하기"를 서버에 알린다.
 * "도착했어요"는 바로 도착 완료가 아니라 다른 참여자의 승인을 기다리는 수동 도착 요청이다.
 * 실시간 위치 공유(STOMP)도 맡는다. 화면이 만들어지면 연결해 친구들의 이동·도착 소식과 내 도착 예정 시각을 받고,
 * 내가 출발하면 내 위치를 일정 간격으로 서버에 보낸다. 지도 위 표식 그리기는 후속 작업이다.
 *
 * 저장소, 현재 위치 제공자, 실시간 연결은 없어도 동작한다(없으면 해당 목록이 비어 있고, 이동수단은 화면 안에서만 바뀐다).
 *
 * @param currentLocationName "현재 위치" 후보에 붙일 이름
 * @param searchDebounceMillis 검색어 입력이 멈춘 뒤 검색을 시작하기까지 기다리는 시간
 * @param appointmentId 이동 API를 부를 약속 ID
 * @param nowMillis 지금 시각. 이동 중 남은 시간을 계산할 때 쓴다.
 * @param movingTickMillis 이동 중 남은 시간을 다시 계산하는 간격
 * @param locationRealtime 실시간 위치 공유 연결
 * @param locationUpdates 이동 중 내 위치 변화
 * @param addressResolver 현재 위치 좌표를 주소로 바꾸는 도구. 없거나 실패하면 주소 없이 "현재 위치"만 보여 준다.
 * @param locationSendIntervalMillis 내 위치를 서버에 보내는 최소 간격(서버는 1초 안의 반복 전송을 거절한다)
 * @param arrivalRetryTickMillis 도착 요청이 거절된 뒤 다시 요청할 수 있을 때까지 남은 초를 다시 계산하는 간격
 * @param arrivalApprovalRepository 수동 도착 승인 API. 없으면 승인 요청·승인·거절·수정이 화면 안에서만 바뀐다.
 * @param periodicRefreshMillis 화면이 앞에 있는 동안 위치·도착·승인 상태를 서버에서 다시 받아 오는 간격
 */
class RouteViewModel(
    initialState: RouteUiState = RouteUiState(),
    private val memberLocationRepository: MemberLocationRepository? = null,
    private val placeSearchRepository: PlaceSearchRepository? = null,
    private val currentLocationProvider: CurrentLocationProvider? = null,
    private val currentLocationName: String = DEFAULT_CURRENT_LOCATION_NAME,
    private val searchDebounceMillis: Long = DEFAULT_SEARCH_DEBOUNCE_MILLIS,
    private val appointmentId: Long = 0L,
    private val travelRepository: TravelRepository? = null,
    private val travelLabels: RouteTravelLabels = RouteTravelLabels(),
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val movingTickMillis: Long = DEFAULT_MOVING_TICK_MILLIS,
    private val locationRealtime: LocationRealtime? = null,
    private val locationUpdates: CurrentLocationUpdates? = null,
    private val locationSendIntervalMillis: Long = DEFAULT_LOCATION_SEND_MILLIS,
    private val addressResolver: CurrentAddressResolver? = null,
    private val arrivalRetryTickMillis: Long = DEFAULT_ARRIVAL_RETRY_TICK_MILLIS,
    private val arrivalApprovalRepository: ArrivalApprovalRepository? = null,
    /** 실시간 연결이 복구됐을 때 약속 상세를 조용히 다시 받아 오게 하는 신호. 놓친 도착·출발 상태를 맞춘다. */
    private val onRefreshAppointment: () -> Unit = AppointmentRefreshSignal::notifyChangedQuietly,
    private val periodicRefreshMillis: Long = DEFAULT_PERIODIC_REFRESH_MILLIS
) : ViewModel() {
    private val _uiState = MutableStateFlow(initialState)
    val uiState: StateFlow<RouteUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var currentLocationJob: Job? = null
    private var optionsJob: Job? = null
    private var movingTickerJob: Job? = null
    private var staleTickerJob: Job? = null
    private var departedAtMillis: Long = 0L
    private var appointmentMillis: Long? = null
    private var movingOption: RouteOptionUiState? = null
    private var serverArrivalMillis: Long? = null
    private var shareJob: Job? = null
    /** 출발지에서 멀다는 팝업을 띄운 때의 현재 위치. "현재 위치로 출발"을 누르면 이 위치를 서버에 보낸다. */
    private var pendingCurrentLocation: RouteCoordinates? = null
    private val realtimeJobs = mutableListOf<Job>()
    private var locationSnapshot: List<MemberLocationSnapshot> = emptyList()
    private var snapshotJob: Job? = null

    /** 위치 공유를 끄는 등으로 지도에서 마커를 뺀 멤버. 다시 불러온 위치로 되살리지 않는다. 새 위치를 직접 받으면 풀린다. */
    private val removedMarkerIds = mutableSetOf<Long>()

    /** 실시간 연결이 한 번이라도 된 적이 있는지. 처음 연결은 입장 시 이미 불러온 값이 있어서 다시 불러오지 않는다. */
    private var hasConnectedBefore = false

    /** 일정 간격 재조회. 화면이 앞에 있는 동안만 돈다. */
    private var periodicRefreshJob: Job? = null

    /** 화면이 앞에 온 적이 있는지. 처음 앞에 올 때는 입장 시 이미 불러온 값이 있어서 바로 다시 받지 않는다. */
    private var hasBeenActive = false
    private var lastSentMillis: Long? = null
    private val myMemberId: String? = initialState.members.firstOrNull { it.isMe }?.id

    private var restoreJob: Job? = null
    private var arrivalRetryJob: Job? = null
    private var approvalsJob: Job? = null

    /** 내가 승인·거절을 서버에 보내는 중인 요청 ID. 그 사이에 온 승인·거절 소식을 "다른 참여자가 먼저 처리"로 보지 않는다. */
    private val handlingApprovalIds = mutableSetOf<Long>()
    private var sharingDisabledNoticed = false
    private var sharingEndedNoticed = false

    init {
        refreshDepartureOpen()
        startRealtime()
        // 이미 종료된 약속은 서버도 위치를 주지 않으므로 받아 오지 않고, 종료됐다는 안내만 한 번 보여 준다.
        if (_uiState.value.locationSharingEnded) showSharingEndedNotice() else loadLocationSnapshot()
        restoreMyMovement()
        loadArrivalApprovals()
        restoreMyLatestApproval()
    }

    /**
     * 이미 출발했거나 도착한 뒤 약속방에 다시 들어왔을 때 내 이동 상태를 되돌린다.
     * 서버가 내 출발 위치로 계산한 이동수단별 경로를 받아, 내가 고른 이동수단의 경로로 이동 중(또는 도착 완료) 화면을 만든다.
     * 출발 위치를 다시 등록하지 않으므로 서버가 출발 위치 변경을 거절(409)하지 않는다.
     * 서버가 알려 준 내 출발 시각을 기준으로 남은 시간을 이어서 계산한다. 출발 시각을 모르면 지금을 기준으로 한 근사값이며,
     * 실시간 도착 예정을 받으면 정확해진다.
     * 실패하면 내 카드에 안내를 보여 주고, 카드를 누르면 다시 시도한다.
     */
    private fun restoreMyMovement() {
        val repository = travelRepository ?: return
        val start = _uiState.value
        if (!start.needsRestore) return
        restoreJob?.cancel()
        _uiState.update { it.copy(restoreStatus = RouteRequestStatus.LOADING).withMyCardNote(travelLabels.restoreLoading) }
        restoreJob = viewModelScope.launch {
            val found = (repository.getEstimatedTime(appointmentId) as? TravelResult.Success)?.value
            val options = found?.toRouteOptions(null, travelLabels).orEmpty()
            val planned = start.myPlannedTransport
            val option = if (planned != null) options.firstOrNull { it.transport == planned } else options.firstOrNull()
            if (found == null || option == null) {
                _uiState.update { it.copy(restoreStatus = RouteRequestStatus.FAILED).withMyCardNote(travelLabels.restoreFailed) }
                return@launch
            }
            val now = nowMillis()
            // 서버가 준 출발 시각이 미래이거나 없으면 지금으로 본다.
            val departedAt = RouteTime.parseServer(start.myDepartedAt)?.takeIf { it <= now } ?: now
            appointmentMillis = RouteTime.parseServer(found.appointmentDateTime)
            departedAtMillis = departedAt
            movingOption = option
            serverArrivalMillis = null
            _uiState.update {
                it.copy(options = options, selectedTransport = option.transport)
                    .restored(option.toMoving(departedAt, now, travelLabels))
            }
            if (start.myDepartureStatus == MemberDepartureStatus.ARRIVED) {
                applyMyArrival(RouteTime.parseServer(start.myArrivedAt) ?: now)
            } else {
                startMovingTicker()
                startLocationSharing()
            }
            // 입장 시 받아 둔 내 도착 예정이 있으면 이제 반영한다.
            applyLocationSnapshot()
        }
    }

    /** 복원 중이거나 복원에 실패한 동안 내 카드에 보여 줄 한 줄. 상태 칩은 이미 출발한 상태에 맞춰 둔다. */
    private fun RouteUiState.withMyCardNote(note: String): RouteUiState = copy(
        members = members.map { member ->
            if (member.isMe) {
                member.copy(
                    status = if (myDepartureStatus == MemberDepartureStatus.ARRIVED) {
                        RouteMemberStatus.ARRIVED
                    } else {
                        RouteMemberStatus.MOVING
                    },
                    statusLabel = null,
                    description = note,
                    transport = myPlannedTransport
                )
            } else {
                member
            }
        }
    )

    /** 오늘이 약속 당일인지 다시 확인해 "지금 출발하기"를 열거나 닫는다. 약속 날짜를 모르면 열어 둔다. */
    private fun refreshDepartureOpen() {
        val today = RouteTime.dayOf(nowMillis())
        _uiState.update { state ->
            val open = state.meetingDate.isNullOrBlank() || state.meetingDate == today
            if (state.departureOpen == open) state else state.copy(departureOpen = open)
        }
    }

    /**
     * 약속 상세가 다시 불러와졌다(확정 정보 변경, 멤버 출발 상태 등). 화면 단계와 내 이동 상태, 받아 둔 위치는 그대로 두고
     * 약속 정보(제목·장소·시각·멤버)만 새 값으로 바꾼다. 장소나 시각이 바뀌었으면 이동수단 후보도 새로 불러온다.
     * 이미 이동 중이면 후보를 다시 불러오지 않는다.
     */
    fun onAppointmentInfoChanged(latest: RouteUiState) {
        val previous = _uiState.value
        val meetingChanged = previous.destinationName != latest.destinationName ||
            previous.meetingTimeLabel != latest.meetingTimeLabel ||
            previous.meetingDate != latest.meetingDate
        _uiState.update { state ->
            state.copy(
                appointmentTitle = latest.appointmentTitle,
                memberSummary = latest.memberSummary,
                destinationName = latest.destinationName,
                destinationLatitude = latest.destinationLatitude,
                destinationLongitude = latest.destinationLongitude,
                meetingTimeLabel = latest.meetingTimeLabel,
                meetingDate = latest.meetingDate,
                members = mergeMembers(state.members, latest.members)
            )
        }
        refreshDepartureOpen()
        // 멤버 목록이 늦게 채워진 경우를 위해 이미 받아 둔 입장 시 위치를 다시 맞춘다.
        applyLocationSnapshot()
        if (meetingChanged) {
            val state = _uiState.value
            val start = state.startLocation
            if (start != null && state.stage != RouteStage.MOVING) loadTravelOptions(start)
        }
    }

    /** 초기화면에서 내 카드를 눌렀을 때. */
    fun onMyCardClick() {
        // 이미 출발한 상태면 경로를 새로 고르지 않는다. 복원에 실패했을 때만 눌러서 다시 시도한다.
        val current = _uiState.value
        if (current.needsRestore && travelRepository != null) {
            if (current.restoreStatus == RouteRequestStatus.FAILED) restoreMyMovement()
            return
        }
        refreshDepartureOpen()
        _uiState.update { it.openRouteSelection() }
    }

    fun onSelectTransport(transport: RouteTransport) = _uiState.update { it.selectTransport(transport) }

    fun onToggleOption(transport: RouteTransport) = _uiState.update { it.toggleOptionExpanded(transport) }

    /** 같은 이동수단의 경로 후보 중 [index]번을 고른다. */
    fun onSelectCandidate(transport: RouteTransport, index: Int) =
        _uiState.update { it.selectCandidate(transport, index) }

    /**
     * "지금 출발하기". 이동수단을 서버에 저장한 뒤 출발을 알리고, 둘 다 되면 약속 이동 단계로 넘어간다.
     * 이미 출발한 상태라는 응답은 출발한 것으로 본다. 저장소가 없으면 화면 안에서만 넘어간다.
     */
    fun onStartMoving() {
        refreshDepartureOpen()
        if (!_uiState.value.departureOpen) return
        val repository = travelRepository
        if (repository == null) {
            _uiState.update { it.startMoving() }
            return
        }
        val option = _uiState.value.takeIf { it.canStart() }?.selectedOption ?: return
        setActionStatus(RouteRequestStatus.LOADING)
        viewModelScope.launch {
            val current = currentLocationProvider?.current()
            if (current != null && isFarFromStart(current)) {
                pendingCurrentLocation = current
                _uiState.update { it.copy(actionStatus = RouteRequestStatus.IDLE, farFromStartConfirm = true) }
                return@launch
            }
            depart(repository, option, current)
        }
    }

    /** 팝업에서 "현재 위치로 출발"을 눌렀다. 현재 위치를 서버에 보내고 서버가 계산한 시간을 쓴다. */
    fun onDepartFromCurrent() = confirmFarStart(useCurrentLocation = true)

    /** 팝업에서 "설정한 출발지로 출발"을 눌렀다. 현재 위치는 보내지 않고 기존 방식으로 출발한다. */
    fun onDepartFromStart() = confirmFarStart(useCurrentLocation = false)

    private fun confirmFarStart(useCurrentLocation: Boolean) {
        val repository = travelRepository ?: return
        val state = _uiState.value
        if (!state.farFromStartConfirm) return
        val option = state.selectedOption ?: return
        val location = if (useCurrentLocation) pendingCurrentLocation else null
        pendingCurrentLocation = null
        _uiState.update { it.copy(farFromStartConfirm = false, actionStatus = RouteRequestStatus.LOADING) }
        viewModelScope.launch { depart(repository, option, location) }
    }

    /** 팝업 바깥을 누르거나 뒤로 가기를 눌렀다. 출발하지 않고 팝업만 닫는다. */
    fun onDismissFarStart() {
        pendingCurrentLocation = null
        _uiState.update { it.copy(farFromStartConfirm = false) }
    }

    /** 현재 위치([current])가 출발지에서 [FAR_FROM_START_METERS]를 넘게 떨어져 있는지. 출발지 좌표를 모르면 막지 않도록 false. */
    private fun isFarFromStart(current: RouteCoordinates): Boolean {
        val start = _uiState.value.startLocation ?: return false
        val startLatitude = start.latitude ?: return false
        val startLongitude = start.longitude ?: return false
        return distanceMeters(current, startLatitude, startLongitude) > FAR_FROM_START_METERS
    }

    /**
     * 이동수단을 저장하고 출발을 알린다. [location]을 보냈고 서버가 예상 소요 시간을 계산해 줬으면 그 값으로
     * 전체 시간과 도착 예정 시각을 보여 주고, 없으면(null) 선택한 이동수단의 소요 시간을 쓴다.
     */
    private suspend fun depart(repository: TravelRepository, option: RouteOptionUiState, location: RouteCoordinates?) {
        val selected = repository.selectTravelMode(
            appointmentId,
            option.transport.toTravelMode(),
            option.durationMinutes
        )
        val departed: TravelResult<*> =
            if (selected is TravelResult.Success) repository.depart(appointmentId, location?.latitude, location?.longitude)
            else selected
        if (departed.isSuccessOr(TravelRejectReason.ALREADY_DEPARTED)) {
            val estimate = (departed as? TravelResult.Success<*>)?.value as? DepartureEstimate
            val serverMinutes = estimate?.durationMinutes?.takeIf { it > 0 }
            val shown = if (serverMinutes != null) option.copy(durationMinutes = serverMinutes) else option
            val now = nowMillis()
            departedAtMillis = now
            movingOption = shown
            serverArrivalMillis = estimate?.estimatedArrivalTime?.let(RouteTime::parseServer)
            _uiState.update {
                it.departed(shown.toMoving(now, now, travelLabels, serverArrivalMillis = serverArrivalMillis))
            }
            startMovingTicker()
            startLocationSharing()
        } else {
            setActionStatus(RouteRequestStatus.FAILED)
        }
    }

    fun onToggleMyRoute() = _uiState.update { it.toggleMyRouteExpanded() }

    /**
     * "도착했어요". 서버에 도착 확인을 요청하고(`POST .../arrival-approvals`, type ARRIVAL),
     * 바로 도착 완료로 바꾸지 않고 다른 참여자의 승인을 기다린다. 승인·거절은 실시간 소식으로 받는다.
     * 저장소가 없으면 화면 안에서만 바뀐다.
     */
    fun onArrive() {
        val repository = arrivalApprovalRepository
        if (repository == null) {
            _uiState.update { it.requestArrival() }
            return
        }
        if (!_uiState.value.canArrive()) return
        setActionStatus(RouteRequestStatus.LOADING)
        viewModelScope.launch {
            when (val result = repository.requestArrival(appointmentId)) {
                is TravelResult.Success -> _uiState.update {
                    it.copy(actionStatus = RouteRequestStatus.IDLE).requestArrival(result.value)
                }
                // 다른 기기에서 이미 요청했으면 대기 목록을 받아 승인 대기로 맞춘다.
                TravelResult.Rejected(TravelRejectReason.APPROVAL_ALREADY_PENDING) -> {
                    setActionStatus(RouteRequestStatus.IDLE)
                    loadArrivalApprovals()
                }
                // 거절된 지 1분이 안 됐으면 서버가 알려 주는 남은 시간으로 카운트다운을 보여 준다.
                TravelResult.Rejected(TravelRejectReason.APPROVAL_COOLDOWN) -> {
                    setActionStatus(RouteRequestStatus.IDLE)
                    refreshArrivalCooldown(force = true)
                }
                else -> setActionStatus(RouteRequestStatus.FAILED)
            }
        }
    }

    /** 승인 대기 중인 내 도착 요청을 취소한다. 취소하면 바로 다시 요청할 수 있다. 이미 처리된 요청이어도 대기 상태는 닫는다. */
    fun onCancelArrivalRequest() {
        val request = _uiState.value.arrivalRequest
        val repository = arrivalApprovalRepository
        val approvalId = request.approvalId
        if (repository == null || approvalId == null) {
            _uiState.update { it.cancelArrivalRequest() }
            return
        }
        if (!request.isPending || _uiState.value.actionStatus == RouteRequestStatus.LOADING) return
        setActionStatus(RouteRequestStatus.LOADING)
        viewModelScope.launch {
            val result = repository.cancel(appointmentId, approvalId)
            if (result.isSuccessOr(TravelRejectReason.APPROVAL_NOT_PENDING)) {
                _uiState.update { it.copy(actionStatus = RouteRequestStatus.IDLE).cancelArrivalRequest() }
            } else {
                setActionStatus(RouteRequestStatus.FAILED)
            }
        }
    }

    /**
     * 다른 참여자가 내 도착 요청을 승인했다. [arrivedAtMillis]는 승인한 참여자가 고른 실제 도착 시각이다.
     * GPS로 이미 도착 처리됐다면 도착 시각만 승인된 시각으로 바꾼다.
     */
    fun onArrivalRequestApproved(arrivedAtMillis: Long) {
        if (!_uiState.value.arrivalRequest.isPending) return
        if (_uiState.value.moving?.hasArrived == true) {
            _uiState.update { it.withMyArrivedAt(arrivedAtMillis) }
        } else {
            applyMyArrival(arrivedAtMillis)
        }
        _uiState.update { it.arrivalRequestApproved() }
    }

    /**
     * 다른 참여자가 내 도착 요청을 거절했다. 1분 동안 다시 요청할 수 없고, 남은 초를 매초 줄여 보여 준다.
     * 서버에 재요청 가능 시각을 물어 기기 시계와의 차이를 맞춘다.
     */
    fun onArrivalRequestRejected() {
        if (!_uiState.value.arrivalRequest.isPending) return
        val retryAt = nowMillis() + ARRIVAL_RETRY_MILLIS
        _uiState.update { it.arrivalRequestRejected(secondsUntil(retryAt)) }
        runArrivalRetryTicker(retryAt)
        refreshArrivalCooldown()
    }

    /** [retryAt]이 될 때까지 남은 초를 매초 다시 계산한다. 0이 되면 다시 요청할 수 있다. */
    private fun runArrivalRetryTicker(retryAt: Long) {
        arrivalRetryJob?.cancel()
        arrivalRetryJob = viewModelScope.launch {
            while (_uiState.value.arrivalRequest.isCoolingDown) {
                delay(arrivalRetryTickMillis)
                _uiState.update { it.withArrivalRetryRemaining(secondsUntil(retryAt)) }
            }
        }
    }

    /** 서버가 알려 준 재요청 가능 시각으로 거절 상태를 맞추고, 그 뒤로는 기기 시계로 남은 초를 줄인다. */
    private fun applyArrivalCooldown(cooldown: ArrivalApprovalCooldown) {
        val seconds = cooldownSeconds(cooldown)
        _uiState.update { it.withArrivalCooldown(seconds) }
        if (_uiState.value.arrivalRequest.isCoolingDown) runArrivalRetryTicker(nowMillis() + seconds * 1_000L)
    }

    /** 재요청까지 남은 초. 서버 현재 시각 기준으로 계산하고, 재요청 가능 시각이 없으면 0이다. */
    private fun cooldownSeconds(cooldown: ArrivalApprovalCooldown): Int {
        val retryAt = RouteTime.parseServer(cooldown.retryAvailableAt) ?: return 0
        val serverNow = RouteTime.parseServer(cooldown.serverNow) ?: nowMillis()
        return ((retryAt - serverNow + 999L) / 1_000L).coerceAtLeast(0L).toInt()
    }

    /** 서버에 재요청 가능 시각을 물어 남은 초를 맞춘다. [force]면 거절 상태가 아니어도 남은 시간이 있으면 거절 상태로 바꾼다. */
    private fun refreshArrivalCooldown(force: Boolean = false) {
        val repository = arrivalApprovalRepository ?: return
        viewModelScope.launch {
            val result = repository.getCooldown(appointmentId, ArrivalApprovalType.ARRIVAL)
            if (result is TravelResult.Success && (force || _uiState.value.arrivalRequest.isCoolingDown)) {
                applyArrivalCooldown(result.value)
            }
        }
    }

    /**
     * 다른 참여자의 도착 요청을 받았다. 팝업으로 보여 주고 실제 도착 시각을 고르게 한다.
     * 실시간 소식(WebSocket·FCM)과 요청 목록 조회 연결은 도착 승인 API 연동 작업에서 붙인다.
     */
    fun onArrivalRequestReceived(request: RouteIncomingArrivalRequest) =
        _uiState.update { it.receiveArrivalRequest(request) }

    /** 팝업에서 실제 도착 시각을 고른다. */
    fun onSelectIncomingArrivalTime(arrivedAtMillis: Long) =
        _uiState.update { it.selectIncomingArrivalTime(arrivedAtMillis, nowMillis()) }

    /**
     * 팝업의 "승인". 도착 확인이면 고른 실제 도착 시각을, 도착 시각 수정이면 빈 본문을 보내 승인하고 팝업을 닫는다.
     * 다른 참여자가 먼저 처리한 요청이면 팝업을 닫고 안내한다. 실패하면 팝업에 안내를 보여 주고 다시 누를 수 있다.
     */
    fun onApproveIncomingArrival() {
        val request = _uiState.value.incomingArrivalRequest ?: return
        val arrivedAt = if (request.correction == null) RouteTime.formatServer(request.selectedArrivedAtMillis) else null
        handleIncomingArrival(request) { repository -> repository.approve(appointmentId, request.approvalId, arrivedAt) }
    }

    /** 팝업의 "거절". 요청을 거절하고 팝업을 닫는다. */
    fun onRejectIncomingArrival() {
        val request = _uiState.value.incomingArrivalRequest ?: return
        handleIncomingArrival(request) { repository -> repository.reject(appointmentId, request.approvalId) }
    }

    private fun handleIncomingArrival(
        request: RouteIncomingArrivalRequest,
        call: suspend (ArrivalApprovalRepository) -> TravelResult<Unit>
    ) {
        val repository = arrivalApprovalRepository
        if (repository == null) {
            _uiState.update { it.finishIncomingArrivalRequest() }
            return
        }
        if (_uiState.value.incomingArrivalStatus == RouteRequestStatus.LOADING) return
        val approvalId = request.approvalId
        handlingApprovalIds += approvalId
        _uiState.update { it.copy(incomingArrivalStatus = RouteRequestStatus.LOADING) }
        viewModelScope.launch {
            val result = call(repository)
            handlingApprovalIds -= approvalId
            _uiState.update { state ->
                when {
                    result is TravelResult.Success -> state.copy(incomingArrivalStatus = RouteRequestStatus.IDLE)
                        .removeIncomingArrivalRequest(approvalId, handledByOther = false)
                    result == TravelResult.Rejected(TravelRejectReason.APPROVAL_NOT_PENDING) ->
                        state.copy(incomingArrivalStatus = RouteRequestStatus.IDLE)
                            .removeIncomingArrivalRequest(approvalId, handledByOther = true)
                    else -> state.copy(incomingArrivalStatus = RouteRequestStatus.FAILED)
                }
            }
        }
    }

    /** 요청한 참여자가 요청을 취소했다. 안내 없이 팝업을 닫는다. */
    fun onIncomingArrivalRequestCancelled(approvalId: Long) =
        _uiState.update { it.removeIncomingArrivalRequest(approvalId, handledByOther = false) }

    /** 다른 참여자가 먼저 승인하거나 거절했다. 팝업을 닫고 안내를 한 번 보여 준다. */
    fun onIncomingArrivalRequestHandledByOther(approvalId: Long) =
        _uiState.update { it.removeIncomingArrivalRequest(approvalId, handledByOther = true) }

    // ---- 도착 시각 수정(CORRECTION) ----

    /** "도착 시각 수정". 약속 당일 0시부터 지금(약속 당일을 넘지 않음)까지 고를 수 있게 바텀시트를 연다. */
    fun onOpenCorrectionSheet() {
        val now = nowMillis()
        val dayStart = RouteTime.startOfDay(_uiState.value.meetingDate)
            ?: RouteTime.startOfDay(RouteTime.dayOf(now))
            ?: now
        val dayEnd = dayStart + DAY_MILLIS - 60_000L
        _uiState.update { it.openCorrectionSheet(dayStart, minOf(now, dayEnd)) }
    }

    fun onCloseCorrectionSheet() = _uiState.update { it.closeCorrectionSheet() }

    fun onSelectCorrectionTarget(memberId: String) = _uiState.update { it.selectCorrectionTarget(memberId) }

    fun onSelectCorrectionTime(arrivedAtMillis: Long) = _uiState.update { it.selectCorrectionTime(arrivedAtMillis) }

    /**
     * "수정 요청". 서버에 도착 시각 수정을 요청하고(`POST .../arrival-approvals`, type CORRECTION) 승인 대기로 바꾼다.
     * 실패하면 바텀시트에 안내를 보여 주고 다시 누를 수 있다.
     */
    fun onSubmitCorrection() {
        val repository = arrivalApprovalRepository
        if (repository == null) {
            _uiState.update { it.submitCorrection() }
            return
        }
        val sheet = _uiState.value.correctionSheet
        if (!sheet.isOpen || !sheet.canSubmit || sheet.submitStatus == RouteRequestStatus.LOADING) return
        val targetId = sheet.targetId?.toLongOrNull() ?: return
        val arrivedAt = sheet.arrivedAtMillis ?: return
        setCorrectionSubmitStatus(RouteRequestStatus.LOADING)
        viewModelScope.launch {
            when (val result = repository.requestCorrection(appointmentId, targetId, RouteTime.formatServer(arrivedAt))) {
                is TravelResult.Success -> _uiState.update { it.submitCorrection(result.value) }
                TravelResult.Rejected(TravelRejectReason.APPROVAL_COOLDOWN) ->
                    setCorrectionSubmitStatus(RouteRequestStatus.FAILED, RouteCorrectionSubmitError.COOLDOWN)
                TravelResult.Rejected(TravelRejectReason.APPROVAL_ALREADY_PENDING) -> {
                    setCorrectionSubmitStatus(RouteRequestStatus.FAILED, RouteCorrectionSubmitError.ALREADY_PENDING)
                    loadArrivalApprovals()
                }
                else -> setCorrectionSubmitStatus(RouteRequestStatus.FAILED)
            }
        }
    }

    private fun setCorrectionSubmitStatus(
        status: RouteRequestStatus,
        error: RouteCorrectionSubmitError = RouteCorrectionSubmitError.GENERIC
    ) = _uiState.update { state ->
        if (state.correctionSheet.isOpen) {
            state.copy(correctionSheet = state.correctionSheet.copy(submitStatus = status, submitError = error))
        } else {
            state
        }
    }

    /** 승인을 기다리는 내 수정 요청을 취소한다. 이미 처리된 요청이어도 대기 상태는 닫는다. */
    fun onCancelCorrectionRequest() {
        val request = _uiState.value.correctionRequest ?: return
        val repository = arrivalApprovalRepository
        val approvalId = request.approvalId
        if (repository == null || approvalId == null) {
            _uiState.update { it.clearCorrectionRequest() }
            return
        }
        if (_uiState.value.actionStatus == RouteRequestStatus.LOADING) return
        setActionStatus(RouteRequestStatus.LOADING)
        viewModelScope.launch {
            val result = repository.cancel(appointmentId, approvalId)
            if (result.isSuccessOr(TravelRejectReason.APPROVAL_NOT_PENDING)) {
                _uiState.update { it.copy(actionStatus = RouteRequestStatus.IDLE).clearCorrectionRequest() }
            } else {
                setActionStatus(RouteRequestStatus.FAILED)
            }
        }
    }

    // ---- 승인 요청 목록과 실시간 소식 ----

    /**
     * 승인을 기다리는 요청 목록을 서버에서 받아 화면에 맞춘다. 약속방에 들어올 때와 승인 요청 소식을 받을 때 부른다.
     * 내 도착 확인·수정 요청은 승인 대기로 되돌리고, 다른 참여자의 요청은 승인 팝업으로 보여 준다.
     * 실패하면 다음 소식이나 재진입 때 다시 받으므로 따로 알리지 않는다.
     */
    private fun loadArrivalApprovals() {
        val repository = arrivalApprovalRepository ?: return
        approvalsJob?.cancel()
        approvalsJob = viewModelScope.launch {
            val result = repository.getPendingApprovals(appointmentId)
            if (result is TravelResult.Success) applyPendingApprovals(result.value)
        }
    }

    /**
     * 받은 대기 목록으로 화면을 맞춘다. 내 요청이 목록에서 빠졌는데 아직 승인 대기로 보이면(소식을 놓친 경우)
     * 그 요청의 결과를 따로 조회해 승인·거절·취소를 반영한다.
     */
    private fun applyPendingApprovals(approvals: List<ArrivalApproval>) {
        val mineArrival = approvals.firstOrNull { isMe(it.requesterId) && it.type == ArrivalApprovalType.ARRIVAL }
        val mineCorrection = approvals.firstOrNull { isMe(it.requesterId) && it.type == ArrivalApprovalType.CORRECTION }
        val before = _uiState.value
        val missing = listOfNotNull(
            before.arrivalRequest.takeIf { it.isPending }?.approvalId,
            before.correctionRequest?.approvalId
        ).filter { id -> approvals.none { it.id == id } }
        _uiState.update { state ->
            val arrival = when {
                mineArrival != null && state.arrivalRequest.approvalId != mineArrival.id ->
                    RouteArrivalRequestUiState(status = RouteArrivalRequestStatus.PENDING, approvalId = mineArrival.id)
                else -> state.arrivalRequest
            }
            val correction = when {
                mineCorrection != null -> mineCorrection.toCorrectionRequest() ?: state.correctionRequest
                else -> state.correctionRequest
            }
            val incoming = approvals.filterNot { isMe(it.requesterId) }.mapNotNull { approval ->
                approval.toIncoming(state.incomingArrivalRequests.firstOrNull { it.approvalId == approval.id })
            }
            state.copy(arrivalRequest = arrival, correctionRequest = correction, incomingArrivalRequests = incoming)
        }
        missing.forEach { resolveMyRequest(it) }
    }

    /**
     * 앱을 다시 열었을 때 내 가장 최근 요청으로 상태를 되돌린다. 승인 대기는 대기 목록이 되돌리므로,
     * 여기서는 거절된 도착 확인 요청의 재요청 대기 시간만 맞춘다. 승인된 도착은 약속 상세의 내 출발 상태가 되돌린다.
     */
    private fun restoreMyLatestApproval() {
        val repository = arrivalApprovalRepository ?: return
        viewModelScope.launch {
            val latest = (repository.getMyLatest(appointmentId) as? TravelResult.Success)?.value ?: return@launch
            if (latest.type == ArrivalApprovalType.ARRIVAL && latest.status == ArrivalApprovalStatus.REJECTED) {
                applyArrivalCooldown(latest.cooldown)
            }
        }
    }

    /**
     * 내 요청 [approvalId]의 결과를 서버에서 조회해 반영한다. 도착 확인이 승인됐으면 승인한 참여자가 고른 시각으로 도착 처리한다.
     * 조회에 실패하면 소식으로 받은 [fallback] 상태를 쓴다.
     */
    private fun resolveMyRequest(approvalId: Long, fallback: ArrivalApprovalStatus? = null) {
        val repository = arrivalApprovalRepository ?: return
        viewModelScope.launch {
            when (val result = repository.getApproval(appointmentId, approvalId)) {
                is TravelResult.Success -> applyMyRequestStatus(
                    approvalId,
                    result.value.status,
                    RouteTime.parseServer(result.value.proposedArrivedAt)
                )
                TravelResult.Rejected(TravelRejectReason.APPROVAL_NOT_PENDING) ->
                    applyMyRequestStatus(approvalId, ArrivalApprovalStatus.CANCELLED, null)
                else -> fallback?.let { applyMyRequestStatus(approvalId, it, null) }
            }
        }
    }

    private fun applyMyRequestStatus(approvalId: Long, status: ArrivalApprovalStatus, arrivedAtMillis: Long?) {
        val state = _uiState.value
        if (state.arrivalRequest.isPending && state.arrivalRequest.approvalId == approvalId) {
            when (status) {
                ArrivalApprovalStatus.APPROVED -> if (arrivedAtMillis != null) {
                    onArrivalRequestApproved(arrivedAtMillis)
                } else {
                    _uiState.update { it.arrivalRequestApproved() }
                }
                ArrivalApprovalStatus.REJECTED -> onArrivalRequestRejected()
                ArrivalApprovalStatus.CANCELLED -> _uiState.update { it.cancelArrivalRequest() }
                else -> Unit
            }
        } else if (state.correctionRequest?.approvalId == approvalId) {
            when (status) {
                ArrivalApprovalStatus.APPROVED -> onCorrectionRequestApproved()
                ArrivalApprovalStatus.REJECTED -> onCorrectionRequestRejected()
                ArrivalApprovalStatus.CANCELLED -> _uiState.update { it.clearCorrectionRequest() }
                else -> Unit
            }
        }
    }

    private fun ArrivalApproval.toCorrectionRequest(): RouteCorrectionRequestUiState? {
        val target = targetMemberId ?: return null
        val proposed = RouteTime.parseServer(proposedArrivedAt) ?: return null
        val member = _uiState.value.members.firstOrNull { it.id == target.toString() }
        return RouteCorrectionRequestUiState(
            targetId = target.toString(),
            targetName = targetMemberNickname ?: member?.name.orEmpty(),
            targetIsMe = isMe(target),
            previousArrivedAtMillis = RouteTime.parseServer(previousArrivedAt) ?: member?.arrivedAtMillis,
            proposedArrivedAtMillis = proposed,
            approvalId = id
        )
    }

    /** 다른 참여자의 요청을 팝업 한 건으로. 이미 보여 주던 요청이면 고른 시각을 그대로 둔다. */
    private fun ArrivalApproval.toIncoming(existing: RouteIncomingArrivalRequest?): RouteIncomingArrivalRequest? {
        val now = nowMillis()
        val requested = RouteTime.parseServer(requestedAt) ?: now
        return when (type) {
            ArrivalApprovalType.ARRIVAL -> RouteIncomingArrivalRequest(
                approvalId = id,
                requesterId = requesterId.toString(),
                requesterName = requesterNickname,
                requestedAtMillis = requested,
                requesterArrived = requesterDepartureStatus == MemberDepartureStatus.ARRIVED,
                selectedArrivedAtMillis = existing?.selectedArrivedAtMillis ?: minOf(requested, now)
            )
            ArrivalApprovalType.CORRECTION -> {
                val target = targetMemberId ?: return null
                val proposed = RouteTime.parseServer(proposedArrivedAt) ?: return null
                RouteIncomingArrivalRequest(
                    approvalId = id,
                    requesterId = requesterId.toString(),
                    requesterName = requesterNickname,
                    requestedAtMillis = requested,
                    selectedArrivedAtMillis = proposed,
                    correction = RouteIncomingCorrection(
                        targetId = target.toString(),
                        targetName = targetMemberNickname.orEmpty(),
                        targetIsMe = isMe(target),
                        previousArrivedAtMillis = RouteTime.parseServer(previousArrivedAt),
                        proposedArrivedAtMillis = proposed
                    )
                )
            }
            ArrivalApprovalType.UNKNOWN -> null
        }
    }

    /**
     * 승인 요청 소식. 내 요청이 승인·거절·취소됐으면 그 요청의 결과를 조회해 반영하고(승인된 도착 시각 포함),
     * 다른 참여자가 먼저 승인·거절한 요청이면 팝업을 닫고 안내한다. 그 뒤 목록을 다시 받아 화면을 맞춘다.
     */
    private fun onArrivalApprovalEvent(event: ArrivalApprovalEvent) {
        val state = _uiState.value
        val id = event.approvalId
        showApprovalNotice(event)
        when {
            (state.arrivalRequest.isPending && state.arrivalRequest.approvalId == id) ||
                state.correctionRequest?.approvalId == id ->
                if (event.status != ArrivalApprovalStatus.PENDING) resolveMyRequest(id, fallback = event.status)
            id in handlingApprovalIds -> Unit
            event.status == ArrivalApprovalStatus.APPROVED || event.status == ArrivalApprovalStatus.REJECTED ->
                _uiState.update { it.removeIncomingArrivalRequest(id, handledByOther = true) }
            event.status == ArrivalApprovalStatus.CANCELLED ->
                _uiState.update { it.removeIncomingArrivalRequest(id, handledByOther = false) }
        }
        loadArrivalApprovals()
    }

    /** 내 수정 요청이 승인됐다. 대상 참여자의 도착 시각을 요청한 시각으로 바꾼다. */
    fun onCorrectionRequestApproved() {
        val request = _uiState.value.correctionRequest ?: return
        val at = request.proposedArrivedAtMillis
        _uiState.update { state ->
            val corrected = if (request.targetIsMe) {
                state.withMyArrivedAt(at)
            } else {
                state.updateFriend(request.targetId) { it.asArrived(travelLabels, at) }
            }
            corrected.clearCorrectionRequest()
        }
    }

    /** 내 수정 요청이 거절됐다. 도착 시각은 그대로 두고 요청만 지운다. */
    fun onCorrectionRequestRejected() = _uiState.update { it.clearCorrectionRequest() }

    fun onArrivalRequestHandledNoticeShown() =
        _uiState.update { it.copy(arrivalRequestHandledNotice = false) }

    /** 승인 완료 소식이고 승인자 이름이 있으면, 내가 승인한 게 아닐 때 누가 승인했는지 한 번 알린다. */
    private fun showApprovalNotice(event: ArrivalApprovalEvent) {
        val name = event.approverNickname?.takeIf { it.isNotBlank() } ?: return
        if (event.status != ArrivalApprovalStatus.APPROVED) return
        if (event.approverId != null && isMe(event.approverId)) return
        _uiState.update {
            it.copy(approvalNotice = RouteApprovalNotice(name, event.type == ArrivalApprovalType.CORRECTION))
        }
    }

    fun onApprovalNoticeShown() = _uiState.update { it.copy(approvalNotice = null) }

    private fun secondsUntil(at: Long): Int = ((at - nowMillis() + 999L) / 1_000L).coerceAtLeast(0L).toInt()

    /** 내 도착을 화면에 반영한다. 서버 응답으로도, 서버가 위치로 도착을 알아챈 소식으로도 들어오며 한 번만 반영한다. */
    private fun applyMyArrival(at: Long) {
        if (_uiState.value.moving?.hasArrived != false) return
        movingTickerJob?.cancel()
        stopLocationSharing("도착")
        _uiState.update { state ->
            state.copy(actionStatus = RouteRequestStatus.IDLE).forceArrive().withMyArrivedAt(at)
        }
    }

    /** 도착 완료 상태의 도착 시각을 [at]으로 맞춘다. 내 카드, 도착지 카드, 출발·도착 요약이 모두 이 시각을 쓴다. */
    private fun RouteUiState.withMyArrivedAt(at: Long): RouteUiState {
        val arrived = moving?.takeIf { it.hasArrived }?.toArrived(at, appointmentMillis, travelLabels)
            ?: return copy(members = members.map { if (it.isMe) it.copy(arrivedAtMillis = at) else it })
        return copy(
            moving = arrived,
            destinationEstimateTitle = travelLabels.arrivedEstimateTitle.format(RouteTime.formatClock(at)),
            destinationEstimateNote = arrivedEstimateNote(at, appointmentMillis, travelLabels),
            members = members.map { member ->
                if (member.isMe) member.copy(description = arrived.mySubtitle, arrivedAtMillis = at) else member
            }
        )
    }

    private fun setActionStatus(status: RouteRequestStatus) =
        _uiState.update { it.copy(actionStatus = status) }

    /** 이동 중에는 일정 간격으로 남은 시간을 다시 계산한다. 도착 직전이면 "도착" 버튼이 켜진다. */
    private fun startMovingTicker() {
        movingTickerJob?.cancel()
        movingTickerJob = viewModelScope.launch {
            while (true) {
                delay(movingTickMillis)
                refreshMoving()
            }
        }
    }

    /** 지금 시각과 서버가 알려 준 도착 예정 시각(있으면)으로 약속 이동 단계의 값을 다시 만든다. */
    private fun refreshMoving() {
        val option = movingOption ?: return
        _uiState.update { state ->
            val current = state.moving
            if (current == null || current.hasArrived) {
                state
            } else {
                state.withMoving(
                    option.toMoving(
                        departedAtMillis, nowMillis(), travelLabels, current.canArrive, serverArrivalMillis
                    )
                )
            }
        }
    }

    /**
     * 시간이 흘러도 "N분 전 위치"가 저절로 바뀌도록 일정 간격으로 친구들의 위치 경과 시간을 다시 계산한다.
     * 새 위치를 받으면 [locatedBy]가 바로 원래 표시로 되돌리므로 이 간격을 기다리지 않는다.
     */
    private fun startStaleLocationTicker() {
        if (staleTickerJob?.isActive == true) return
        staleTickerJob = viewModelScope.launch {
            // 받아 둔 위치가 있는 동안만 돈다. 위치가 하나도 없으면 끝나서, 위치를 받기 전에는 아무 일도 하지 않는다.
            while (_uiState.value.members.any { it.locationUpdatedAtMillis != null }) {
                delay(movingTickMillis)
                refreshStaleLocations()
            }
        }
    }

    private fun refreshStaleLocations() {
        val now = nowMillis()
        _uiState.update { state ->
            state.copy(
                members = state.members.map { member ->
                    if (member.isMe || member.locationUpdatedAtMillis == null) {
                        member
                    } else {
                        member.copy(staleMinutes = staleMinutesOf(member.locationUpdatedAtMillis, now))
                    }
                }
            )
        }
    }

    // ---- 실시간 위치 공유 ----

    /**
     * 연결하고 약속의 위치·도착 예정·도착·공유 종료·오류 소식을 받기 시작한다. 내 위치 전송은 출발한 뒤에 시작한다.
     * 이미 위치 공유가 종료된 약속은 위치와 도착 예정을 받지 않는다.
     */
    private fun startRealtime() {
        val realtime = locationRealtime ?: return
        realtime.connect()
        if (!_uiState.value.locationSharingEnded) {
            collectRealtime(realtime.locations(appointmentId), ::onLocationUpdate)
            collectRealtime(realtime.etas(appointmentId), ::onEtaUpdate)
        }
        collectRealtime(realtime.arrivals(appointmentId), ::onArrivalUpdate)
        collectRealtime(realtime.departures(appointmentId), ::onDepartureUpdate)
        collectRealtime(realtime.sharingEnds(appointmentId), ::onSharingEnd)
        collectRealtime(realtime.errors(), ::onShareError)
        collectRealtime(realtime.isConnected, ::onConnectionChanged)
        if (arrivalApprovalRepository != null) {
            collectRealtime(realtime.arrivalApprovals(appointmentId), ::onArrivalApprovalEvent)
        }
    }

    private fun <T> collectRealtime(flow: Flow<T>, handle: (T) -> Unit) {
        realtimeJobs += viewModelScope.launch { flow.collect(handle) }
    }

    /** 출발한 뒤 내 위치가 바뀔 때마다(최소 [locationSendIntervalMillis] 간격으로) 서버에 보낸다. */
    private fun startLocationSharing() {
        val realtime = locationRealtime ?: return
        val updates = locationUpdates ?: return
        if (_uiState.value.locationSharingEnded) return
        shareJob?.cancel()
        lastSentMillis = null
        Log.i(LOCATION_LOG_TAG, "위치 전송 시작: appointmentId=$appointmentId")
        shareJob = viewModelScope.launch {
            updates.updates().collect { coordinates ->
                val now = nowMillis()
                val last = lastSentMillis
                if (last == null || now - last >= locationSendIntervalMillis) {
                    lastSentMillis = now
                    realtime.sendLocation(appointmentId, coordinates.latitude, coordinates.longitude)
                    // 서버는 내 위치를 나에게 돌려주지 않아서, 지도에 내 마커를 그리려고 보낸 위치를 내 카드에 적어 둔다.
                    _uiState.update { state ->
                        state.copy(
                            members = state.members.map {
                                if (it.isMe) it.copy(latitude = coordinates.latitude, longitude = coordinates.longitude) else it
                            }
                        )
                    }
                }
            }
        }
    }

    /**
     * 위치 권한 상태를 새로 확인한 결과. 권한이 없어서 위치 전송이 시작되지 못했다가 나중에 허용되면 전송을 다시 시작한다.
     * 도착했거나 공유가 끝나서 멈춘 경우([stopLocationSharing])에는 다시 시작하지 않는다.
     */
    fun onLocationPermissionChecked(granted: Boolean) {
        _uiState.update { if (it.locationPermissionGranted == granted) it else it.copy(locationPermissionGranted = granted) }
        val state = _uiState.value
        val ended = shareJob?.let { !it.isActive } ?: false
        if (granted && ended && state.stage == RouteStage.MOVING && state.moving?.hasArrived == false) {
            startLocationSharing()
        }
        // 설정 화면에서 돌아왔을 때: 선택 화면이 열려 있고 위치를 못 가져온 상태면 자동으로 다시 조회한다.
        val picker = state.startPicker
        if (granted && picker.isOpen && picker.current == null && picker.currentStatus in RetryableCurrentStatuses) {
            requestCurrentLocation()
        }
    }

    private fun stopLocationSharing(reason: String) {
        if (shareJob?.isActive == true) Log.i(LOCATION_LOG_TAG, "위치 전송 중단: appointmentId=$appointmentId, 이유=$reason")
        shareJob?.cancel()
        shareJob = null
    }

    private fun isMe(memberId: Long): Boolean = myMemberId != null && myMemberId == memberId.toString()

    /**
     * 약속방에 들어올 때 한 번 서버에서 받아 지도에 바로 그린다. 실패해도 실시간 소식으로 이어서 받으므로 따로 알리지 않는다.
     * 받은 값은 멤버 목록이 늦게 채워져도 다시 맞출 수 있게 보관한다.
     */
    private fun loadLocationSnapshot(overwrite: Boolean = false) {
        val repository = travelRepository ?: return
        snapshotJob?.cancel()
        snapshotJob = viewModelScope.launch {
            val result = repository.getLocations(appointmentId)
            if (result is TravelResult.Success) {
                locationSnapshot = result.value.filterNot { it.location.memberId in removedMarkerIds }
                applyLocationSnapshot(overwrite)
            }
        }
    }

    /**
     * 실시간 연결 상태가 바뀌었다. 끊겼다가 다시 연결되면 그 사이에 놓친 소식을 서버에서 다시 받아 화면을 맞춘다.
     * 처음 연결은 입장 시 이미 불러온 값이 있으므로 건너뛴다.
     */
    private fun onConnectionChanged(connected: Boolean) {
        if (!connected) return
        if (!hasConnectedBefore) {
            hasConnectedBefore = true
            return
        }
        refreshAfterReconnect()
    }

    /** 친구 위치(가장 최근 값으로 덮어씀), 도착 승인 요청, 약속 상세(친구·내 도착 상태)를 다시 받아 온다. */
    private fun refreshAfterReconnect() {
        if (!_uiState.value.locationSharingEnded) loadLocationSnapshot(overwrite = true)
        loadArrivalApprovals()
        onRefreshAppointment()
    }

    /**
     * 화면이 앞에 오거나(true) 뒤로 가는(false) 때 부른다. 앞에 있는 동안 [periodicRefreshMillis]마다 위치·도착·승인 상태를 다시 받아 와서,
     * 실시간 소식을 놓쳤을 때도 화면이 서버 상태에 맞춰지게 한다. 뒤로 가면 멈춘다.
     * 앱을 다시 열어 화면이 앞으로 돌아오면 그동안 바뀐 것이 있을 수 있어 바로 한 번 받아 온다.
     * 위치 공유가 이미 종료된 약속은 서버가 위치를 더 주지 않으므로 다시 받지 않는다.
     */
    fun onScreenActive(active: Boolean) {
        if (!active) {
            periodicRefreshJob?.cancel()
            periodicRefreshJob = null
            return
        }
        if (periodicRefreshJob?.isActive == true || _uiState.value.locationSharingEnded) return
        val returning = hasBeenActive
        hasBeenActive = true
        periodicRefreshJob = viewModelScope.launch {
            if (returning) onRefresh()
            while (!_uiState.value.locationSharingEnded) {
                delay(periodicRefreshMillis)
                refreshPeriodically()
            }
        }
    }

    /**
     * 화면에 들어오거나 당겨서 새로고침할 때 부른다. 위치·도착 예정·승인 상태와 약속 상세를 서버에서 다시 받아 오는 동안
     * [RouteUiState.isRefreshing]을 켠다. 이미 새로고침 중이면 다시 요청하지 않는다.
     * 받는 일이 너무 빨리 끝나도 표시가 깜빡이지 않게 [MIN_REFRESH_INDICATOR_MILLIS] 동안은 유지한다.
     */
    fun onRefresh() {
        if (_uiState.value.isRefreshing) return
        _uiState.update { it.copy(isRefreshing = true) }
        viewModelScope.launch {
            try {
                val minimumShown = launch { delay(MIN_REFRESH_INDICATOR_MILLIS) }
                refreshAfterReconnect()
                snapshotJob?.join()
                approvalsJob?.join()
                minimumShown.join()
            } finally {
                _uiState.update { it.copy(isRefreshing = false) }
            }
        }
    }

    private fun refreshPeriodically() {
        if (_uiState.value.locationSharingEnded) return
        refreshAfterReconnect()
    }

    /**
     * 받아 둔 위치를 반영한다. 이미 실시간으로 더 새 위치를 받은 멤버(좌표가 있는 멤버)는 건드리지 않는다.
     * [overwrite]이면 연결이 끊겼던 사이에 달라졌을 수 있으므로 친구의 위치를 방금 받은 값으로 덮어쓴다.
     * 내 도착 예정은 이동 중일 때만 반영된다([onEtaUpdate]).
     */
    private fun applyLocationSnapshot(overwrite: Boolean = false) {
        locationSnapshot.forEach { snapshot ->
            val update = snapshot.location
            _uiState.update { state ->
                if (isMe(update.memberId)) {
                    state.copy(
                        members = state.members.map { member ->
                            if (member.isMe && member.latitude == null && member.longitude == null) {
                                member.copy(latitude = update.latitude, longitude = update.longitude)
                            } else {
                                member
                            }
                        }
                    )
                } else {
                    state.updateFriend(update.memberId.toString()) { member ->
                        if (!overwrite && member.latitude != null && member.longitude != null) {
                            member
                        } else {
                            member.locatedBy(update, RouteTime.parseServer(update.updatedAt))
                        }
                    }
                }
            }
            snapshot.eta?.let(::onEtaUpdate)
        }
        startStaleLocationTicker()
    }

    /** 친구의 위치 소식. 이동 중이면 이동수단과 함께 "이동 중"으로, 도착했으면 "도착 완료"로 바꾼다. */
    private fun onLocationUpdate(update: MemberLocationUpdate) {
        if (isMe(update.memberId) || _uiState.value.locationSharingEnded) return
        removedMarkerIds -= update.memberId
        _uiState.update { state ->
            // 실시간으로 받은 위치는 방금 받은 것이다. 서버 시각과 기기 시계가 어긋나도 오래된 위치로 잘못 보이지 않게 지금으로 본다.
            val receivedAt = nowMillis()
            state.updateFriend(update.memberId.toString()) { member -> member.locatedBy(update, receivedAt) }
        }
        startStaleLocationTicker()
    }

    /**
     * 받은 위치를 멤버에 반영한다. [updatedAtMillis]는 그 위치를 서버가 받은 시각이며, 모르면 null이다.
     * 오래된 위치인지([RouteMemberUiState.staleMinutes])도 여기서 함께 계산한다.
     */
    private fun RouteMemberUiState.locatedBy(update: MemberLocationUpdate, updatedAtMillis: Long?): RouteMemberUiState {
        val located = copy(
            latitude = update.latitude,
            longitude = update.longitude,
            locationUpdatedAtMillis = updatedAtMillis,
            staleMinutes = staleMinutesOf(updatedAtMillis, nowMillis())
        )
        return when {
            status == RouteMemberStatus.ARRIVED -> located
            update.departureStatus == MemberDepartureStatus.DEPARTED -> located.asMoving(travelLabels)
            update.departureStatus == MemberDepartureStatus.ARRIVED -> located.asArrived(travelLabels)
            else -> located
        }
    }

    /**
     * 도착 예정이 서버에서 다시 계산되어 오면 반영한다.
     * 내 것이면 남은 시간과 도착지 카드를 그 시각으로 맞추고, 친구 것이면 이동 중인 친구의 남은 분만 바꾼다.
     */
    private fun onEtaUpdate(update: MemberEtaUpdate) {
        if (_uiState.value.locationSharingEnded) return
        if (!isMe(update.memberId)) {
            onFriendEtaUpdate(update)
            return
        }
        val arrival = RouteTime.parseServer(update.estimatedArrivalTime) ?: return
        val state = _uiState.value
        if (state.stage != RouteStage.MOVING || state.moving?.hasArrived != false) return
        serverArrivalMillis = arrival
        refreshMoving()
        val gap = appointmentMillis?.let { RouteTime.minutesBetween(arrival, it) }
        _uiState.update {
            it.copy(
                destinationEstimateTitle = travelLabels.estimateTitle.format(RouteTime.formatClock(arrival)),
                destinationEstimateNote = estimateNote(appointmentMillis, gap, travelLabels)
                    ?: it.destinationEstimateNote
            )
        }
    }

    /** 이동 중인 친구의 남은 분을 바꾼다. 출발 전이거나 이미 도착한 친구, 남은 시간을 알 수 없는 소식은 무시한다. */
    private fun onFriendEtaUpdate(update: MemberEtaUpdate) {
        val minutes: Int = update.remainingMinutes
            ?: RouteTime.parseServer(update.estimatedArrivalTime)
                ?.let { ((it - nowMillis() + 59_999L) / 60_000L).toInt() }
            ?: return
        _uiState.update { state ->
            state.updateFriend(update.memberId.toString()) { member ->
                if (member.status != RouteMemberStatus.MOVING) {
                    member
                } else {
                    val remaining = minutes.coerceAtLeast(0)
                    member.copy(
                        remainingMinutes = remaining,
                        description = travelLabels.friendMovingText(member.transport, remaining)
                    )
                }
            }
        }
    }

    private fun onArrivalUpdate(update: MemberArrival) {
        if (isMe(update.memberId)) {
            applyMyArrival(RouteTime.parseServer(update.arrivedAt) ?: nowMillis())
        } else {
            _uiState.update { state ->
                state.updateFriend(update.memberId.toString()) {
                    it.asArrived(travelLabels, RouteTime.parseServer(update.arrivedAt))
                }
            }
        }
    }

    /** 친구가 출발했다는 소식. 위치를 기다리지 않고 바로 이동 중으로 바꾼다. 이미 이동 중이거나 도착한 친구는 그대로 둔다. */
    private fun onDepartureUpdate(update: MemberDeparture) {
        if (isMe(update.memberId)) return
        _uiState.update { state ->
            state.updateFriend(update.memberId.toString()) { member ->
                if (member.status == RouteMemberStatus.NOT_STARTED) member.asMoving(travelLabels) else member
            }
        }
    }

    /** 내 위치 공유가 끝났으면(직접 껐거나 도착) 더 보내지 않는다. 친구의 공유 종료는 마지막 상태를 그대로 둔다. */
    private fun onSharingEnd(end: LocationShareEnd) {
        val mine = isMe(end.memberId)
        if (mine) stopLocationSharing("내 위치 공유 종료 소식")
        when (end.reason) {
            // 위치 공유를 직접 끄거나 설정에서 꺼서 끝났다. 그 멤버의 마커를 지도에서 지운다.
            LocationShareEndReason.USER_REQUEST -> removeMarker(end.memberId)
            LocationShareEndReason.SETTING_DISABLED -> {
                removeMarker(end.memberId)
                if (mine) showSharingDisabledNotice()
            }
            // 약속이 끝나거나 취소되어 끝났다. 서버는 이동 중이던 멤버마다 이 소식을 보내므로,
            // 누구의 소식이든 약속의 위치 공유가 끝났다는 뜻이다. 그 멤버의 마커를 내리고 남은 시간도 지운다.
            LocationShareEndReason.APPOINTMENT_ENDED, LocationShareEndReason.APPOINTMENT_CANCELED -> {
                removeMarker(end.memberId)
                clearRemainingMinutes(end.memberId)
                markSharingEnded()
            }
            // 도착해서 끝난 경우는 도착한 자리를 그대로 둔다.
            LocationShareEndReason.ARRIVED, LocationShareEndReason.UNKNOWN -> Unit
        }
    }

    /** 위치 공유가 끝나서 더 알 수 없는 친구의 남은 분을 지운다. 이동 중이라는 문구는 그대로 둔다. */
    private fun clearRemainingMinutes(memberId: Long) {
        _uiState.update { state ->
            state.updateFriend(memberId.toString()) { member ->
                if (member.remainingMinutes == null) {
                    member
                } else {
                    member.copy(
                        remainingMinutes = null,
                        description = travelLabels.friendMovingText(member.transport)
                    )
                }
            }
        }
    }

    /**
     * 약속의 위치 공유가 종료됐다. 내 위치 전송을 멈추고, 이후 받는 위치·도착 예정 소식은 무시하며, 안내를 한 번 보여 준다.
     * 이 화면이 보는 약속에만 해당하고 다른 약속에는 영향이 없다.
     */
    private fun markSharingEnded() {
        stopLocationSharing("약속의 위치 공유 종료")
        _uiState.update { if (it.locationSharingEnded) it else it.copy(locationSharingEnded = true) }
        showSharingEndedNotice()
    }

    /** 위치 공유가 종료됐다는 안내를 화면에 한 번 보여 주도록 표시한다. */
    private fun showSharingEndedNotice() {
        if (sharingEndedNoticed) return
        sharingEndedNoticed = true
        _uiState.update { it.copy(locationSharingEndedNotice = true) }
    }

    /** 위치 공유 종료 안내를 화면에 보여 주었다. */
    fun onLocationSharingEndedNoticeShown() = _uiState.update { it.copy(locationSharingEndedNotice = false) }

    /** 멤버의 마지막 위치를 지워 지도에서 마커를 없앤다. 이동 상태와 카드는 그대로 두고, 입장 시 받아 둔 위치도 함께 뺀다. */
    private fun removeMarker(memberId: Long) {
        removedMarkerIds += memberId
        locationSnapshot = locationSnapshot.filterNot { it.location.memberId == memberId }
        _uiState.update { state ->
            state.copy(
                members = state.members.map { member ->
                    if (member.id == memberId.toString()) {
                        member.copy(latitude = null, longitude = null, locationUpdatedAtMillis = null, staleMinutes = null)
                    } else {
                        member
                    }
                }
            )
        }
    }

    /** 마이페이지 설정 때문에 내 위치를 보낼 수 없다는 안내를 화면에 한 번 보여 주도록 표시한다. */
    private fun showSharingDisabledNotice() {
        if (sharingDisabledNoticed) return
        sharingDisabledNoticed = true
        _uiState.update { it.copy(locationSharingDisabledNotice = true) }
    }

    /** 위치 공유 꺼짐 안내를 화면에 보여 주었다. */
    fun onLocationSharingNoticeShown() = _uiState.update { it.copy(locationSharingDisabledNotice = false) }

    /** 서버가 내 위치를 거절했을 때. 너무 자주 보낸 경우와 출발 전 오류는 다음 갱신에서 풀리므로 계속 보낸다. */
    private fun onShareError(error: LocationShareError) {
        val stops = error !in KeepsSharingErrors
        Log.w(LOCATION_LOG_TAG, "서버가 내 위치를 거절: error=$error, 위치 전송 ${if (stops) "중단" else "계속"}")
        when (error) {
            LocationShareError.SETTING_DISABLED -> {
                stopLocationSharing("설정에서 위치 공유가 꺼짐")
                _uiState.value.members.firstOrNull { it.isMe }?.id?.toLongOrNull()?.let(::removeMarker)
                showSharingDisabledNotice()
            }
            LocationShareError.SHARING_ENDED -> {
                _uiState.value.members.firstOrNull { it.isMe }?.id?.toLongOrNull()?.let(::removeMarker)
                markSharingEnded()
            }
            LocationShareError.SHARING_STOPPED, LocationShareError.OTHER -> stopLocationSharing("서버 거절($error)")
            LocationShareError.NOT_DEPARTED, LocationShareError.TOO_FREQUENT -> Unit
        }
    }

    override fun onCleared() {
        periodicRefreshJob?.cancel()
        realtimeJobs.forEach { it.cancel() }
        realtimeJobs.clear()
        stopLocationSharing("화면 종료")
        locationRealtime?.disconnect()
    }

    /** 도착지 카드의 출발 위치 줄을 눌렀을 때. 열 때마다 내 기본 위치를 새로 불러온다. */
    fun onOpenStartPicker() {
        _uiState.update { it.openStartPicker() }
        if (_uiState.value.startPicker.isOpen) loadBasicLocations()
    }

    fun onCloseStartPicker() = _uiState.update { it.closeStartPicker() }

    fun onSelectStartCandidate(candidate: RouteStartLocation) =
        _uiState.update { it.selectStartCandidate(candidate) }

    /** "여기에서 출발하기". 위치를 확정하고, 그 위치를 약속에 등록한 뒤 이동수단 후보를 불러온다. */
    fun onConfirmStartLocation() {
        if (!_uiState.value.startPicker.let { it.isOpen && it.canConfirm }) return
        _uiState.update { it.confirmStartLocation() }
        _uiState.value.startLocation?.let(::loadTravelOptions)
    }

    /** 이동수단 후보 불러오기에 실패했을 때 같은 출발 위치로 다시 시도한다. */
    fun onRetryTravelOptions() {
        val state = _uiState.value
        if (state.optionsStatus != RouteRequestStatus.FAILED) return
        state.startLocation?.let(::loadTravelOptions)
    }

    private fun loadTravelOptions(start: RouteStartLocation) {
        val repository = travelRepository ?: return
        val latitude = start.latitude ?: return
        val longitude = start.longitude ?: return
        optionsJob?.cancel()
        _uiState.update {
            it.copy(
                options = emptyList(),
                selectedTransport = null,
                expandedTransport = null,
                destinationEstimateTitle = "",
                destinationEstimateNote = "",
                optionsStatus = RouteRequestStatus.LOADING,
                actionStatus = RouteRequestStatus.IDLE
            )
        }
        optionsJob = viewModelScope.launch {
            val registered = repository.registerDepartureLocation(appointmentId, start.name, latitude, longitude)
            val found = if (registered is TravelResult.Success) {
                (repository.getTravelOptions(appointmentId, latitude, longitude) as? TravelResult.Success)?.value
            } else {
                null
            }
            val options = found?.toRouteOptions(start.name, travelLabels).orEmpty()
            appointmentMillis = RouteTime.parseServer(found?.appointmentDateTime)
            _uiState.update {
                it.copy(
                    options = options,
                    optionsStatus = if (options.isEmpty()) RouteRequestStatus.FAILED else RouteRequestStatus.IDLE
                )
            }
        }
    }

    /** 위치 검색어가 바뀌었을 때. 입력이 멈추면 검색한다. */
    fun onStartQueryChange(query: String) {
        searchJob?.cancel()
        val keyword = query.trim()
        _uiState.update {
            it.copy(
                startPicker = it.startPicker.copy(
                    query = query,
                    searchResults = emptyList(),
                    searchStatus = if (keyword.isEmpty() || placeSearchRepository == null) {
                        RouteSearchStatus.IDLE
                    } else {
                        RouteSearchStatus.LOADING
                    }
                )
            )
        }
        val repository = placeSearchRepository ?: return
        if (keyword.isEmpty()) return
        searchJob = viewModelScope.launch {
            delay(searchDebounceMillis)
            val result = repository.search(keyword, PlaceSearchType.PLACE)
            _uiState.update { state ->
                state.copy(startPicker = state.startPicker.withSearchResult(result))
            }
        }
    }

    /**
     * "현재 위치" 줄을 눌렀을 때 권한이 이미 있는 경우. 이미 가져온 위치가 있으면 그대로 고르고,
     * 없으면 현재 위치를 새로 가져온다.
     */
    fun onCurrentLocationClick() {
        val current = _uiState.value.startPicker.current
        if (current != null) {
            onSelectStartCandidate(current)
        } else {
            requestCurrentLocation()
        }
    }

    /** 위치 권한을 받은 뒤 현재 위치를 가져온다. */
    fun requestCurrentLocation() {
        val provider = currentLocationProvider
        if (provider == null) {
            setCurrentStatus(RouteCurrentLocationStatus.FAILED)
            return
        }
        currentLocationJob?.cancel()
        setCurrentStatus(RouteCurrentLocationStatus.LOADING)
        currentLocationJob = viewModelScope.launch {
            val coordinates = provider.current()
            if (coordinates == null) {
                setCurrentStatus(
                    if (provider.isLocationEnabled()) RouteCurrentLocationStatus.FAILED
                    else RouteCurrentLocationStatus.LOCATION_OFF
                )
            } else {
                val current = RouteStartLocation(
                    id = CURRENT_LOCATION_ID,
                    kind = RouteStartKind.CURRENT,
                    name = currentLocationName,
                    latitude = coordinates.latitude,
                    longitude = coordinates.longitude
                )
                _uiState.update { state ->
                    state.copy(
                        startPicker = state.startPicker.copy(
                            current = current,
                            currentStatus = RouteCurrentLocationStatus.IDLE,
                            selected = if (state.startPicker.isOpen) current else state.startPicker.selected
                        )
                    )
                }
                resolveCurrentAddress(coordinates)
            }
        }
    }

    /** 현재 위치 좌표의 주소를 찾아 카드 보조 문구로 채운다. 못 찾으면 그대로 둔다. */
    private fun resolveCurrentAddress(coordinates: RouteCoordinates) {
        val resolver = addressResolver ?: return
        viewModelScope.launch {
            val address = resolver.resolve(coordinates.latitude, coordinates.longitude) ?: return@launch
            _uiState.update { state ->
                val picker = state.startPicker
                val current = picker.current
                if (current == null || current.latitude != coordinates.latitude || current.longitude != coordinates.longitude) {
                    state
                } else {
                    val withAddress = current.copy(detail = address)
                    state.copy(
                        startPicker = picker.copy(
                            current = withAddress,
                            selected = if (picker.selected?.id == current.id) withAddress else picker.selected
                        )
                    )
                }
            }
        }
    }

    fun onCurrentLocationPermissionDenied() = setCurrentStatus(RouteCurrentLocationStatus.PERMISSION_DENIED)

    private fun setCurrentStatus(status: RouteCurrentLocationStatus) =
        _uiState.update { it.copy(startPicker = it.startPicker.copy(currentStatus = status)) }

    private fun loadBasicLocations() {
        val repository = memberLocationRepository ?: return
        viewModelScope.launch {
            val result = repository.getLocations()
            _uiState.update { state ->
                val picker = state.startPicker
                state.copy(
                    startPicker = when (result) {
                        is MemberLocationResult.Success -> picker.copy(
                            basicLocations = result.value.map { location ->
                                RouteStartLocation(
                                    id = "$BASIC_LOCATION_ID_PREFIX${location.locationId}",
                                    kind = RouteStartKind.BASIC,
                                    name = location.name,
                                    detail = location.address,
                                    latitude = location.latitude,
                                    longitude = location.longitude
                                )
                            },
                            basicLocationsFailed = false
                        )
                        else -> picker.copy(basicLocationsFailed = true)
                    }
                )
            }
        }
    }

    /**
     * 뒤로 가기. 경로 선택 단계에서는 초기화면으로 돌아가고 true를 돌려 준다.
     * 그 밖의 단계에서는 처리하지 않고 false를 돌려 주어 호출한 쪽이 화면을 닫게 한다.
     */
    fun onBack(): Boolean {
        val current = _uiState.value
        if (current.stage != RouteStage.SELECT) return false
        _uiState.value = current.closeStartPicker().closeRouteSelection()
        return true
    }

    private companion object {
        const val LOCATION_LOG_TAG = "RouteLocation"
        val KeepsSharingErrors = setOf(LocationShareError.NOT_DEPARTED, LocationShareError.TOO_FREQUENT)
        const val DEFAULT_CURRENT_LOCATION_NAME = "현재 위치"
        const val DEFAULT_SEARCH_DEBOUNCE_MILLIS = 300L
        const val DEFAULT_MOVING_TICK_MILLIS = 30_000L
        const val DEFAULT_LOCATION_SEND_MILLIS = 5_000L
        const val DEFAULT_ARRIVAL_RETRY_TICK_MILLIS = 1_000L

        /** 화면이 앞에 있는 동안 위치·도착·승인 상태를 다시 받아 오는 간격 */
        const val DEFAULT_PERIODIC_REFRESH_MILLIS = 30_000L
        const val MIN_REFRESH_INDICATOR_MILLIS = 600L

        /** 도착 요청이 거절된 뒤 다시 요청할 수 있을 때까지 기다리는 시간(서버 규칙 1분). */
        const val ARRIVAL_RETRY_MILLIS = 60_000L
        const val DAY_MILLIS = 24 * 60 * 60_000L
        const val CURRENT_LOCATION_ID = "current"
        val RetryableCurrentStatuses = setOf(
            RouteCurrentLocationStatus.FAILED,
            RouteCurrentLocationStatus.LOCATION_OFF,
            RouteCurrentLocationStatus.PERMISSION_DENIED
        )
        const val BASIC_LOCATION_ID_PREFIX = "basic-"
    }
}

private fun RouteStartPickerUiState.withSearchResult(
    result: PlaceSearchResult<PlaceSearchPage>
): RouteStartPickerUiState = when (result) {
    is PlaceSearchResult.Success -> {
        val places = result.value.places.mapNotNull { it.toStartLocation() }
        copy(
            searchResults = places,
            searchStatus = if (places.isEmpty()) RouteSearchStatus.EMPTY else RouteSearchStatus.IDLE
        )
    }
    else -> copy(searchResults = emptyList(), searchStatus = RouteSearchStatus.FAILED)
}

/** 좌표가 없는 검색 결과는 경로를 조회할 수 없어서 목록에서 뺀다. */
private fun SearchedPlace.toStartLocation(): RouteStartLocation? {
    val lat = latitude ?: return null
    val lng = longitude ?: return null
    return RouteStartLocation(
        id = "search-$kakaoPlaceId",
        kind = RouteStartKind.SEARCH,
        name = name,
        detail = listOfNotNull(lineNames, roadAddress ?: jibunAddress).joinToString("·").takeIf { it.isNotBlank() },
        latitude = lat,
        longitude = lng
    )
}

/**
 * 새로 받은 약속 상세의 멤버 목록을 현재 화면의 멤버 카드에 합친다. 내 카드와, 이미 더 앞선 상태(이동 중·도착)인 친구 카드는
 * 실시간으로 받은 값을 지키고 이름·이동수단만 새로 맞춘다. 새 멤버는 추가하고 나간 멤버는 뺀다.
 */
private fun mergeMembers(
    current: List<RouteMemberUiState>,
    latest: List<RouteMemberUiState>
): List<RouteMemberUiState> = latest.map { fresh ->
    val old = current.firstOrNull { it.id == fresh.id } ?: return@map fresh
    when {
        old.isMe -> old.copy(name = fresh.name)
        old.status.ordinal >= fresh.status.ordinal ->
            old.copy(name = fresh.name, plannedTransport = fresh.plannedTransport)
        else -> fresh.copy(
            latitude = old.latitude,
            longitude = old.longitude,
            locationUpdatedAtMillis = old.locationUpdatedAtMillis,
            staleMinutes = old.staleMinutes
        )
    }
}

/** 친구가 이동을 시작했다. 약속 상세가 알려 준 이동수단이 있으면 함께 보여 준다. */
private fun RouteMemberUiState.asMoving(labels: RouteTravelLabels): RouteMemberUiState {
    val shown = plannedTransport ?: transport
    return copy(
        status = RouteMemberStatus.MOVING,
        statusLabel = null,
        description = labels.friendMovingText(shown, remainingMinutes),
        transport = shown
    )
}

private fun RouteMemberUiState.asArrived(labels: RouteTravelLabels, arrivedAt: Long? = null): RouteMemberUiState {
    val at = arrivedAt ?: arrivedAtMillis
    return copy(
        status = RouteMemberStatus.ARRIVED,
        statusLabel = null,
        description = labels.friendArrived,
        remainingMinutes = null,
        arrivedAtMillis = at
    )
}

/** 성공했거나, 서버가 [alreadyDone]이라고 답한 경우(이미 같은 상태라는 뜻)면 true. */
private fun TravelResult<*>.isSuccessOr(alreadyDone: TravelRejectReason): Boolean =
    this is TravelResult.Success || (this is TravelResult.Rejected && reason == alreadyDone)
