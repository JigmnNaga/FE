package com.jigmnnaga.presentation.appointment.hostconfirmation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jigmnnaga.domain.model.AppointmentLocation
import com.jigmnnaga.domain.model.ConfirmDetailPlace
import com.jigmnnaga.domain.model.ConfirmationRejectReason
import com.jigmnnaga.domain.model.ConfirmationResult
import com.jigmnnaga.domain.model.PlaceSearchResult
import com.jigmnnaga.domain.model.PlaceSearchType
import com.jigmnnaga.domain.model.ScheduleResult
import com.jigmnnaga.domain.model.SearchedPlace
import com.jigmnnaga.domain.model.TimeCandidates
import com.jigmnnaga.domain.repository.ConfirmationRepository
import com.jigmnnaga.domain.repository.PlaceSearchRepository
import com.jigmnnaga.domain.repository.ScheduleRepository
import com.jigmnnaga.presentation.appointment.AppointmentRefreshSignal
import com.jigmnnaga.presentation.appointment.detail.formatDateLabel
import com.jigmnnaga.presentation.appointment.detail.formatTimeLabel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale

/** 방장 약속 확정 화면에서 사용자에게 한 번 알려야 하는 안내. */
enum class HostConfirmationNotice {
    /** 서버 저장소가 연결되지 않은 화면(미리보기 등)에서 저장이나 최종 확정을 눌렀을 때. */
    CONFIRM_API_NOT_CONNECTED,

    /** 로그인이 필요함. 로그인 화면으로 보낸다. */
    LOGIN_REQUIRED,
    NOT_HOST,
    APPOINTMENT_CANCELED,

    /** 후보 날짜나 후보 장소에 없는 값을 보냄. */
    INVALID_SELECTION,

    /** 장소를 확정하기 전에 세부 장소를 정하려고 했음. */
    PLACE_REQUIRED,

    /** 날짜·시간, 장소, 세부 장소 중 정해지지 않은 항목이 있어 최종 확정할 수 없음. */
    CONFIRMATION_INCOMPLETE,

    /** 확정하려는 약속 시각이 이미 지났음. */
    TIME_PASSED,
    ALREADY_CONFIRMED,
    FAILURE_RETRYABLE,
    FAILURE
}

/**
 * 방장 약속 확정 화면의 단계 이동, 항목별(날짜·시간 / 장소 / 세부 장소) 선택과 저장을 관리한다.
 *
 * 세 항목은 따로 확정하며 순서는 상관없다. 다만 세부 장소는 확정된 장소가 있어야 저장할 수 있다.
 * 저장하면 그 항목만 서버에 확정하고 요약 화면으로 돌아온다.
 * [confirmationRepository]가 없으면 서버로 보내지 않고 안내만 보낸다.
 * 세부 위치는 [placeSearchRepository]로 상호를 검색해 고르고,
 * 투표 현황은 [scheduleRepository]로 불러와 카드와 장소 후보에 표시한다.
 *
 * @param isHost 방장 여부. 방장이 아니면 저장할 수 없다.
 */
