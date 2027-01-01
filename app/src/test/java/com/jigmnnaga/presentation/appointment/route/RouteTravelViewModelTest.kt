package com.jigmnnaga.presentation.appointment.route

import com.jigmnnaga.domain.model.DepartureEstimate
import com.jigmnnaga.domain.model.MemberDepartureStatus
import com.jigmnnaga.domain.model.TravelMode
import com.jigmnnaga.domain.model.TravelOption
import com.jigmnnaga.domain.model.TravelOptions
import com.jigmnnaga.domain.model.TravelRejectReason
import com.jigmnnaga.domain.model.TravelResult
import com.jigmnnaga.domain.model.TravelStep
import com.jigmnnaga.domain.model.TravelStepType
import com.jigmnnaga.domain.model.MemberLocationSnapshot
import com.jigmnnaga.domain.repository.TravelRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RouteTravelViewModelTest {
    private val sampleOptions = TravelOptions(
        destinationName = "강남역",
        appointmentDateTime = "2026-11-20T17:00:00",
        options = listOf(
            TravelOption(
                mode = TravelMode.BUS,
                durationMinutes = 35,
                distanceMeters = 8000,
                estimatedArrivalTime = "2026-11-20T16:50:00",
                steps = listOf(
                    TravelStep(TravelStepType.WALK, 5),
                    TravelStep(TravelStepType.BUS, 24, "146"),
                    TravelStep(TravelStepType.WALK, 6)
                )
            ),
            TravelOption(
                mode = TravelMode.TAXI,
                durationMinutes = 22,
                distanceMeters = 9000,
                estimatedArrivalTime = "2026-11-20T16:37:00",
                steps = listOf(TravelStep(TravelStepType.TAXI, 22))
            )
        )
    )

    private class FakeTravel(var options: TravelResult<TravelOptions>) : TravelRepository {
        val calls = mutableListOf<String>()
        var register: TravelResult<Unit> = TravelResult.Success(Unit)
        var select: TravelResult<Unit> = TravelResult.Success(Unit)
        var depart: TravelResult<Unit> = TravelResult.Success(Unit)
        var departEstimate = DepartureEstimate(null, null)
        /** 출발 요청에 실어 보낸 현재 위치. 위치를 보내지 않았으면 (null, null). */
        val departLocations = mutableListOf<Pair<Double?, Double?>>()
        var estimated: TravelResult<TravelOptions> = options

        override suspend fun registerDepartureLocation(
            appointmentId: Long,
            name: String,
            latitude: Double,
            longitude: Double
        ): TravelResult<Unit> {
            calls += "register:$appointmentId:$name:$latitude,$longitude"
            return register
        }

        override suspend fun getTravelOptions(
            appointmentId: Long,
            latitude: Double,
            longitude: Double
        ): TravelResult<TravelOptions> {
            calls += "options:$appointmentId:$latitude,$longitude"
            return options
        }

        override suspend fun getEstimatedTime(appointmentId: Long): TravelResult<TravelOptions> {
            calls += "estimated:$appointmentId"
            return estimated
        }

        override suspend fun getLocations(appointmentId: Long): TravelResult<List<MemberLocationSnapshot>> {
            return TravelResult.Success(emptyList())
        }

        override suspend fun selectTravelMode(
            appointmentId: Long,
            mode: TravelMode,
            durationMinutes: Int
        ): TravelResult<Unit> {
            calls += "mode:$appointmentId:$mode:$durationMinutes"
            return select
        }

        override suspend fun depart(
            appointmentId: Long,
            latitude: Double?,
            longitude: Double?
        ): TravelResult<DepartureEstimate> {
            calls += "depart:$appointmentId"
            departLocations += latitude to longitude
            return when (val result = depart) {
                is TravelResult.Success -> TravelResult.Success(departEstimate)
                TravelResult.LoginRequired -> TravelResult.LoginRequired
                is TravelResult.Rejected -> result
                is TravelResult.Failure -> result
            }
        }
    }

    private val dispatcher = StandardTestDispatcher()
    private val travel = FakeTravel(TravelResult.Success(sampleOptions))
    private var now = RouteTime.parseServer("2026-11-20T16:15:00")!!
    private val home = RouteStartLocation("basic-1", RouteStartKind.BASIC, "집", null, 37.5, 127.0)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** 실제 앱처럼 경로 선택지와 이동 정보가 비어 있는 경로 선택 단계. */
    private fun vm(currentLocation: CurrentLocationProvider? = null) = RouteViewModel(
        initialState = RouteSampleData.overview.copy(options = emptyList(), moving = null).openRouteSelection(),
        appointmentId = 7L,
        travelRepository = travel,
        currentLocationProvider = currentLocation,
        nowMillis = { now },
        movingTickMillis = 30_000L
    )

    private fun RouteViewModel.pickStart(location: RouteStartLocation = home) {
        onOpenStartPicker()
        onSelectStartCandidate(location)
        onConfirmStartLocation()
        dispatcher.scheduler.runCurrent()
    }

    private fun RouteViewModel.depart(transport: RouteTransport = RouteTransport.BUS) {
        pickStart()
        onSelectTransport(transport)
        onStartMoving()
        dispatcher.scheduler.runCurrent()
    }

    @Test
    fun `출발 위치를 확정하면 서버에 등록하고 그 위치로 이동수단 후보를 불러온다`() {
        val vm = vm()
        vm.pickStart()

        assertEquals(listOf("register:7:집:37.5,127.0", "options:7:37.5,127.0"), travel.calls)
        val state = vm.uiState.value
        assertEquals(listOf(RouteTransport.BUS, RouteTransport.TAXI), state.options.map { it.transport })
        assertEquals(RouteRequestStatus.IDLE, state.optionsStatus)
        assertNull(state.selectedTransport)
        assertFalse(state.canStart())
    }

    @Test
    fun `출발 위치 등록에 실패하면 후보를 부르지 않고 실패로 표시한다`() {
        travel.register = TravelResult.Failure(retryable = true)
        val vm = vm()
        vm.pickStart()

        assertEquals(listOf("register:7:집:37.5,127.0"), travel.calls)
        assertEquals(RouteRequestStatus.FAILED, vm.uiState.value.optionsStatus)
        assertTrue(vm.uiState.value.options.isEmpty())
    }

    @Test
    fun `후보 조회에 실패하거나 후보가 없으면 실패로 표시한다`() {
        travel.options = TravelResult.Failure(retryable = false)
        val failed = vm()
        failed.pickStart()
        assertEquals(RouteRequestStatus.FAILED, failed.uiState.value.optionsStatus)

        travel.options = TravelResult.Success(TravelOptions(options = emptyList()))
        val empty = vm()
        empty.pickStart()
        assertEquals(RouteRequestStatus.FAILED, empty.uiState.value.optionsStatus)
    }

    @Test
    fun `후보를 부르는 동안에는 불러오는 중으로 표시한다`() {
        val vm = vm()
        vm.onOpenStartPicker()
        vm.onSelectStartCandidate(home)
        vm.onConfirmStartLocation()

        assertEquals(RouteRequestStatus.LOADING, vm.uiState.value.optionsStatus)
        dispatcher.scheduler.runCurrent()
        assertEquals(RouteRequestStatus.IDLE, vm.uiState.value.optionsStatus)
    }

    @Test
    fun `실패한 뒤 다시 시도하면 같은 위치로 다시 불러온다`() {
        travel.options = TravelResult.Failure(retryable = true)
        val vm = vm()
        vm.pickStart()
        travel.calls.clear()
        travel.options = TravelResult.Success(sampleOptions)

        vm.onRetryTravelOptions()
        dispatcher.scheduler.runCurrent()

        assertEquals(listOf("register:7:집:37.5,127.0", "options:7:37.5,127.0"), travel.calls)
        assertEquals(2, vm.uiState.value.options.size)
        assertEquals(RouteRequestStatus.IDLE, vm.uiState.value.optionsStatus)
    }

    @Test
    fun `이미 불러왔거나 불러오는 중이면 다시 시도해도 아무 일도 하지 않는다`() {
        val vm = vm()
        vm.pickStart()
        travel.calls.clear()

        vm.onRetryTravelOptions()
        dispatcher.scheduler.runCurrent()

        assertTrue(travel.calls.isEmpty())
    }

    @Test
    fun `위치를 고르지 않고 닫으면 서버를 부르지 않는다`() {
        val vm = vm()
        vm.onOpenStartPicker()
        vm.onConfirmStartLocation()
        vm.onCloseStartPicker()
        dispatcher.scheduler.runCurrent()

        assertTrue(travel.calls.isEmpty())
    }

    @Test
    fun `이동수단을 고르면 도착지 카드에 도착 예정과 약속 여유가 보인다`() {
        val vm = vm()
        vm.pickStart()
        vm.onSelectTransport(RouteTransport.BUS)

        val state = vm.uiState.value
        assertTrue(state.destinationEstimateTitle.startsWith("도착 예정"))
        assertTrue(state.destinationEstimateTitle.endsWith("4:50"))
        assertTrue(state.destinationEstimateNote.endsWith("10분 여유"))
        assertTrue(state.canStart())
    }

    @Test
    fun `지금 출발하기는 이동수단을 저장하고 출발을 알린 뒤 약속 이동으로 넘어간다`() {
        val vm = vm()
        vm.depart()

        assertEquals(
            listOf("register:7:집:37.5,127.0", "options:7:37.5,127.0", "mode:7:BUS:35", "depart:7"),
            travel.calls
        )
        val state = vm.uiState.value
        assertEquals(RouteStage.MOVING, state.stage)
        assertEquals(RouteRequestStatus.IDLE, state.actionStatus)
        assertEquals("나 · 버스 이동 중", state.moving?.myTitle)
        assertTrue(state.canArrive())
        val me = state.members.first { it.isMe }
        assertEquals(RouteMemberStatus.MOVING, me.status)
        assertEquals(RouteTransport.BUS, me.transport)
    }

    @Test
    fun `이미 출발한 상태라는 응답이면 출발한 것으로 보고 넘어간다`() {
        travel.depart = TravelResult.Rejected(TravelRejectReason.ALREADY_DEPARTED)
        val vm = vm()
        vm.depart()

        assertEquals(RouteStage.MOVING, vm.uiState.value.stage)
    }

    @Test
    fun `이동수단 저장에 실패하면 출발을 알리지 않고 경로 선택에 머문다`() {
        travel.select = TravelResult.Rejected(TravelRejectReason.TIME_PASSED)
        val vm = vm()
        vm.depart()

        assertFalse(travel.calls.any { it.startsWith("depart") })
        val state = vm.uiState.value
        assertEquals(RouteStage.SELECT, state.stage)
        assertEquals(RouteRequestStatus.FAILED, state.actionStatus)
        assertTrue(state.canStart())
    }

    @Test
    fun `출발 요청이 실패하면 경로 선택에 머물고 다시 누를 수 있다`() {
        travel.depart = TravelResult.Failure(retryable = true)
        val vm = vm()
        vm.depart()
        assertEquals(RouteStage.SELECT, vm.uiState.value.stage)
        assertEquals(RouteRequestStatus.FAILED, vm.uiState.value.actionStatus)

        travel.depart = TravelResult.Success(Unit)
        vm.onStartMoving()
        dispatcher.scheduler.runCurrent()

        assertEquals(RouteStage.MOVING, vm.uiState.value.stage)
    }

    @Test
    fun `출발 요청 중에는 한 번 더 눌러도 다시 보내지 않는다`() {
        val vm = vm()
        vm.pickStart()
        vm.onSelectTransport(RouteTransport.BUS)
        travel.calls.clear()

        vm.onStartMoving()
        vm.onStartMoving()
        dispatcher.scheduler.runCurrent()

        assertEquals(listOf("mode:7:BUS:35", "depart:7"), travel.calls)
    }

    /** 출발지(home: 37.5, 127.0)에서 동쪽으로 약 880m 떨어진 곳. */
    private val farFromHome = CurrentLocationProvider { RouteCoordinates(37.5, 127.01) }

    /** 출발지에서 동쪽으로 약 88m 떨어진 곳. */
    private val nearHome = CurrentLocationProvider { RouteCoordinates(37.5, 127.001) }

    private fun RouteViewModel.pressStart() {
        pickStart()
        onSelectTransport(RouteTransport.BUS)
        onStartMoving()
        dispatcher.scheduler.runCurrent()
    }

    @Test
    fun `현재 위치가 출발지에서 300m 넘게 멀면 출발하지 않고 확인 팝업을 띄운다`() {
        val vm = vm(farFromHome)
        vm.pressStart()

        val state = vm.uiState.value
        assertTrue(state.farFromStartConfirm)
        assertEquals(RouteStage.SELECT, state.stage)
        assertEquals(RouteRequestStatus.IDLE, state.actionStatus)
        assertFalse(travel.calls.any { it.startsWith("depart") || it.startsWith("mode") })
    }

    @Test
    fun `현재 위치가 출발지에서 300m 안이면 팝업 없이 바로 출발한다`() {
        val vm = vm(nearHome)
        vm.pressStart()

        val state = vm.uiState.value
        assertFalse(state.farFromStartConfirm)
        assertEquals(RouteStage.MOVING, state.stage)
        assertTrue(travel.calls.contains("depart:7"))
    }

    @Test
    fun `현재 위치를 가져오지 못하면 팝업 없이 기존처럼 출발한다`() {
        val vm = vm(CurrentLocationProvider { null })
        vm.pressStart()

        assertFalse(vm.uiState.value.farFromStartConfirm)
        assertEquals(RouteStage.MOVING, vm.uiState.value.stage)
        assertTrue(travel.calls.contains("depart:7"))
    }

    @Test
    fun `멀다는 팝업에서 현재 위치로 출발을 누르면 현재 위치를 보내고 출발한다`() {
        val vm = vm(farFromHome)
        vm.pressStart()
        vm.onDepartFromCurrent()
        dispatcher.scheduler.runCurrent()

        val state = vm.uiState.value
        assertFalse(state.farFromStartConfirm)
        assertEquals(RouteStage.MOVING, state.stage)
        assertEquals(listOf<Pair<Double?, Double?>>(37.5 to 127.01), travel.departLocations)
    }

    @Test
    fun `멀다는 팝업에서 설정한 출발지로 출발을 누르면 현재 위치 없이 출발한다`() {
        val vm = vm(farFromHome)
        vm.pressStart()
        vm.onDepartFromStart()
        dispatcher.scheduler.runCurrent()

        val state = vm.uiState.value
        assertFalse(state.farFromStartConfirm)
        assertEquals(RouteStage.MOVING, state.stage)
        assertEquals(listOf<Pair<Double?, Double?>>(null to null), travel.departLocations)
    }

    @Test
    fun `출발지에서 가까우면 팝업 없이 현재 위치를 보내고 출발한다`() {
        val vm = vm(nearHome)
        vm.pressStart()

        assertEquals(listOf<Pair<Double?, Double?>>(37.5 to 127.001), travel.departLocations)
    }

    @Test
    fun `현재 위치를 가져오지 못하면 위치 없이 출발한다`() {
        val vm = vm(CurrentLocationProvider { null })
        vm.pressStart()

        assertEquals(listOf<Pair<Double?, Double?>>(null to null), travel.departLocations)
    }

    @Test
    fun `서버가 예상 시간을 주면 전체 시간과 도착 시각을 서버 값으로 보여 준다`() {
        travel.departEstimate = DepartureEstimate(20, "2026-11-20T16:35:00")
        val vm = vm(nearHome)
        vm.pressStart()

        val moving = vm.uiState.value.moving
        assertNotNull(moving)
        assertEquals(20, moving!!.remainingMinutes)
        assertEquals(RouteTime.formatClock(RouteTime.parseServer("2026-11-20T16:35:00")!!), moving.timeSummary.endTime)
        assertTrue(moving.footnote.contains("20"))
    }

    @Test
    fun `서버가 예상 시간을 주지 않으면 선택한 이동수단의 소요 시간으로 보여 준다`() {
        travel.departEstimate = DepartureEstimate(null, null)
        val vm = vm(nearHome)
        vm.pressStart()

        assertEquals(35, vm.uiState.value.moving?.remainingMinutes)
    }

    @Test
    fun `멀다는 팝업에서 취소하면 출발하지 않고 경로 선택에 머문다`() {
        val vm = vm(farFromHome)
        vm.pressStart()
        vm.onDismissFarStart()
        dispatcher.scheduler.runCurrent()

        val state = vm.uiState.value
        assertFalse(state.farFromStartConfirm)
        assertEquals(RouteStage.SELECT, state.stage)
        assertFalse(travel.calls.any { it.startsWith("depart") })
    }

    @Test
    fun `이동수단을 고르지 않으면 출발하지 못한다`() {
        val vm = vm()
        vm.pickStart()
        travel.calls.clear()

        vm.onStartMoving()
        dispatcher.scheduler.runCurrent()

        assertTrue(travel.calls.isEmpty())
        assertEquals(RouteStage.SELECT, vm.uiState.value.stage)
    }

    @Test
    fun `이동 중에는 남은 시간을 다시 계산하고 도착 요청은 남은 시간과 관계없이 할 수 있다`() {
        val vm = vm()
        vm.depart()
        assertTrue(vm.uiState.value.canArrive())
        assertTrue(vm.uiState.value.moving!!.mySubtitle.endsWith("35분 남음"))

        now += RouteTime.minutesToMillis(10)
        dispatcher.scheduler.advanceTimeBy(30_000L)
        dispatcher.scheduler.runCurrent()
        assertTrue(vm.uiState.value.moving!!.mySubtitle.endsWith("25분 남음"))
        assertTrue(vm.uiState.value.members.first { it.isMe }.description.endsWith("25분 남음"))
        assertTrue(vm.uiState.value.canArrive())
    }

    @Test
    fun `도착했어요를 누르면 바로 도착하지 않고 승인 대기로 바뀐다`() {
        val vm = vm()
        vm.depart()
        travel.calls.clear()

        vm.onArrive()
        dispatcher.scheduler.runCurrent()

        assertTrue(travel.calls.isEmpty())
        val state = vm.uiState.value
        assertTrue(state.arrivalRequest.isPending)
        assertFalse(state.moving!!.hasArrived)
        assertFalse(state.canArrive())
    }

    @Test
    fun `승인되면 승인한 참여자가 고른 시각으로 도착 완료로 바뀐다`() {
        val vm = vm()
        vm.depart()
        vm.onArrive()

        vm.onArrivalRequestApproved(now + RouteTime.minutesToMillis(35))
        dispatcher.scheduler.runCurrent()

        val state = vm.uiState.value
        assertTrue(state.moving!!.hasArrived)
        assertEquals("나 · 도착 완료", state.moving?.myTitle)
        assertEquals(RouteArrivalRequestStatus.NONE, state.arrivalRequest.status)
        assertTrue(state.destinationEstimateTitle.startsWith("도착 완료"))
        assertTrue(state.destinationEstimateTitle.endsWith("4:50"))
        assertEquals("약속 10분 전 도착", state.destinationEstimateNote)
        assertEquals(RouteMemberStatus.ARRIVED, state.members.first { it.isMe }.status)
        assertFalse(state.canArrive())
    }

    @Test
    fun `승인 대기 중이 아니면 승인 소식은 무시한다`() {
        val vm = vm()
        vm.depart()

        vm.onArrivalRequestApproved(now)

        assertFalse(vm.uiState.value.moving!!.hasArrived)
    }

    @Test
    fun `도착한 뒤에는 남은 시간을 더 이상 다시 계산하지 않는다`() {
        val vm = vm()
        vm.depart()
        vm.onArrive()
        vm.onArrivalRequestApproved(now + RouteTime.minutesToMillis(35))
        dispatcher.scheduler.runCurrent()
        val arrived = vm.uiState.value

        now += RouteTime.minutesToMillis(5)
        dispatcher.scheduler.advanceTimeBy(120_000L)
        dispatcher.scheduler.runCurrent()

        assertEquals(arrived, vm.uiState.value)
    }

    @Test
    fun `거절되면 1분 동안 다시 요청할 수 없고 남은 초가 줄어든다`() {
        val vm = vm()
        vm.depart()
        vm.onArrive()

        vm.onArrivalRequestRejected()
        assertEquals(60, vm.uiState.value.arrivalRequest.retryRemainingSeconds)
        assertFalse(vm.uiState.value.canArrive())

        now += 8_000L
        dispatcher.scheduler.advanceTimeBy(1_000L)
        dispatcher.scheduler.runCurrent()
        assertEquals(52, vm.uiState.value.arrivalRequest.retryRemainingSeconds)
        assertFalse(vm.uiState.value.canArrive())

        now += 52_000L
        dispatcher.scheduler.advanceTimeBy(1_000L)
        dispatcher.scheduler.runCurrent()
        assertEquals(RouteArrivalRequestStatus.NONE, vm.uiState.value.arrivalRequest.status)
        assertTrue(vm.uiState.value.canArrive())
    }

    @Test
    fun `직접 취소하면 기다리지 않고 바로 다시 요청할 수 있다`() {
        val vm = vm()
        vm.depart()
        vm.onArrive()

        vm.onCancelArrivalRequest()

        assertEquals(RouteArrivalRequestStatus.NONE, vm.uiState.value.arrivalRequest.status)
        assertTrue(vm.uiState.value.canArrive())
        vm.onArrive()
        assertTrue(vm.uiState.value.arrivalRequest.isPending)
    }

    @Test
    fun `출발 위치를 바꾸면 이전에 고른 이동수단은 지우고 새 위치로 다시 불러온다`() {
        val vm = vm()
        vm.pickStart()
        vm.onSelectTransport(RouteTransport.TAXI)
        travel.calls.clear()

        vm.onOpenStartPicker()
        vm.onSelectStartCandidate(
            RouteStartLocation("search-9", RouteStartKind.SEARCH, "학교", null, 37.6, 127.1)
        )
        vm.onConfirmStartLocation()

        assertNull(vm.uiState.value.selectedTransport)
        assertTrue(vm.uiState.value.options.isEmpty())
        dispatcher.scheduler.runCurrent()
        assertEquals(listOf("register:7:학교:37.6,127.1", "options:7:37.6,127.1"), travel.calls)
        assertEquals("학교", vm.uiState.value.startLocation?.name)
    }

    /** 약속 날짜가 [meetingDate]인 경로 선택 단계. */
    private fun vmOn(meetingDate: String?) = RouteViewModel(
        initialState = RouteSampleData.overview
            .copy(options = emptyList(), moving = null, meetingDate = meetingDate)
            .openRouteSelection(),
        appointmentId = 7L,
        travelRepository = travel,
        nowMillis = { now },
        movingTickMillis = 30_000L
    )

    private fun RouteViewModel.chooseRoute() {
        pickStart()
        onSelectTransport(RouteTransport.BUS)
        dispatcher.scheduler.runCurrent()
    }

    @Test
    fun `약속 당일이 아니면 경로를 골라도 출발할 수 없고 서버에 출발을 알리지 않는다`() {
        val vm = vmOn(RouteTime.dayOf(now + 6 * 24 * 60 * 60_000L))

        vm.chooseRoute()
        assertFalse(vm.uiState.value.departureOpen)
        assertFalse(vm.uiState.value.canStart())

        vm.onStartMoving()
        dispatcher.scheduler.runCurrent()

        assertEquals(RouteStage.SELECT, vm.uiState.value.stage)
        assertTrue(travel.calls.none { it.startsWith("depart") })
    }

    @Test
    fun `약속 당일이면 경로를 고른 뒤 출발할 수 있다`() {
        val vm = vmOn(RouteTime.dayOf(now))

        vm.chooseRoute()
        assertTrue(vm.uiState.value.departureOpen)
        assertTrue(vm.uiState.value.canStart())

        vm.onStartMoving()
        dispatcher.scheduler.runCurrent()

        assertEquals(RouteStage.MOVING, vm.uiState.value.stage)
        assertTrue(travel.calls.contains("depart:7"))
    }

    @Test
    fun `약속 날짜를 모르면 출발을 막지 않는다`() {
        val vm = vmOn(null)

        vm.chooseRoute()

        assertTrue(vm.uiState.value.departureOpen)
        assertTrue(vm.uiState.value.canStart())
    }

    @Test
    fun `자정이 지나 약속 당일이 되면 경로 선택 화면에 들어올 때 다시 확인해 출발할 수 있다`() {
        now = RouteTime.parseServer("2026-11-19T23:50:00")!!
        val vm = vmOn("2026-11-20")
        assertFalse(vm.uiState.value.departureOpen)

        now = RouteTime.parseServer("2026-11-20T00:10:00")!!
        vm.onMyCardClick()

        assertTrue(vm.uiState.value.departureOpen)
    }

    @Test
    fun `약속이 이미 지난 날이면 출발할 수 없다`() {
        val vm = vmOn("2026-11-19")

        assertFalse(vm.uiState.value.departureOpen)
    }

    // ---- 출발 후 다시 들어온 경우의 상태 복원 ----

    /** 이미 출발했거나 도착한 뒤 약속방에 다시 들어온 화면. 경로와 이동 정보는 비어 있다. */
    private fun restoreVm(
        status: MemberDepartureStatus,
        planned: RouteTransport? = RouteTransport.BUS,
        arrivedAt: String? = null,
        settle: Boolean = true,
        departedAt: String? = null
    ) = RouteViewModel(
        initialState = RouteSampleData.overview.copy(
            options = emptyList(),
            moving = null,
            myDepartureStatus = status,
            myPlannedTransport = planned,
            myArrivedAt = arrivedAt,
            myDepartedAt = departedAt
        ),
        appointmentId = 7L,
        travelRepository = travel,
        nowMillis = { now },
        movingTickMillis = 30_000L
    ).also { if (settle) dispatcher.scheduler.runCurrent() }

    @Test
    fun `이미 출발했으면 출발 위치를 다시 등록하지 않고 내 이동수단 경로로 이동 중 화면을 연다`() {
        val vm = restoreVm(MemberDepartureStatus.DEPARTED, RouteTransport.BUS)

        assertEquals(listOf("estimated:7"), travel.calls)
        val state = vm.uiState.value
        assertEquals(RouteStage.MOVING, state.stage)
        assertEquals(RouteTransport.BUS, state.selectedTransport)
        assertEquals(RouteTransport.BUS, state.moving?.myTransport)
        assertEquals(RouteRequestStatus.IDLE, state.restoreStatus)
        val me = state.members.single { it.isMe }
        assertEquals(RouteMemberStatus.MOVING, me.status)
        assertEquals(RouteTransport.BUS, me.transport)
    }

    @Test
    fun `이동수단을 모르면 받은 첫 경로로 이동 중 화면을 연다`() {
        val vm = restoreVm(MemberDepartureStatus.DEPARTED, planned = null)

        assertEquals(RouteStage.MOVING, vm.uiState.value.stage)
        assertEquals(RouteTransport.BUS, vm.uiState.value.moving?.myTransport)
    }

    @Test
    fun `이미 도착했으면 도착 완료 화면을 연다`() {
        val vm = restoreVm(MemberDepartureStatus.ARRIVED, arrivedAt = "2026-11-20T16:10:00")

        val state = vm.uiState.value
        assertEquals(RouteStage.MOVING, state.stage)
        assertEquals(true, state.moving?.hasArrived)
        assertEquals(RouteMemberStatus.ARRIVED, state.members.single { it.isMe }.status)
        assertTrue(state.destinationEstimateTitle.startsWith("도착 완료"))
    }

    @Test
    fun `서버가 알려 준 출발 시각이 있으면 그 시각부터 남은 시간을 이어서 계산한다`() {
        // 지금 16:15, 버스 35분, 16:00에 출발했으면 15분이 지나 20분이 남는다.
        val vm = restoreVm(MemberDepartureStatus.DEPARTED, RouteTransport.BUS, departedAt = "2026-11-20T16:00:00")

        assertEquals(20, vm.uiState.value.moving?.remainingMinutes)
    }

    @Test
    fun `서버가 출발 시각을 알려 주지 않으면 지금을 기준으로 남은 시간을 계산한다`() {
        val vm = restoreVm(MemberDepartureStatus.DEPARTED, RouteTransport.BUS)

        assertEquals(35, vm.uiState.value.moving?.remainingMinutes)
    }

    @Test
    fun `서버가 알려 준 출발 시각이 지금보다 뒤이면 지금을 기준으로 남은 시간을 계산한다`() {
        val vm = restoreVm(MemberDepartureStatus.DEPARTED, RouteTransport.BUS, departedAt = "2026-11-20T16:30:00")

        assertEquals(35, vm.uiState.value.moving?.remainingMinutes)
    }

    @Test
    fun `출발 전이면 복원하지 않고 서버도 부르지 않는다`() {
        val vm = restoreVm(MemberDepartureStatus.BEFORE_DEPARTURE)

        assertTrue(travel.calls.isEmpty())
        assertEquals(RouteStage.OVERVIEW, vm.uiState.value.stage)
        assertEquals(RouteRequestStatus.IDLE, vm.uiState.value.restoreStatus)
    }

    @Test
    fun `경로 조회에 실패하면 경로 선택 화면 대신 내 카드에 안내를 보여 준다`() {
        travel.estimated = TravelResult.Failure(retryable = true)
        val vm = restoreVm(MemberDepartureStatus.DEPARTED)

        val state = vm.uiState.value
        assertEquals(RouteStage.OVERVIEW, state.stage)
        assertEquals(RouteRequestStatus.FAILED, state.restoreStatus)
        val me = state.members.single { it.isMe }
        assertEquals(RouteMemberStatus.MOVING, me.status)
        assertEquals(RouteTravelLabels().restoreFailed, me.description)
    }

    @Test
    fun `내가 고른 이동수단의 경로가 없으면 다른 수단으로 바꾸지 않고 실패로 둔다`() {
        val vm = restoreVm(MemberDepartureStatus.DEPARTED, RouteTransport.SUBWAY)

        assertEquals(RouteRequestStatus.FAILED, vm.uiState.value.restoreStatus)
        assertEquals(RouteStage.OVERVIEW, vm.uiState.value.stage)
    }

    @Test
    fun `복원에 실패한 뒤 내 카드를 누르면 경로 선택 대신 다시 시도하고 성공하면 이동 중이 된다`() {
        travel.estimated = TravelResult.Failure(retryable = true)
        val vm = restoreVm(MemberDepartureStatus.DEPARTED)

        travel.estimated = TravelResult.Success(sampleOptions)
        vm.onMyCardClick()
        assertEquals(RouteStage.OVERVIEW, vm.uiState.value.stage)
        dispatcher.scheduler.runCurrent()

        assertEquals(listOf("estimated:7", "estimated:7"), travel.calls)
        assertEquals(RouteStage.MOVING, vm.uiState.value.stage)
    }

    @Test
    fun `이미 출발한 상태에서 복원 중에 내 카드를 눌러도 경로 선택 화면이 열리지 않는다`() {
        val vm = restoreVm(MemberDepartureStatus.DEPARTED, settle = false)
        assertEquals(RouteRequestStatus.LOADING, vm.uiState.value.restoreStatus)

        vm.onMyCardClick()
        dispatcher.scheduler.runCurrent()

        assertEquals(listOf("estimated:7"), travel.calls)
        assertEquals(RouteStage.MOVING, vm.uiState.value.stage)
    }


    @Test
    fun `고른 경로 후보의 소요 시간으로 이동수단을 저장한다`() {
        val walk = TravelStep(TravelStepType.WALK, 5)
        fun bus(duration: Int) = TravelOption(
            mode = TravelMode.BUS,
            durationMinutes = duration,
            distanceMeters = 8000,
            estimatedArrivalTime = "2026-11-20T16:50:00",
            steps = listOf(walk, TravelStep(TravelStepType.BUS, duration - 10, "146"), walk)
        )
        travel.options = TravelResult.Success(sampleOptions.copy(options = listOf(bus(42), bus(35), bus(38))))
        val vm = vm()
        vm.pickStart()

        vm.onSelectCandidate(RouteTransport.BUS, 1)
        val row = vm.uiState.value.options.single { it.transport == RouteTransport.BUS }
        assertEquals(listOf(35, 38, 42), row.candidates.map { it.durationMinutes })
        assertEquals(38, vm.uiState.value.selectedOption?.durationMinutes)

        vm.onStartMoving()
        dispatcher.scheduler.runCurrent()
        assertTrue(travel.calls.contains("mode:7:BUS:38"))
    }
}
