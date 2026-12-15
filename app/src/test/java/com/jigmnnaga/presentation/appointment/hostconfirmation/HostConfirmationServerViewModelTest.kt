package com.jigmnnaga.presentation.appointment.hostconfirmation

import com.jigmnnaga.domain.model.AppointmentLocation
import com.jigmnnaga.domain.model.ConfirmDetailPlace
import com.jigmnnaga.domain.model.ConfirmationRejectReason
import com.jigmnnaga.domain.model.ConfirmationResult
import com.jigmnnaga.domain.model.LocationVote
import com.jigmnnaga.domain.model.MySchedule
import com.jigmnnaga.domain.model.PlaceSearchPage
import com.jigmnnaga.domain.model.PlaceSearchResult
import com.jigmnnaga.domain.model.PlaceSearchType
import com.jigmnnaga.domain.model.ScheduleResult
import com.jigmnnaga.domain.model.ScheduleStatus
import com.jigmnnaga.domain.model.ScheduleSubmission
import com.jigmnnaga.domain.model.SearchedPlace
import com.jigmnnaga.domain.model.HeatmapDay
import com.jigmnnaga.domain.model.HeatmapSlot
import com.jigmnnaga.domain.model.TimeCandidate
import com.jigmnnaga.domain.model.TimeCandidates
import com.jigmnnaga.domain.repository.ConfirmationRepository
import com.jigmnnaga.domain.repository.PlaceSearchRepository
import com.jigmnnaga.domain.repository.ScheduleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HostConfirmationServerViewModelTest {

    private class FakeConfirmation : ConfirmationRepository {
        var timeResult: ConfirmationResult<TimeCandidates> = ConfirmationResult.Success(
            TimeCandidates(
                totalMemberCount = 4,
                candidates = listOf(
                    TimeCandidate("2026-11-20", "19:00", "21:00", 3),
                    TimeCandidate("2026-11-21", "18:00", "20:00", 2)
                ),
                days = listOf(
                    HeatmapDay(
                        "2026-11-20",
                        listOf(HeatmapSlot("19:00", "20:00", 3), HeatmapSlot("20:00", "21:00", 3))
                    ),
                    HeatmapDay("2026-11-21", listOf(HeatmapSlot("18:00", "19:00", 2)))
                )
            )
        )
        var dateResult: ConfirmationResult<Unit> = ConfirmationResult.Success(Unit)
        var locationResult: ConfirmationResult<Unit> = ConfirmationResult.Success(Unit)
        var finalResult: ConfirmationResult<Unit> = ConfirmationResult.Success(Unit)
        val finalCalls = mutableListOf<Long>()
        var timeCalls = 0
        val dateCalls = mutableListOf<Triple<Long, String, String>>()
        val locationCalls = mutableListOf<Triple<Long, Long, ConfirmDetailPlace?>>()

        override suspend fun getTimeCandidates(appointmentId: Long): ConfirmationResult<TimeCandidates> {
            timeCalls++
            return timeResult
        }

        override suspend fun confirmDateTime(appointmentId: Long, date: String, time: String):
            ConfirmationResult<Unit> {
            dateCalls += Triple(appointmentId, date, time)
            return dateResult
        }

        override suspend fun confirmLocation(
            appointmentId: Long,
            locationId: Long,
            detailPlace: ConfirmDetailPlace?
        ): ConfirmationResult<Unit> {
            locationCalls += Triple(appointmentId, locationId, detailPlace)
            return locationResult
        }

        override suspend fun confirmAppointment(appointmentId: Long): ConfirmationResult<Unit> {
            finalCalls += appointmentId
            return finalResult
        }
    }

    private class FakeSearch : PlaceSearchRepository {
        var result: PlaceSearchResult<PlaceSearchPage> = PlaceSearchResult.Success(PlaceSearchPage(emptyList(), true))
        val queries = mutableListOf<Pair<String, PlaceSearchType>>()
        val origins = mutableListOf<Pair<Double?, Double?>>()

        override suspend fun search(
            query: String,
            type: PlaceSearchType,
            page: Int,
            size: Int,
            latitude: Double?,
            longitude: Double?
        ): PlaceSearchResult<PlaceSearchPage> {
            queries += query to type
            origins += latitude to longitude
            return result
        }
    }

    private class FakeSchedule(private val status: ScheduleResult<ScheduleStatus>) : ScheduleRepository {
        override suspend fun getMySchedule(appointmentId: Long): ScheduleResult<MySchedule> =
            throw UnsupportedOperationException()

        override suspend fun getScheduleStatus(appointmentId: Long): ScheduleResult<ScheduleStatus> = status

        override suspend fun submitSchedule(
            appointmentId: Long,
            submission: ScheduleSubmission
        ): ScheduleResult<Unit> = throw UnsupportedOperationException()
    }

    private val dispatcher = StandardTestDispatcher()
    private val confirmation = FakeConfirmation()
    private val search = FakeSearch()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val locations = listOf(
        AppointmentLocation(10L, "강남역", "서울 강남구", "2호선, 신분당선", 37.49, 127.02),
        AppointmentLocation(11L, "잠실역", "서울 송파구", "2호선", 37.51, 127.10)
    )

    private var confirmedCount = 0

    /** 날짜·시간과 장소(강남역)가 이미 확정된 약속. */
    private fun presetVm(
        presetDetailPlace: ConfirmDetailPlace? = null,
        scheduleRepository: ScheduleRepository? = null
    ) = HostConfirmationViewModel(
        initialState = HostConfirmationUiState(
            appointmentTitle = "저녁 약속",
            dateTime = HostConfirmationCard(value = "11월 20일 금요일 · 오후 7:00"),
            detailLocation = HostConfirmationCard(
                value = presetDetailPlace?.let { "강남역 · ${it.placeName}" }
            )
        ),
        appointmentId = 7L,
        candidateLocations = locations,
        confirmationRepository = confirmation,
        placeSearchRepository = search,
        scheduleRepository = scheduleRepository,
        searchDebounceMillis = 300L,
        onConfirmed = { confirmedCount++ },
        presetDateTime = "2026-11-20" to "19:00",
        presetLocationId = 10L,
        presetDetailPlace = presetDetailPlace
    )

    /** 아무것도 확정되지 않은 약속. */
    private fun vm(isHost: Boolean = true) = HostConfirmationViewModel(
        initialState = HostConfirmationUiState(appointmentTitle = "저녁 약속"),
        isHost = isHost,
        appointmentId = 7L,
        candidateLocations = locations,
        confirmationRepository = confirmation,
        placeSearchRepository = search,
        searchDebounceMillis = 300L,
        onConfirmed = { confirmedCount++ }
    )

    private fun TestScope.settle() {
        advanceTimeBy(301)
        runCurrent()
    }

    private fun searchResult() = PlaceSearchResult.Success(
        PlaceSearchPage(
            listOf(
                SearchedPlace("k1", "스터디카페", null, "강남대로 390", null, 37.4979, 127.0276),
                SearchedPlace("k2", "좌표 없는 곳", null, null, null, null, null)
            ),
            isEnd = true
        )
    )

    @Test
    fun `후보 장소는 처음부터 선택지로 보이고 시간 후보는 불러오면 채워진다`() = runTest(dispatcher) {
        val vm = vm()
        assertEquals(listOf("10", "11"), vm.uiState.value.placeChoices.map { it.id })
        assertEquals("2호선, 신분당선 · 서울 강남구", vm.uiState.value.placeChoices[0].supportingText)
        assertEquals(2, vm.uiState.value.place.candidateCount)

        vm.loadTimeCandidates()
        runCurrent()

        val map = vm.uiState.value.heatmap!!
        assertEquals(listOf("2026-11-20", "2026-11-21"), map.columns.map { it.id })
        assertEquals(listOf("20일 (금)", "21일 (토)"), map.columns.map { it.label })
        assertEquals("2026년 11월", map.monthLabel)
        assertEquals(listOf("18:00", "19:00", "20:00"), map.rows.map { it.startTime })
        // 시간표에 없는 칸은 0명이다.
        assertEquals(listOf(0, 2), map.rows[0].counts)
        assertEquals(listOf(3, 0), map.rows[1].counts)
    }

    @Test
    fun `방장이 아니면 시간 후보를 불러오지 않는다`() = runTest(dispatcher) {
        vm(isHost = false).loadTimeCandidates()
        runCurrent()
        assertEquals(0, confirmation.timeCalls)
    }

    @Test
    fun `시간 후보를 불러올 때 로그인이 필요하면 알림을 보내고 로그인 뒤 다시 불러온다`() = runTest(dispatcher) {
        confirmation.timeResult = ConfirmationResult.LoginRequired
        val vm = vm()
        vm.loadTimeCandidates()
        runCurrent()
        assertEquals(HostConfirmationNotice.LOGIN_REQUIRED, vm.notice.value)

        confirmation.timeResult = ConfirmationResult.Success(
            TimeCandidates(
                2,
                listOf(TimeCandidate("2026-11-20", "19:00", "21:00", 2)),
                listOf(HeatmapDay("2026-11-20", listOf(HeatmapSlot("19:00", "20:00", 2))))
            )
        )
        vm.clearNotice()
        vm.loadTimeCandidates()
        runCurrent()
        assertEquals(1, vm.uiState.value.heatmap!!.rows.size)
    }

    @Test
    fun `날짜·시간만 저장하면 날짜·시간만 서버에 보내고 요약으로 돌아와 카드가 확정됨이 된다`() = runTest(dispatcher) {
        val vm = vm()
        vm.loadTimeCandidates()
        runCurrent()
        vm.onEditDateTime()
        vm.onSelectTimeCell(0, 1)

        vm.onSave()
        assertTrue(vm.uiState.value.isBusy)
        runCurrent()

        assertEquals(listOf(Triple(7L, "2026-11-20", "19:00")), confirmation.dateCalls)
        assertTrue(confirmation.locationCalls.isEmpty())
        val ui = vm.uiState.value
        assertEquals(HostConfirmationStep.REVIEW, ui.step)
        assertFalse(ui.isBusy)
        assertEquals("11월 20일 금요일 · 오후 7:00", ui.dateTime.value)
        assertFalse(ui.place.confirmed)
        assertEquals(1, confirmedCount)
    }

    @Test
    fun `5분 단위로 고른 확정 시각을 HH_mm으로 서버에 보내고 카드에 반영한다`() = runTest(dispatcher) {
        val vm = vm()
        vm.loadTimeCandidates()
        runCurrent()
        vm.onEditDateTime()
        vm.onSelectTimeCell(0, 1)
        vm.onChangeConfirmedTime("19:15")
        assertEquals("19:15", vm.uiState.value.confirmedTime)

        vm.onSave()
        runCurrent()

        assertEquals(listOf(Triple(7L, "2026-11-20", "19:15")), confirmation.dateCalls)
        assertEquals("11월 20일 금요일 · 오후 7:15", vm.uiState.value.dateTime.value)
    }

    @Test
    fun `5분 단위가 아니거나 고른 칸이 없으면 확정 시각을 바꾸지 않고 칸을 다시 고르면 기본값으로 돌아간다`() = runTest(dispatcher) {
        val vm = vm()
        vm.loadTimeCandidates()
        runCurrent()
        vm.onEditDateTime()

        vm.onChangeConfirmedTime("19:15")
        assertNull(vm.uiState.value.confirmedTime)

        vm.onSelectTimeCell(0, 1)
        vm.onChangeConfirmedTime("19:07")
        vm.onChangeConfirmedTime("25:00")
        vm.onChangeConfirmedTime("19:15:00")
        assertNull(vm.uiState.value.confirmedTime)

        vm.onChangeConfirmedTime("19:20")
        vm.onSelectTimeCell(0, 0)
        assertNull(vm.uiState.value.confirmedTime)
    }

    @Test
    fun `장소만 저장하면 장소만 서버에 보내고 날짜·시간은 보내지 않는다`() = runTest(dispatcher) {
        val vm = vm()
        vm.onEditPlace()
        vm.onSelectPlace("10")

        vm.onSave()
        runCurrent()

        assertEquals(listOf(Triple(7L, 10L, null)), confirmation.locationCalls)
        assertTrue(confirmation.dateCalls.isEmpty())
        val ui = vm.uiState.value
        assertEquals(HostConfirmationStep.REVIEW, ui.step)
        assertEquals("강남역", ui.place.value)
        assertFalse(ui.dateTime.confirmed)
    }

    @Test
    fun `장소를 확정하기 전에는 세부 장소를 정할 수 없다`() = runTest(dispatcher) {
        val vm = vm()

        vm.onOpenDetailLocation()

        assertEquals(HostConfirmationStep.REVIEW, vm.uiState.value.step)
        assertEquals(HostConfirmationNotice.PLACE_REQUIRED, vm.notice.value)
        assertTrue(confirmation.locationCalls.isEmpty())
    }

    @Test
    fun `장소를 확정한 뒤 고른 세부 위치는 확정된 장소와 함께 저장된다`() = runTest(dispatcher) {
        search.result = searchResult()
        val vm = presetVm()

        vm.onOpenDetailLocation()
        vm.onDetailSearchQueryChange("스터디")
        settle()

        assertEquals(listOf("스터디" to PlaceSearchType.PLACE), search.queries)
        assertEquals(listOf("k1"), vm.uiState.value.detailLocationChoices.map { it.id })

        vm.onSelectDetailLocation("k1")
        vm.onSave()
        runCurrent()

        assertEquals(
            listOf(Triple(7L, 10L, ConfirmDetailPlace("스터디카페", "강남대로 390", 37.4979, 127.0276))),
            confirmation.locationCalls
        )
        val ui = vm.uiState.value
        assertEquals(HostConfirmationStep.REVIEW, ui.step)
        assertEquals("강남역 · 스터디카페", ui.detailLocation.value)
    }

    @Test
    fun `세부 위치를 검색할 때 고른 후보 장소의 좌표를 기준으로 보낸다`() = runTest(dispatcher) {
        val vm = presetVm()

        vm.onOpenDetailLocation()
        vm.onDetailSearchQueryChange("스터디")
        settle()

        assertEquals(listOf<Pair<Double?, Double?>>(37.49 to 127.02), search.origins)
    }

    @Test
    fun `장소를 새로 확정한 뒤에는 그 후보 장소의 좌표로 검색한다`() = runTest(dispatcher) {
        val vm = vm()

        vm.onEditPlace()
        vm.onSelectPlace("11")
        vm.onSave()
        runCurrent()
        vm.onOpenDetailLocation()
        vm.onDetailSearchQueryChange("스터디")
        settle()

        assertEquals(listOf<Pair<Double?, Double?>>(37.51 to 127.10), search.origins)
    }

    @Test
    fun `후보 장소에 좌표가 없으면 좌표 없이 검색한다`() = runTest(dispatcher) {
        val noCoordinates = HostConfirmationViewModel(
            initialState = HostConfirmationUiState(appointmentTitle = "저녁 약속"),
            appointmentId = 7L,
            candidateLocations = listOf(AppointmentLocation(10L, "강남역", "서울 강남구", "2호선", null, null)),
            confirmationRepository = confirmation,
            placeSearchRepository = search,
            searchDebounceMillis = 300L,
            presetDateTime = "2026-11-20" to "19:00",
            presetLocationId = 10L
        )

        noCoordinates.onOpenDetailLocation()
        noCoordinates.onDetailSearchQueryChange("스터디")
        settle()

        assertEquals(listOf<Pair<Double?, Double?>>(null to null), search.origins)
    }

    @Test
    fun `세부 위치를 나중에 선택하면 서버에 보내지 않고 요약으로 돌아온다`() = runTest(dispatcher) {
        val vm = presetVm()
        vm.onOpenDetailLocation()

        vm.onChooseDetailLater()

        assertTrue(confirmation.locationCalls.isEmpty())
        assertEquals(HostConfirmationStep.REVIEW, vm.uiState.value.step)
        assertFalse(vm.uiState.value.detailLocation.confirmed)
    }

    @Test
    fun `세부 위치 검색어를 지우면 검색하지 않고 결과를 비운다`() = runTest(dispatcher) {
        val vm = vm()
        vm.onDetailSearchQueryChange("스터디")
        vm.onDetailSearchQueryChange("")
        settle()
        assertTrue(search.queries.isEmpty())
        assertTrue(vm.uiState.value.detailLocationChoices.isEmpty())
        assertEquals("", vm.uiState.value.detailSearchQuery)
    }

    @Test
    fun `같은 장소를 다시 저장하면 이미 정한 세부 위치를 유지해서 보낸다`() = runTest(dispatcher) {
        val kept = ConfirmDetailPlace("카공카페", "서울 강남구 1", 37.5, 127.0)
        val vm = presetVm(presetDetailPlace = kept)
        vm.onEditPlace()
        vm.onStartEditing()
        vm.onSelectPlace("10")

        vm.onSave()
        runCurrent()

        assertEquals(listOf(Triple(7L, 10L, kept)), confirmation.locationCalls)
        assertEquals("강남역 · 카공카페", vm.uiState.value.detailLocation.value)
    }

    @Test
    fun `다른 장소로 바꾸면 세부 위치는 비우고 카드도 미확정으로 돌아간다`() = runTest(dispatcher) {
        val kept = ConfirmDetailPlace("카공카페", "서울 강남구 1", 37.5, 127.0)
        val vm = presetVm(presetDetailPlace = kept)
        vm.onEditPlace()
        vm.onStartEditing()
        vm.onSelectPlace("11")

        vm.onSave()
        runCurrent()

        assertEquals(listOf(Triple(7L, 11L, null)), confirmation.locationCalls)
        val ui = vm.uiState.value
        assertEquals("잠실역", ui.place.value)
        assertFalse(ui.detailLocation.confirmed)
    }

    @Test
    fun `이미 확정된 날짜·시간과 장소는 처음부터 선택된 상태로 보인다`() = runTest(dispatcher) {
        val vm = presetVm()
        vm.loadTimeCandidates()
        runCurrent()
        vm.onEditDateTime()

        val state = vm.uiState.value
        assertEquals("강남역", state.place.value)
        assertTrue(state.placeChoices.first { it.id == "10" }.selected)
        assertEquals(HostConfirmationTimeSelection(0, 1), state.timeSelection)
        assertFalse(state.isEditing)
        assertFalse(state.canSave)
    }

    @Test
    fun `확정된 항목은 변경을 누르기 전에는 고칠 수 없고 변경하면 선택이 비워져 저장할 수 없다`() = runTest(dispatcher) {
        val vm = presetVm()
        vm.loadTimeCandidates()
        runCurrent()
        vm.onEditDateTime()

        vm.onSelectTimeCell(1, 0)
        assertEquals(HostConfirmationTimeSelection(0, 1), vm.uiState.value.timeSelection)

        vm.onStartEditing()
        assertTrue(vm.uiState.value.isEditing)
        assertEquals(null, vm.uiState.value.timeSelection)
        assertFalse(vm.uiState.value.canSave)

        vm.onSelectTimeCell(1, 0)
        assertTrue(vm.uiState.value.canSave)
    }

    @Test
    fun `변경하다가 돌아갔다 다시 열면 확정된 값이 선택된 채로 보인다`() = runTest(dispatcher) {
        val vm = presetVm()
        vm.loadTimeCandidates()
        runCurrent()
        vm.onEditPlace()
        vm.onStartEditing()
        vm.onSelectPlace("11")
        vm.onBack()

        vm.onEditPlace()

        val ui = vm.uiState.value
        assertFalse(ui.isEditing)
        assertEquals(listOf("10"), ui.placeChoices.filter { it.selected }.map { it.id })
    }

    @Test
    fun `확정된 세부 장소는 선택된 카드로 보이고 변경하면 검색 결과와 선택이 비워진다`() = runTest(dispatcher) {
        val kept = ConfirmDetailPlace("카공카페", "서울 강남구 1", 37.5, 127.0)
        val vm = presetVm(presetDetailPlace = kept)
        vm.onOpenDetailLocation()

        var ui = vm.uiState.value
        assertFalse(ui.isEditing)
        assertEquals("카공카페", ui.detailSearchQuery)
        assertEquals(listOf("카공카페"), ui.detailLocationChoices.filter { it.selected }.map { it.title })

        vm.onStartEditing()
        ui = vm.uiState.value
        assertEquals("", ui.detailSearchQuery)
        assertTrue(ui.detailLocationChoices.isEmpty())
        assertFalse(ui.canSave)
    }

    @Test
    fun `저장이 실패하면 선택 화면에 남고 안내하며 약속방에 알리지 않는다`() = runTest(dispatcher) {
        confirmation.dateResult = ConfirmationResult.Failure(retryable = true)
        val vm = vm()
        vm.loadTimeCandidates()
        runCurrent()
        vm.onEditDateTime()
        vm.onSelectTimeCell(0, 1)

        vm.onSave()
        runCurrent()

        assertEquals(HostConfirmationNotice.FAILURE_RETRYABLE, vm.notice.value)
        assertEquals(HostConfirmationStep.DATE_TIME, vm.uiState.value.step)
        assertTrue(vm.uiState.value.canSave)
        assertFalse(vm.uiState.value.dateTime.confirmed)
        assertEquals(0, confirmedCount)
    }

    @Test
    fun `서버 결과별로 안내를 나눈다`() = runTest(dispatcher) {
        val expected = listOf(
            ConfirmationResult.LoginRequired to HostConfirmationNotice.LOGIN_REQUIRED,
            ConfirmationResult.NotHost to HostConfirmationNotice.NOT_HOST,
            ConfirmationResult.Rejected(ConfirmationRejectReason.APPOINTMENT_CANCELED) to
                HostConfirmationNotice.APPOINTMENT_CANCELED,
            ConfirmationResult.Rejected(ConfirmationRejectReason.INVALID_DATE) to
                HostConfirmationNotice.INVALID_SELECTION,
            ConfirmationResult.Rejected(ConfirmationRejectReason.INVALID_LOCATION) to
                HostConfirmationNotice.INVALID_SELECTION,
            ConfirmationResult.Failure(retryable = false) to HostConfirmationNotice.FAILURE
        )
        for ((result, notice) in expected) {
            confirmation.locationResult = result
            val vm = vm()
            vm.onEditPlace()
            vm.onSelectPlace("10")
            vm.onSave()
            runCurrent()
            assertEquals(notice, vm.notice.value)
        }
    }

    @Test
    fun `처리 중에는 저장을 다시 보내지 않는다`() = runTest(dispatcher) {
        val vm = vm()
        vm.onEditPlace()
        vm.onSelectPlace("10")

        vm.onSave()
        vm.onSave()
        runCurrent()

        assertEquals(1, confirmation.locationCalls.size)
    }

    private fun allConfirmedVm() = presetVm(
        presetDetailPlace = ConfirmDetailPlace(placeName = "스터디카페", address = null, latitude = 37.5, longitude = 127.0)
    )

    @Test
    fun `세 항목이 모두 확정되면 최종 확정을 서버에 보내고 완료 화면을 보여 주며 약속방에 알린다`() = runTest(dispatcher) {
        val vm = allConfirmedVm()
        assertTrue(vm.uiState.value.canFinalConfirm)

        vm.onFinalConfirm()
        runCurrent()

        assertEquals(listOf(7L), confirmation.finalCalls)
        assertTrue(vm.uiState.value.isCompleted)
        assertFalse(vm.uiState.value.isBusy)
        assertNull(vm.notice.value)
        assertEquals(1, confirmedCount)
    }

    @Test
    fun `항목이 하나라도 미확정이면 최종 확정을 서버에 보내지 않는다`() = runTest(dispatcher) {
        val vm = presetVm()

        vm.onFinalConfirm()
        runCurrent()

        assertTrue(confirmation.finalCalls.isEmpty())
        assertFalse(vm.uiState.value.isCompleted)
    }

    @Test
    fun `최종 확정이 실패하면 요약 화면에 남고 결과별로 안내한다`() = runTest(dispatcher) {
        val expected = listOf(
            ConfirmationResult.LoginRequired to HostConfirmationNotice.LOGIN_REQUIRED,
            ConfirmationResult.NotHost to HostConfirmationNotice.NOT_HOST,
            ConfirmationResult.Rejected(ConfirmationRejectReason.APPOINTMENT_CANCELED) to
                HostConfirmationNotice.APPOINTMENT_CANCELED,
            ConfirmationResult.Rejected(ConfirmationRejectReason.INCOMPLETE) to
                HostConfirmationNotice.CONFIRMATION_INCOMPLETE,
            ConfirmationResult.Rejected(ConfirmationRejectReason.TIME_PASSED) to HostConfirmationNotice.TIME_PASSED,
            ConfirmationResult.Rejected(ConfirmationRejectReason.ALREADY_CONFIRMED) to
                HostConfirmationNotice.ALREADY_CONFIRMED,
            ConfirmationResult.Failure(retryable = true) to HostConfirmationNotice.FAILURE_RETRYABLE,
            ConfirmationResult.Failure(retryable = false) to HostConfirmationNotice.FAILURE
        )
        for ((result, notice) in expected) {
            confirmation.finalResult = result
            val vm = allConfirmedVm()

            vm.onFinalConfirm()
            runCurrent()

            assertEquals(notice, vm.notice.value)
            assertFalse(vm.uiState.value.isCompleted)
            assertFalse(vm.uiState.value.isBusy)
        }
    }

    @Test
    fun `이미 확정된 약속이라는 답이 오면 약속방이 최신 정보를 다시 받도록 알린다`() = runTest(dispatcher) {
        confirmation.finalResult = ConfirmationResult.Rejected(ConfirmationRejectReason.ALREADY_CONFIRMED)
        val vm = allConfirmedVm()

        vm.onFinalConfirm()
        runCurrent()

        assertEquals(1, confirmedCount)
    }

    @Test
    fun `최종 확정 처리 중에는 다시 보내지 않는다`() = runTest(dispatcher) {
        val vm = allConfirmedVm()

        vm.onFinalConfirm()
        vm.onFinalConfirm()
        runCurrent()

        assertEquals(1, confirmation.finalCalls.size)
    }

    @Test
    fun `응답 현황을 불러오면 카드 문구와 장소 후보의 선택 인원이 채워진다`() = runTest(dispatcher) {
        val status = ScheduleStatus(
            totalCount = 3,
            submittedCount = 2,
            members = emptyList(),
            locationVotes = listOf(
                LocationVote(10L, "강남역", null, null, 2, true, emptyList()),
                LocationVote(11L, "잠실역", null, null, 0, false, emptyList())
            )
        )
        val vm = presetVm(scheduleRepository = FakeSchedule(ScheduleResult.Success(status)))

        vm.loadScheduleStatus()
        runCurrent()

        val ui = vm.uiState.value
        assertEquals(2, ui.dateTime.votedCount)
        assertEquals(3, ui.dateTime.totalCount)
        assertEquals(2, ui.place.votedCount)
        assertEquals(3, ui.place.totalCount)
        assertEquals(listOf(2, 0), ui.placeChoices.map { it.voteCount })
        assertEquals(listOf(3, 3), ui.placeChoices.map { it.totalCount })
    }

    @Test
    fun `응답 현황을 불러오지 못해도 확정 화면은 그대로 쓸 수 있다`() = runTest(dispatcher) {
        val vm = presetVm(scheduleRepository = FakeSchedule(ScheduleResult.Failure(retryable = true)))

        vm.loadScheduleStatus()
        runCurrent()

        assertNull(vm.uiState.value.dateTime.votedCount)
        assertNull(vm.notice.value)
    }
}