class HostConfirmationViewModel(
    initialState: HostConfirmationUiState,
    private val isHost: Boolean = true,
    private val appointmentId: Long = 0L,
    candidateLocations: List<AppointmentLocation> = emptyList(),
    private val confirmationRepository: ConfirmationRepository? = null,
    private val placeSearchRepository: PlaceSearchRepository? = null,
    private val scheduleRepository: ScheduleRepository? = null,
    private val searchDebounceMillis: Long = DEFAULT_SEARCH_DEBOUNCE_MILLIS,
    private val onConfirmed: () -> Unit = AppointmentRefreshSignal::notifyChanged,
    /** 이미 확정된 날짜와 시작 시간(`yyyy-MM-dd`, `HH:mm`). 다시 들어왔을 때 처음부터 선택된 상태로 둔다. */
    private val presetDateTime: Pair<String, String>? = null,
    /** 이미 확정된 장소의 후보 ID. */
    presetLocationId: Long? = null,
    /** 이미 정해진 세부 위치. 장소를 다시 확정해도 같은 장소면 그대로 유지한다. */
    presetDetailPlace: ConfirmDetailPlace? = null
) : ViewModel() {

    private var detailResults: Map<String, SearchedPlace> = emptyMap()
    private var selectedDetailPlace: SearchedPlace? = null
    private var keptDetailPlace: ConfirmDetailPlace? = presetDetailPlace
    private var confirmedLocationId: Long? = presetLocationId
    private var confirmedDateTime: Pair<String, String>? = presetDateTime
    private var searchJob: Job? = null
    private var loadJob: Job? = null
    private var statusJob: Job? = null
    private val locationIds: Map<String, Long> = candidateLocations
        .mapNotNull { location -> location.locationId?.let { it.toString() to it } }
        .toMap()

    /** 후보 장소별 좌표. 세부 위치를 검색할 때 고른 후보 장소에서 가까운 순으로 정렬하는 기준이 된다. */
    private val locationCoordinates: Map<Long, Pair<Double, Double>> = candidateLocations
        .mapNotNull { location ->
            val id = location.locationId ?: return@mapNotNull null
            val lat = location.latitude ?: return@mapNotNull null
            val lng = location.longitude ?: return@mapNotNull null
            id to (lat to lng)
        }
        .toMap()

    private val _uiState = MutableStateFlow(
        initialState.withPlaceChoices(candidateLocations).withPresetPlace(presetLocationId).withSaveEligibility()
    )
    val uiState: StateFlow<HostConfirmationUiState> = _uiState.asStateFlow()

    private val _notice = MutableStateFlow<HostConfirmationNotice?>(null)
    val notice: StateFlow<HostConfirmationNotice?> = _notice.asStateFlow()

    fun onEditDateTime() = moveTo(HostConfirmationStep.DATE_TIME)

    fun onEditPlace() = moveTo(HostConfirmationStep.PLACE)

    /** 장소가 확정되기 전에는 세부 장소 화면으로 가지 않고 먼저 장소를 확정하라고 안내한다. */
    fun onOpenDetailLocation() {
        if (confirmedLocationId == null) {
            _notice.value = HostConfirmationNotice.PLACE_REQUIRED
            return
        }
        moveTo(HostConfirmationStep.DETAIL_LOCATION)
    }

    /**
     * 시간표 칸을 누르면 만날 시간으로 그 칸 하나만 고른다. 이미 고른 칸을 다시 누르면 해제한다.
     * 저장은 [onSave]에서 한다. 없는 칸은 무시한다.
     */
    fun onSelectTimeCell(columnIndex: Int, rowIndex: Int) {
        edit {
            val map = heatmap ?: return@edit this
            if (!isEditing) return@edit this
            if (columnIndex !in map.columns.indices || rowIndex !in map.rows.indices) return@edit this
            val tapped = HostConfirmationTimeSelection(columnIndex, rowIndex)
            copy(timeSelection = if (timeSelection == tapped) null else tapped, confirmedTime = null)
        }
    }

    /** 확정 시각을 5분 단위 "HH:mm"으로 바꾼다. 고른 칸이 없거나 형식이 맞지 않으면 무시한다. 저장은 [onSave]에서 한다. */
    fun onChangeConfirmedTime(time: String) {
        edit {
            if (!isEditing || timeSelection == null || !time.isValidConfirmedTime()) return@edit this
            copy(confirmedTime = time)
        }
    }

    /** 장소 후보를 고르기만 하고 저장은 [onSave]에서 한다. 없는 후보는 무시한다. */
    fun onSelectPlace(id: String) {
        edit {
            if (!isEditing || placeChoices.none { it.id == id }) return@edit this
            copy(placeChoices = placeChoices.map { it.copy(selected = it.id == id) })
        }
    }

    fun onSelectDetailLocation(id: String) {
        if (!_uiState.value.isEditing) return
        detailResults[id]?.let { selectedDetailPlace = it }
        edit {
            if (detailLocationChoices.none { it.id == id }) return@edit this
            copy(detailLocationChoices = detailLocationChoices.map { it.copy(selected = it.id == id) })
        }
    }

    /** 세부 위치는 나중에 정하기로 하고 선택을 비운 채 요약 화면으로 돌아간다. 이미 확정된 값은 건드리지 않는다. */
    fun onChooseDetailLater() {
        selectedDetailPlace = null
        edit {
            copy(
                detailLocationChoices = detailLocationChoices.map { it.copy(selected = false) },
                detailSearchQuery = "",
                step = HostConfirmationStep.REVIEW
            )
        }
    }

    /** 확정된 항목의 "변경"을 누르면 선택을 비우고 새 값을 고를 수 있게 한다. 저장할 값을 고르기 전에는 저장할 수 없다. */
    fun onStartEditing() {
        if (_uiState.value.isEditing) return
        searchJob?.cancel()
        selectedDetailPlace = null
        detailResults = emptyMap()
        edit {
            when (step) {
                HostConfirmationStep.DATE_TIME -> copy(isEditing = true, timeSelection = null, confirmedTime = null)
                HostConfirmationStep.PLACE ->
                    copy(isEditing = true, placeChoices = placeChoices.map { it.copy(selected = false) })
                HostConfirmationStep.DETAIL_LOCATION ->
                    copy(isEditing = true, detailLocationChoices = emptyList(), detailSearchQuery = "")
                HostConfirmationStep.REVIEW -> this
            }
        }
    }

    /** 선택 화면에서는 요약 화면으로 돌아가고 true를 돌려준다. 요약 화면이면 false라 화면을 닫아야 한다. */
    fun onBack(): Boolean {
        return if (_uiState.value.step == HostConfirmationStep.REVIEW) {
            false
        } else {
            edit { copy(step = HostConfirmationStep.REVIEW) }
            true
        }
    }

    /**
     * 하단 "약속 확정하기". 세 항목이 모두 확정된 약속을 서버에서 최종 확정하고, 성공하면 완료 화면을 보여 준다.
     * 서버가 이때 확정 채팅 메시지와 멤버 알림을 보낸다. 실패하면 요약 화면에 남아 안내만 띄운다.
     */
    fun onFinalConfirm() {
        val state = _uiState.value
        if (!state.canFinalConfirm || state.isBusy || state.isCompleted) return
        val repository = confirmationRepository
        if (repository == null) {
            _notice.value = HostConfirmationNotice.CONFIRM_API_NOT_CONNECTED
            return
        }
        runSave {
            val result = repository.confirmAppointment(appointmentId)
            if (result !is ConfirmationResult.Success) {
                // 이미 확정된 약속이면 약속방이 확정 상태로 보이도록 최신 정보를 다시 받게 한다.
                if (result is ConfirmationResult.Rejected && result.reason == ConfirmationRejectReason.ALREADY_CONFIRMED) {
                    onConfirmed()
                }
                finishWithFailure(result)
                return@runSave
            }
            onConfirmed()
            edit { copy(isBusy = false, isCompleted = true) }
        }
    }

    /** 현재 선택 화면의 항목 하나를 서버에 확정하고 요약 화면으로 돌아간다. */
    fun onSave() {
        val state = _uiState.value
        if (state.step == HostConfirmationStep.REVIEW || !state.canSave || state.isBusy) return
        val repository = confirmationRepository
        if (repository == null) {
            _notice.value = HostConfirmationNotice.CONFIRM_API_NOT_CONNECTED
            return
        }
        when (state.step) {
            HostConfirmationStep.DATE_TIME -> saveDateTime(repository, state)
            HostConfirmationStep.PLACE -> savePlace(repository, state)
            HostConfirmationStep.DETAIL_LOCATION -> saveDetailLocation(repository, state)
            HostConfirmationStep.REVIEW -> Unit
        }
    }

    private fun saveDateTime(repository: ConfirmationRepository, state: HostConfirmationUiState) {
        val map = state.heatmap
        val selection = state.timeSelection
        // 서버는 날짜와 "HH:mm" 시각을 받는다. 시각은 고른 칸의 시작 시각이거나 선택 창에서 고른 5분 단위 값이다.
        val target = if (map != null && selection != null) {
            val date = map.columns.getOrNull(selection.columnIndex)?.id
            val time = state.confirmedTime ?: map.rows.getOrNull(selection.row)?.startTime
            if (date != null && time != null) date to time else null
        } else {
            null
        }
        if (target == null) {
            _notice.value = HostConfirmationNotice.INVALID_SELECTION
            return
        }
        runSave {
            val result = repository.confirmDateTime(appointmentId, target.first, target.second)
            if (result !is ConfirmationResult.Success) {
                finishWithFailure(result)
                return@runSave
            }
            confirmedDateTime = target
            onConfirmed()
            val label = formatConfirmedDateTime(target.first, target.second)
            edit {
                copy(
                    isBusy = false,
                    step = HostConfirmationStep.REVIEW,
                    dateTime = if (label != null) dateTime.copy(value = label) else dateTime
                )
            }
        }
    }

    private fun savePlace(repository: ConfirmationRepository, state: HostConfirmationUiState) {
        val choice = state.placeChoices.firstOrNull { it.selected }
        val locationId = choice?.id?.let { locationIds[it] }
        if (choice == null || locationId == null) {
            _notice.value = HostConfirmationNotice.INVALID_SELECTION
            return
        }
        val changed = locationId != confirmedLocationId
        // 같은 장소를 다시 확정하면 세부 위치를 유지하고, 다른 장소로 바꾸면 서버가 세부 위치를 비운다.
        val detail = if (changed) null else keptDetailPlace
        runSave {
            val result = repository.confirmLocation(appointmentId, locationId, detail)
            if (result !is ConfirmationResult.Success) {
                finishWithFailure(result)
                return@runSave
            }
            confirmedLocationId = locationId
            if (changed) {
                keptDetailPlace = null
                selectedDetailPlace = null
                detailResults = emptyMap()
            }
            onConfirmed()
            edit {
                copy(
                    isBusy = false,
                    step = HostConfirmationStep.REVIEW,
                    place = place.copy(value = choice.title),
                    detailLocation = if (changed) detailLocation.copy(value = null) else detailLocation,
                    detailLocationChoices = if (changed) emptyList() else detailLocationChoices,
                    detailSearchQuery = if (changed) "" else detailSearchQuery
                )
            }
        }
    }

    private fun saveDetailLocation(repository: ConfirmationRepository, state: HostConfirmationUiState) {
        val locationId = confirmedLocationId
        if (locationId == null) {
            _notice.value = HostConfirmationNotice.PLACE_REQUIRED
            return
        }
        val detail = selectedDetailPlace?.toConfirmDetailPlace()
        if (detail == null) {
            _notice.value = HostConfirmationNotice.INVALID_SELECTION
            return
        }
        val placeTitle = state.place.value
        runSave {
            val result = repository.confirmLocation(appointmentId, locationId, detail)
            if (result !is ConfirmationResult.Success) {
                finishWithFailure(result)
                return@runSave
            }
            keptDetailPlace = detail
            onConfirmed()
            edit {
                copy(
                    isBusy = false,
                    step = HostConfirmationStep.REVIEW,
                    detailLocation = detailLocation.copy(
                        value = listOfNotNull(placeTitle, detail.placeName).joinToString(" · ")
                    )
                )
            }
        }
    }

    private fun runSave(block: suspend () -> Unit) {
        edit { copy(isBusy = true) }
        viewModelScope.launch { block() }
    }

    private fun finishWithFailure(result: ConfirmationResult<*>) {
        edit { copy(isBusy = false) }
        _notice.value = result.toNotice()
    }

    /** 날짜별 시간표(칸별 가능 인원)를 불러온다. 이미 확정된 시간이 있으면 그 칸을 처음부터 골라 둔다. 로그인 뒤에도 다시 부른다. */
    fun loadTimeCandidates() {
        val repository = confirmationRepository ?: return
        if (!isHost || loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            when (val result = repository.getTimeCandidates(appointmentId)) {
                is ConfirmationResult.Success -> {
                    val map = result.value.toHeatmap()
                    edit {
                        copy(
                            heatmap = map,
                            // 확정된 시간을 보여 주는 중(변경 전)이면 그 칸을 골라 둔다.
                            timeSelection = if (dateTime.confirmed && !isEditing) {
                                map?.presetSelection(confirmedDateTime)
                            } else {
                                timeSelection.takeIf { map != null && it.fitsIn(map) }
                            },
                            confirmedTime = if (dateTime.confirmed && !isEditing) {
                                map?.presetTime(confirmedDateTime)
                            } else {
                                confirmedTime
                            }
                        )
                    }
                }
                else -> _notice.value = result.toNotice()
            }
        }
    }

    /** 참여자 응답 현황과 장소별 선택 인원을 불러와 카드 문구와 장소 후보 배지에 반영한다. 실패해도 확정에는 영향이 없다. */
    fun loadScheduleStatus() {
        val repository = scheduleRepository ?: return
        if (statusJob?.isActive == true) return
        statusJob = viewModelScope.launch {
            val result = repository.getScheduleStatus(appointmentId)
            if (result !is ScheduleResult.Success) return@launch
            val status = result.value
            val votes = status.locationVotes.associateBy { it.locationId.toString() }
            edit {
                copy(
                    dateTime = dateTime.copy(votedCount = status.submittedCount, totalCount = status.totalCount),
                    place = place.copy(
                        votedCount = status.locationVotes.sumOf { it.voteCount },
                        totalCount = status.totalCount
                    ),
                    placeChoices = placeChoices.map {
                        it.copy(voteCount = votes[it.id]?.voteCount ?: 0, totalCount = status.totalCount)
                    }
                )
            }
        }
    }

    /** 세부 위치 검색어를 바꾼다. 입력이 멈춘 뒤 상호·장소를 서버에서 검색해 결과를 후보로 보여 준다. */
    fun onDetailSearchQueryChange(value: String) {
        if (!_uiState.value.isEditing) return
        edit { copy(detailSearchQuery = value) }
        val repository = placeSearchRepository ?: return
        searchJob?.cancel()
        val keyword = value.trim()
        if (keyword.isEmpty()) {
            detailResults = emptyMap()
            edit { copy(detailLocationChoices = emptyList()) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(searchDebounceMillis)
            // 확정 장소는 처음 확정할 때 비어 있으므로, 고른 후보 장소의 좌표를 기준으로 쓴다. 좌표가 없으면 기존처럼 좌표 없이 검색한다.
            val origin = confirmedLocationId?.let(locationCoordinates::get)
            val result = repository.search(
                keyword,
                PlaceSearchType.PLACE,
                latitude = origin?.first,
                longitude = origin?.second
            )
            when (result) {
                is PlaceSearchResult.Success -> {
                    // 서버가 확정에 좌표를 요구하므로 좌표가 없는 장소는 고를 수 없게 뺀다.
                    val places = result.value.places.filter { it.latitude != null && it.longitude != null }
                    detailResults = places.associateBy { it.kakaoPlaceId }
                    edit {
                        copy(
                            detailLocationChoices = places.map {
                                HostConfirmationChoice(
                                    id = it.kakaoPlaceId,
                                    title = it.name,
                                    supportingText = it.roadAddress ?: it.jibunAddress,
                                    selected = it.kakaoPlaceId == selectedDetailPlace?.kakaoPlaceId
                                )
                            }
                        )
                    }
                }
                PlaceSearchResult.LoginRequired -> _notice.value = HostConfirmationNotice.LOGIN_REQUIRED
                is PlaceSearchResult.Failure -> _notice.value =
                    if (result.retryable) HostConfirmationNotice.FAILURE_RETRYABLE else HostConfirmationNotice.FAILURE
            }
        }
    }

    fun clearNotice() {
        _notice.value = null
    }

    private fun ConfirmationResult<*>.toNotice(): HostConfirmationNotice = when (this) {
        is ConfirmationResult.Success -> HostConfirmationNotice.FAILURE
        ConfirmationResult.LoginRequired -> HostConfirmationNotice.LOGIN_REQUIRED
        ConfirmationResult.NotHost -> HostConfirmationNotice.NOT_HOST
        is ConfirmationResult.Rejected -> when (reason) {
            ConfirmationRejectReason.APPOINTMENT_CANCELED -> HostConfirmationNotice.APPOINTMENT_CANCELED
            ConfirmationRejectReason.INVALID_DATE,
            ConfirmationRejectReason.INVALID_LOCATION -> HostConfirmationNotice.INVALID_SELECTION
            ConfirmationRejectReason.INCOMPLETE -> HostConfirmationNotice.CONFIRMATION_INCOMPLETE
            ConfirmationRejectReason.TIME_PASSED -> HostConfirmationNotice.TIME_PASSED
            ConfirmationRejectReason.ALREADY_CONFIRMED -> HostConfirmationNotice.ALREADY_CONFIRMED
        }
        is ConfirmationResult.Failure ->
            if (retryable) HostConfirmationNotice.FAILURE_RETRYABLE else HostConfirmationNotice.FAILURE
    }

    private fun HostConfirmationUiState.withPlaceChoices(
        locations: List<AppointmentLocation>
    ): HostConfirmationUiState {
        if (locations.isEmpty()) return this
        return copy(
            placeChoices = locations.mapNotNull { location ->
                val id = location.locationId?.toString() ?: return@mapNotNull null
                HostConfirmationChoice(
                    id = id,
                    title = location.placeName,
                    supportingText = listOfNotNull(location.lineNames, location.address)
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                        .ifBlank { null },
                    selected = placeChoices.firstOrNull { it.id == id }?.selected == true
                )
            },
            place = place.copy(candidateCount = locations.size)
        )
    }

    /** 이미 확정된 장소가 있으면 처음부터 선택된 상태로 둔다. 후보에 없으면 그대로 둔다. */
    private fun HostConfirmationUiState.withPresetPlace(locationId: Long?): HostConfirmationUiState {
        val id = locationId?.toString() ?: return this
        val choice = placeChoices.firstOrNull { it.id == id } ?: return this
        return copy(
            placeChoices = placeChoices.map { it.copy(selected = it.id == id) },
            place = place.copy(value = place.value ?: choice.title)
        )
    }

    /**
     * 선택 화면으로 간다. 이미 확정된 항목이면 확정된 값을 선택된 채 보여 주고(변경 전),
     * 확정 전이면 바로 고를 수 있는 상태로 연다.
     */
    private fun moveTo(step: HostConfirmationStep) {
        searchJob?.cancel()
        selectedDetailPlace = null
        edit {
            val confirmed = when (step) {
                HostConfirmationStep.DATE_TIME -> dateTime.confirmed
                HostConfirmationStep.PLACE -> place.confirmed
                HostConfirmationStep.DETAIL_LOCATION -> detailLocation.confirmed
                HostConfirmationStep.REVIEW -> false
            }
            val moved = copy(step = step, isEditing = !confirmed)
            if (!confirmed) moved else moved.showingConfirmed(step)
        }
    }

    /** 확정된 값을 선택된 채로 되돌려 놓는다. 선택 화면을 열 때마다 다시 맞춘다. */
    private fun HostConfirmationUiState.showingConfirmed(step: HostConfirmationStep): HostConfirmationUiState =
        when (step) {
            HostConfirmationStep.DATE_TIME -> copy(
                timeSelection = heatmap?.presetSelection(confirmedDateTime),
                confirmedTime = heatmap?.presetTime(confirmedDateTime)
            )
            HostConfirmationStep.PLACE -> copy(
                placeChoices = placeChoices.map { it.copy(selected = it.id == confirmedLocationId?.toString()) }
            )
            HostConfirmationStep.DETAIL_LOCATION -> {
                val kept = keptDetailPlace
                copy(
                    detailSearchQuery = kept?.placeName.orEmpty(),
                    detailLocationChoices = if (kept == null) {
                        emptyList()
                    } else {
                        listOf(
                            HostConfirmationChoice(
                                id = CONFIRMED_DETAIL_ID,
                                title = kept.placeName,
                                supportingText = kept.address,
                                selected = true
                            )
                        )
                    }
                )
            }
            HostConfirmationStep.REVIEW -> this
        }

    private fun edit(transform: HostConfirmationUiState.() -> HostConfirmationUiState) {
        _uiState.value = _uiState.value.transform().withSaveEligibility()
    }

    /** 방장이고 처리 중이 아니며 현재 선택 화면에서 고른 값이 있을 때만 저장할 수 있다. */
    private fun HostConfirmationUiState.withSaveEligibility(): HostConfirmationUiState = copy(
        canSave = isHost && !isBusy && isEditing && when (step) {
            HostConfirmationStep.REVIEW -> false
            HostConfirmationStep.DATE_TIME -> timeSelection != null
            HostConfirmationStep.PLACE -> placeChoices.any { it.selected }
            HostConfirmationStep.DETAIL_LOCATION -> detailLocationChoices.any { it.selected }
        }
    )

    companion object {
        const val DEFAULT_SEARCH_DEBOUNCE_MILLIS = 300L
        private const val CONFIRMED_DETAIL_ID = "confirmed-detail"
    }
}

/** 확정된 날짜·시간을 "9월 5일 토요일 · 오후 12:00"로 만든다. 날짜를 읽을 수 없으면 null. */
internal fun formatConfirmedDateTime(date: String?, time: String?): String? {
    val dateLabel = formatDateLabel(date) ?: return null
    val timeLabel = formatTimeLabel(time)
    return if (timeLabel != null) "$dateLabel · $timeLabel" else dateLabel
}

private fun Pair<String, String>.toCardValue(): String? = formatConfirmedDateTime(first, second)

private fun SearchedPlace.toConfirmDetailPlace(): ConfirmDetailPlace? {
    val lat = latitude ?: return null
    val lng = longitude ?: return null
    return ConfirmDetailPlace(
        placeName = name,
        address = roadAddress ?: jibunAddress,
        latitude = lat,
        longitude = lng
    )
}

private fun HostConfirmationTimeSelection?.fitsIn(map: HostConfirmationHeatmap): Boolean =
    this != null && columnIndex in map.columns.indices && row in map.rows.indices

/** 이미 확정된 날짜·시각이 들어 있는 칸 하나를 골라 둔다. 5분 단위 시각(13:05)은 그 시각이 속한 칸(13:00)이다. 시간표에 없으면 null. */
private fun HostConfirmationHeatmap.presetSelection(preset: Pair<String, String>?): HostConfirmationTimeSelection? {
    preset ?: return null
    val column = columns.indexOfFirst { it.id == preset.first }
    val time = preset.second.take(HH_MM_LENGTH)
    val row = rows.indexOfFirst { time >= it.startTime && (it.endTime <= it.startTime || time < it.endTime) }
    return if (column >= 0 && row >= 0) HostConfirmationTimeSelection(column, row) else null
}

/** 확정된 시각이 고른 칸의 시작 시각과 다를 때만 그 시각("HH:mm")을 돌려준다. */
private fun HostConfirmationHeatmap.presetTime(preset: Pair<String, String>?): String? {
    val selection = presetSelection(preset) ?: return null
    val time = preset?.second?.take(HH_MM_LENGTH) ?: return null
    return time.takeIf { it != rows[selection.row].startTime }
}

private const val HH_MM_LENGTH = 5

private fun String.isValidConfirmedTime(): Boolean {
    val match = Regex("""(\d{2}):(\d{2})""").matchEntire(this) ?: return false
    val (hour, minute) = match.destructured
    return hour.toInt() in 0..23 && minute.toInt() in 0..55 && minute.toInt() % 5 == 0
}

/** 서버의 날짜별 시간표를 화면용 시간표로 바꾼다. 칸이 하나도 없으면 null. */
private fun TimeCandidates.toHeatmap(): HostConfirmationHeatmap? {
    val sortedDays = days.filter { it.slots.isNotEmpty() }.sortedBy { it.date }
    if (sortedDays.isEmpty()) return null
    val slotTimes = sortedDays.flatMap { day -> day.slots.map { it.startTime to it.endTime } }
        .distinct()
        .sortedBy { it.first }
    return HostConfirmationHeatmap(
        monthLabel = formatMonthLabel(sortedDays.first().date),
        columns = sortedDays.map { HostConfirmationHeatmapColumn(id = it.date, label = formatColumnLabel(it.date)) },
        rows = slotTimes.map { (start, end) ->
            HostConfirmationHeatmapRow(
                startTime = start,
                endTime = end,
                counts = sortedDays.map { day -> day.slots.firstOrNull { it.startTime == start }?.availableCount ?: 0 }
            )
        }
    )
}

private fun formatMonthLabel(isoDate: String): String = formatIsoDate(isoDate, "yyyy년 M월")

/** "4일 (금)". 읽을 수 없는 날짜는 원래 문자열을 그대로 쓴다. */
private fun formatColumnLabel(isoDate: String): String = formatIsoDate(isoDate, "d일 (E)")

private fun formatIsoDate(isoDate: String, pattern: String): String = try {
    val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(isoDate)
    if (parsed != null) SimpleDateFormat(pattern, Locale.KOREA).format(parsed) else isoDate
} catch (e: ParseException) {
    isoDate
}
