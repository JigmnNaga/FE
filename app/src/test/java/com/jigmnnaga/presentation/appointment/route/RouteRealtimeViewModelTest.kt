package com.jigmnnaga.presentation.appointment.route

import com.jigmnnaga.domain.model.LocationShareEnd
import com.jigmnnaga.domain.model.LocationShareEndReason
import com.jigmnnaga.domain.model.LocationShareError
import com.jigmnnaga.domain.model.MemberArrival
import com.jigmnnaga.domain.model.MemberDeparture
import com.jigmnnaga.domain.model.MemberDepartureStatus
import com.jigmnnaga.domain.model.MemberEtaUpdate
import com.jigmnnaga.domain.model.DepartureEstimate
import com.jigmnnaga.domain.model.MemberLocationSnapshot
import com.jigmnnaga.domain.model.MemberLocationUpdate
import com.jigmnnaga.domain.model.TravelMode
import com.jigmnnaga.domain.model.TravelOptions
import com.jigmnnaga.domain.model.TravelResult
import com.jigmnnaga.domain.repository.LocationRealtime
import com.jigmnnaga.domain.repository.TravelRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RouteRealtimeViewModelTest {

    private class FakeRealtime : LocationRealtime {
        private val connected = MutableStateFlow(false)
        override val isConnected: Flow<Boolean> = connected
        fun setConnected(value: Boolean) { connected.value = value }
        var connects = 0
        var disconnects = 0
        val locations = MutableSharedFlow<MemberLocationUpdate>(extraBufferCapacity = 16)
        val etas = MutableSharedFlow<MemberEtaUpdate>(extraBufferCapacity = 16)
        val arrivals = MutableSharedFlow<MemberArrival>(extraBufferCapacity = 16)
        val departures = MutableSharedFlow<MemberDeparture>(extraBufferCapacity = 16)
        val ends = MutableSharedFlow<LocationShareEnd>(extraBufferCapacity = 16)
        val errors = MutableSharedFlow<LocationShareError>(extraBufferCapacity = 16)
        val sent = mutableListOf<Triple<Long, Double, Double>>()

        override fun connect() { connects++ }
        override fun disconnect() { disconnects++ }
        override fun locations(appointmentId: Long) = locations
        override fun etas(appointmentId: Long) = etas
        override fun arrivals(appointmentId: Long) = arrivals
        override fun departures(appointmentId: Long) = departures
        override fun sharingEnds(appointmentId: Long) = ends
        override fun errors() = errors
        override fun sendLocation(appointmentId: Long, latitude: Double, longitude: Double): Boolean {
            sent += Triple(appointmentId, latitude, longitude)
            return true
        }
    }

    private class FakeTravel(
        var locations: TravelResult<List<MemberLocationSnapshot>> = TravelResult.Success(emptyList()),
        /** 값이 있으면 입장 시 위치 조회가 이 신호를 받을 때까지 기다린다. */
        var gate: CompletableDeferred<Unit>? = null
    ) : TravelRepository {
        /** 위치 조회를 부른 횟수. */
        var locationCalls = 0

        override suspend fun registerDepartureLocation(
            appointmentId: Long, name: String, latitude: Double, longitude: Double
        ): TravelResult<Unit> = TravelResult.Success(Unit)

        override suspend fun getTravelOptions(
            appointmentId: Long, latitude: Double, longitude: Double
        ): TravelResult<TravelOptions> = TravelResult.Success(TravelOptions())

        override suspend fun getEstimatedTime(appointmentId: Long): TravelResult<TravelOptions> =
            TravelResult.Success(TravelOptions())

        override suspend fun getLocations(appointmentId: Long): TravelResult<List<MemberLocationSnapshot>> {
            locationCalls++
            gate?.await()
            return locations
        }

        override suspend fun selectTravelMode(
            appointmentId: Long, mode: TravelMode, durationMinutes: Int
        ): TravelResult<Unit> = TravelResult.Success(Unit)

        override suspend fun depart(
            appointmentId: Long, latitude: Double?, longitude: Double?
        ): TravelResult<DepartureEstimate> = TravelResult.Success(DepartureEstimate(null, null))
    }

    private val dispatcher = StandardTestDispatcher()
    private val realtime = FakeRealtime()
    private val myPositions = MutableSharedFlow<RouteCoordinates>(extraBufferCapacity = 16)
    private var now = RouteTime.parseServer("2026-11-20T16:15:00")!!

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun vm(
        state: RouteUiState = RouteSampleData.selecting.selectTransport(RouteTransport.BUS),
        travel: FakeTravel = FakeTravel(),
        onRefresh: () -> Unit = {}
    ) =
        RouteViewModel(
            initialState = state,
            appointmentId = 7L,
            travelRepository = travel,
            nowMillis = { now },
            locationRealtime = realtime,
            locationUpdates = { myPositions },
            locationSendIntervalMillis = 5_000L,
            onRefreshAppointment = onRefresh
        ).also { dispatcher.scheduler.runCurrent() }

    private fun RouteViewModel.depart() {
        onStartMoving()
        dispatcher.scheduler.runCurrent()
    }

    private fun RouteViewModel.clear() {
        RouteViewModel::class.java.getDeclaredMethod("onCleared").apply { isAccessible = true }.invoke(this)
    }

    private fun RouteViewModel.friend(id: String) = uiState.value.members.first { it.id == id }

    private fun location(memberId: Long, status: MemberDepartureStatus) =
        MemberLocationUpdate(memberId, 37.5, 127.0, status, "2026-11-20T16:15:00")

    @Test
    fun `화면이 만들어지면 연결하고 정리하면 연결을 끊는다`() {
        val vm = vm()
        assertEquals(1, realtime.connects)
        assertEquals(0, realtime.disconnects)

        vm.clear()

        assertEquals(1, realtime.disconnects)
    }

    @Test
    fun `친구가 출발했다는 위치를 받으면 이동수단과 함께 이동 중으로 바꾼다`() {
        val state = RouteSampleData.overview.let { overview ->
            overview.copy(
                members = overview.members.map {
                    if (it.id == "2") it.copy(plannedTransport = RouteTransport.SUBWAY) else it
                }
            )
        }
        val vm = vm(state)

        realtime.locations.tryEmit(location(2L, MemberDepartureStatus.DEPARTED))
        dispatcher.scheduler.runCurrent()

        val friend = vm.friend("2")
        assertEquals(RouteMemberStatus.MOVING, friend.status)
        assertNull(friend.statusLabel)
        assertEquals("지하철로 이동 중", friend.description)
        assertEquals(RouteTransport.SUBWAY, friend.transport)
        assertEquals(37.5, friend.latitude!!, 0.0)
        assertEquals(127.0, friend.longitude!!, 0.0)
        // 다른 친구는 그대로다.
        assertEquals(RouteMemberStatus.NOT_STARTED, vm.friend("3").status)
    }

    @Test
    fun `이동수단을 모르는 친구는 이동 중이라고만 보여 준다`() {
        val vm = vm(RouteSampleData.overview)

        realtime.locations.tryEmit(location(3L, MemberDepartureStatus.DEPARTED))
        dispatcher.scheduler.runCurrent()

        assertEquals("이동 중", vm.friend("3").description)
        assertNull(vm.friend("3").transport)
    }

    @Test
    fun `출발 전 상태와 모르는 상태의 위치는 상태를 바꾸지 않고 위치만 담는다`() {
        val vm = vm(RouteSampleData.overview)

        realtime.locations.tryEmit(location(2L, MemberDepartureStatus.BEFORE_DEPARTURE))
        realtime.locations.tryEmit(location(3L, MemberDepartureStatus.UNKNOWN))
        dispatcher.scheduler.runCurrent()

        assertEquals(RouteMemberStatus.NOT_STARTED, vm.friend("2").status)
        assertEquals(37.5, vm.friend("2").latitude!!, 0.0)
        assertEquals(RouteMemberStatus.NOT_STARTED, vm.friend("3").status)
    }

    @Test
    fun `친구의 도착 소식을 받으면 도착 완료로 바꾸고 이후 위치가 와도 되돌리지 않는다`() {
        val vm = vm(RouteSampleData.overview)

        realtime.arrivals.tryEmit(MemberArrival(2L, "2026-11-20T16:50:00"))
        realtime.locations.tryEmit(location(2L, MemberDepartureStatus.DEPARTED))
        dispatcher.scheduler.runCurrent()

        val friend = vm.friend("2")
        assertEquals(RouteMemberStatus.ARRIVED, friend.status)
        assertEquals("도착 완료", friend.description)
        assertNull(friend.statusLabel)
    }

    @Test
    fun `내 위치와 출발 전 친구의 도착 예정 소식은 친구 카드를 바꾸지 않는다`() {
        val vm = vm(RouteSampleData.overview)
        val before = vm.uiState.value.members

        realtime.locations.tryEmit(location(1L, MemberDepartureStatus.DEPARTED))
        realtime.etas.tryEmit(MemberEtaUpdate(2L, "2026-11-20T16:50:00", 30))
        dispatcher.scheduler.runCurrent()

        assertEquals(before, vm.uiState.value.members)
    }

    @Test
    fun `이동 중인 친구의 도착 예정 소식을 받으면 남은 분을 담고 문구에 붙인다`() {
        val state = RouteSampleData.overview.let { overview ->
            overview.copy(
                members = overview.members.map {
                    if (it.id == "2") it.copy(plannedTransport = RouteTransport.SUBWAY) else it
                }
            )
        }
        val vm = vm(state)

        realtime.locations.tryEmit(location(2L, MemberDepartureStatus.DEPARTED))
        realtime.etas.tryEmit(MemberEtaUpdate(2L, "2026-11-20T16:50:00", 12))
        dispatcher.scheduler.runCurrent()

        val friend = vm.friend("2")
        assertEquals(12, friend.remainingMinutes)
        assertEquals("지하철로 이동 중 · 12분 남음", friend.description)
        // 다른 친구는 그대로다.
        assertNull(vm.friend("3").remainingMinutes)
    }

    @Test
    fun `남은 분을 받은 뒤 위치가 와도 남은 분 문구를 지우지 않는다`() {
        val vm = vm(RouteSampleData.overview)

        realtime.locations.tryEmit(location(3L, MemberDepartureStatus.DEPARTED))
        realtime.etas.tryEmit(MemberEtaUpdate(3L, "2026-11-20T16:50:00", 41))
        realtime.locations.tryEmit(location(3L, MemberDepartureStatus.DEPARTED))
        dispatcher.scheduler.runCurrent()

        assertEquals(41, vm.friend("3").remainingMinutes)
        assertEquals("이동 중 · 41분 남음", vm.friend("3").description)
    }

    @Test
    fun `친구가 도착하면 남은 분을 지우고 이후 도착 예정 소식은 무시한다`() {
        val vm = vm(RouteSampleData.overview)

        realtime.locations.tryEmit(location(2L, MemberDepartureStatus.DEPARTED))
        realtime.etas.tryEmit(MemberEtaUpdate(2L, "2026-11-20T16:50:00", 3))
        realtime.arrivals.tryEmit(MemberArrival(2L, "2026-11-20T16:50:00"))
        realtime.etas.tryEmit(MemberEtaUpdate(2L, "2026-11-20T16:50:00", 2))
        dispatcher.scheduler.runCurrent()

        val friend = vm.friend("2")
        assertEquals(RouteMemberStatus.ARRIVED, friend.status)
        assertNull(friend.remainingMinutes)
        assertEquals("도착 완료", friend.description)
    }

    @Test
    fun `출발하면 내 위치를 최소 간격으로 서버에 보낸다`() {
        val vm = vm()
        vm.depart()
        assertEquals(RouteStage.MOVING, vm.uiState.value.stage)

        myPositions.tryEmit(RouteCoordinates(37.1, 127.1))
        dispatcher.scheduler.runCurrent()
        now += 1_000L
        myPositions.tryEmit(RouteCoordinates(37.2, 127.2))
        dispatcher.scheduler.runCurrent()
        now += 4_000L
        myPositions.tryEmit(RouteCoordinates(37.3, 127.3))
        dispatcher.scheduler.runCurrent()

        assertEquals(listOf(Triple(7L, 37.1, 127.1), Triple(7L, 37.3, 127.3)), realtime.sent)
    }

    @Test
    fun `출발하기 전에는 내 위치를 보내지 않는다`() {
        vm()

        myPositions.tryEmit(RouteCoordinates(37.1, 127.1))
        dispatcher.scheduler.runCurrent()

        assertTrue(realtime.sent.isEmpty())
    }

    @Test
    fun `서버가 내 위치 공유를 거절하면 더 보내지 않고 너무 자주 보냈다는 오류는 무시한다`() {
        val vm = vm()
        vm.depart()

        realtime.errors.tryEmit(LocationShareError.TOO_FREQUENT)
        realtime.errors.tryEmit(LocationShareError.NOT_DEPARTED)
        dispatcher.scheduler.runCurrent()
        myPositions.tryEmit(RouteCoordinates(37.1, 127.1))
        dispatcher.scheduler.runCurrent()
        assertEquals(1, realtime.sent.size)

        realtime.errors.tryEmit(LocationShareError.SHARING_STOPPED)
        dispatcher.scheduler.runCurrent()
        now += 10_000L
        myPositions.tryEmit(RouteCoordinates(37.2, 127.2))
        dispatcher.scheduler.runCurrent()
        assertEquals(1, realtime.sent.size)
    }

    @Test
    fun `내 위치 공유 종료 소식을 받으면 더 보내지 않지만 친구의 종료는 상관없다`() {
        val vm = vm()
        vm.depart()

        realtime.ends.tryEmit(LocationShareEnd(2L, LocationShareEndReason.USER_REQUEST))
        dispatcher.scheduler.runCurrent()
        myPositions.tryEmit(RouteCoordinates(37.1, 127.1))
        dispatcher.scheduler.runCurrent()
        assertEquals(1, realtime.sent.size)

        realtime.ends.tryEmit(LocationShareEnd(1L, LocationShareEndReason.USER_REQUEST))
        dispatcher.scheduler.runCurrent()
        now += 10_000L
        myPositions.tryEmit(RouteCoordinates(37.2, 127.2))
        dispatcher.scheduler.runCurrent()
        assertEquals(1, realtime.sent.size)
    }

    @Test
    fun `서버가 내 도착을 알려 오면 도착 완료로 바꾸고 위치 전송을 멈춘다`() {
        val vm = vm()
        vm.depart()
        assertEquals(false, vm.uiState.value.moving?.hasArrived)

        now = RouteTime.parseServer("2026-11-20T16:50:00")!!
        realtime.arrivals.tryEmit(MemberArrival(1L, "2026-11-20T16:50:00"))
        dispatcher.scheduler.runCurrent()

        val state = vm.uiState.value
        assertEquals(true, state.moving?.hasArrived)
        assertEquals(RouteMemberStatus.ARRIVED, state.members.first { it.isMe }.status)
        assertEquals("도착 완료 오후 4:50", state.destinationEstimateTitle)

        myPositions.tryEmit(RouteCoordinates(37.1, 127.1))
        dispatcher.scheduler.runCurrent()
        assertTrue(realtime.sent.isEmpty())
    }

    @Test
    fun `내 도착 예정 시각이 다시 계산되어 오면 남은 시간과 도착지 카드를 그 시각으로 맞춘다`() {
        val vm = vm()
        vm.depart()

        realtime.etas.tryEmit(MemberEtaUpdate(1L, "2026-11-20T16:40:00", 25, "2026-11-20T16:15:00"))
        dispatcher.scheduler.runCurrent()

        val state = vm.uiState.value
        assertEquals("25분 남음", state.moving?.timeSummary?.endNote)
        assertEquals("오후 4:40", state.moving?.timeSummary?.endTime)
        assertEquals("도착 예정 오후 4:40", state.destinationEstimateTitle)
        assertEquals("오후 4:40 도착 · 25분 남음", state.members.first { it.isMe }.description)
    }

    @Test
    fun `이동 중이 아닐 때 받은 내 도착 예정 소식은 무시한다`() {
        val vm = vm(RouteSampleData.overview)
        val before = vm.uiState.value

        realtime.etas.tryEmit(MemberEtaUpdate(1L, "2026-11-20T16:40:00", 25))
        dispatcher.scheduler.runCurrent()

        assertEquals(before, vm.uiState.value)
    }

    /** 처음에는 권한이 없어 바로 끝나는 위치 흐름을, 이후에는 [myPositions]를 돌려 주는 뷰모델. */
    private fun vmWithoutPermissionAtFirst(): Pair<RouteViewModel, () -> Int> {
        var calls = 0
        val vm = RouteViewModel(
            initialState = RouteSampleData.selecting.selectTransport(RouteTransport.BUS),
            appointmentId = 7L,
            travelRepository = FakeTravel(),
            nowMillis = { now },
            locationRealtime = realtime,
            locationUpdates = { calls++; if (calls == 1) emptyFlow() else myPositions },
            locationSendIntervalMillis = 5_000L
        ).also { dispatcher.scheduler.runCurrent() }
        return vm to { calls }
    }

    @Test
    fun `권한이 없다고 확인되면 이동 중에 권한 없음 화면을 보여 준다`() {
        val (vm, _) = vmWithoutPermissionAtFirst()
        vm.depart()

        assertFalse(vm.uiState.value.needsLocationPermission)
        vm.onLocationPermissionChecked(false)

        assertTrue(vm.uiState.value.needsLocationPermission)
    }

    @Test
    fun `권한이 없어 시작되지 못한 위치 전송은 권한을 허용하고 돌아오면 다시 시작한다`() {
        val (vm, calls) = vmWithoutPermissionAtFirst()
        vm.depart()
        vm.onLocationPermissionChecked(false)
        assertEquals(1, calls())

        vm.onLocationPermissionChecked(true)
        dispatcher.scheduler.runCurrent()
        assertFalse(vm.uiState.value.needsLocationPermission)
        assertEquals(2, calls())

        myPositions.tryEmit(RouteCoordinates(37.1, 127.1))
        dispatcher.scheduler.runCurrent()
        assertEquals(listOf(Triple(7L, 37.1, 127.1)), realtime.sent)
    }

    @Test
    fun `위치 전송이 이어지는 중이면 권한을 다시 확인해도 전송을 새로 시작하지 않는다`() {
        var calls = 0
        val vm = RouteViewModel(
            initialState = RouteSampleData.selecting.selectTransport(RouteTransport.BUS),
            appointmentId = 7L,
            travelRepository = FakeTravel(),
            nowMillis = { now },
            locationRealtime = realtime,
            locationUpdates = { calls++; myPositions },
            locationSendIntervalMillis = 5_000L
        ).also { dispatcher.scheduler.runCurrent() }
        vm.depart()

        vm.onLocationPermissionChecked(true)
        vm.onLocationPermissionChecked(true)
        dispatcher.scheduler.runCurrent()

        assertEquals(1, calls)
    }

    @Test
    fun `도착한 뒤에는 권한이 없어도 권한 없음 화면을 보여 주지 않고 전송도 다시 시작하지 않는다`() {
        val (vm, calls) = vmWithoutPermissionAtFirst()
        vm.depart()
        now = RouteTime.parseServer("2026-11-20T16:50:00")!!
        realtime.arrivals.tryEmit(MemberArrival(1L, "2026-11-20T16:50:00"))
        dispatcher.scheduler.runCurrent()
        assertEquals(true, vm.uiState.value.moving?.hasArrived)

        vm.onLocationPermissionChecked(false)
        assertFalse(vm.uiState.value.needsLocationPermission)

        vm.onLocationPermissionChecked(true)
        dispatcher.scheduler.runCurrent()
        assertEquals(1, calls())
    }

    @Test
    fun `출발하기 전에는 권한이 없어도 권한 없음 화면을 보여 주지 않는다`() {
        val vm = vm()

        vm.onLocationPermissionChecked(false)

        assertFalse(vm.uiState.value.needsLocationPermission)
        assertFalse(vm.uiState.value.locationPermissionGranted)
    }


    @Test
    fun `친구의 출발 소식을 받으면 위치를 기다리지 않고 이동수단과 함께 이동 중으로 바꾼다`() {
        val state = RouteSampleData.overview.let { overview ->
            overview.copy(
                members = overview.members.map {
                    if (it.id == "2") it.copy(plannedTransport = RouteTransport.SUBWAY) else it
                }
            )
        }
        val vm = vm(state)

        realtime.departures.tryEmit(MemberDeparture(2L, "2026-11-20T16:10:00"))
        dispatcher.scheduler.runCurrent()

        val friend = vm.friend("2")
        assertEquals(RouteMemberStatus.MOVING, friend.status)
        assertNull(friend.statusLabel)
        assertEquals("지하철로 이동 중", friend.description)
        assertEquals(RouteTransport.SUBWAY, friend.transport)
        assertNull(friend.latitude)
        assertEquals(RouteMemberStatus.NOT_STARTED, vm.friend("3").status)
    }

    @Test
    fun `이미 도착한 친구의 출발 소식은 상태를 되돌리지 않는다`() {
        val vm = vm(RouteSampleData.overview)

        realtime.arrivals.tryEmit(MemberArrival(2L, "2026-11-20T16:50:00"))
        realtime.departures.tryEmit(MemberDeparture(2L, "2026-11-20T16:10:00"))
        dispatcher.scheduler.runCurrent()

        assertEquals(RouteMemberStatus.ARRIVED, vm.friend("2").status)
    }

    @Test
    fun `내 출발 소식은 친구 카드를 바꾸지 않는다`() {
        val vm = vm(RouteSampleData.overview)
        val before = vm.uiState.value.members

        realtime.departures.tryEmit(MemberDeparture(1L, "2026-11-20T16:10:00"))
        dispatcher.scheduler.runCurrent()

        assertEquals(before, vm.uiState.value.members)
    }

    @Test
    fun `약속 정보가 바뀌면 제목과 장소는 새 값으로 바꾸고 실시간으로 받은 친구 상태는 지킨다`() {
        val vm = vm(RouteSampleData.overview)
        realtime.arrivals.tryEmit(MemberArrival(2L, "2026-11-20T16:50:00"))
        dispatcher.scheduler.runCurrent()

        val latest = RouteSampleData.overview.copy(
            appointmentTitle = "기말고사 카공 모임",
            destinationName = "홍대입구역",
            meetingTimeLabel = "오후 6:00"
        )
        vm.onAppointmentInfoChanged(latest)

        val state = vm.uiState.value
        assertEquals("기말고사 카공 모임", state.appointmentTitle)
        assertEquals("홍대입구역", state.destinationName)
        assertEquals("오후 6:00", state.meetingTimeLabel)
        assertEquals(RouteMemberStatus.ARRIVED, vm.friend("2").status)
    }

    @Test
    fun `약속 정보가 바뀌어도 내 단계와 내 카드는 그대로다`() {
        val vm = vm()
        val before = vm.uiState.value

        vm.onAppointmentInfoChanged(RouteSampleData.overview.copy(destinationName = "홍대입구역"))

        val state = vm.uiState.value
        assertEquals(before.stage, state.stage)
        assertEquals(before.selectedTransport, state.selectedTransport)
        assertEquals(before.members.first { it.isMe }, state.members.first { it.isMe })
        assertEquals("홍대입구역", state.destinationName)
    }

    @Test
    fun `새로 받은 약속 상세에서 친구가 더 앞선 상태이면 그 상태를 따른다`() {
        val vm = vm(RouteSampleData.overview)
        val moved = RouteSampleData.overview.members.map {
            if (it.id == "3") it.copy(status = RouteMemberStatus.MOVING, statusLabel = null, description = "이동 중") else it
        }

        vm.onAppointmentInfoChanged(RouteSampleData.overview.copy(members = moved))

        assertEquals(RouteMemberStatus.MOVING, vm.friend("3").status)
        assertEquals("이동 중", vm.friend("3").description)
    }

    private fun snapshot(
        memberId: Long,
        latitude: Double = 36.0,
        longitude: Double = 126.0,
        eta: MemberEtaUpdate? = null
    ) = MemberLocationSnapshot(
        MemberLocationUpdate(memberId, latitude, longitude, MemberDepartureStatus.DEPARTED, "2026-11-20T16:14:00"),
        eta
    )

    @Test
    fun `입장 시 받은 친구 위치는 이동 중으로 바꾸고 좌표를 담는다`() {
        val vm = vm(
            RouteSampleData.overview,
            FakeTravel(TravelResult.Success(listOf(snapshot(2L))))
        )

        val friend = vm.friend("2")
        assertEquals(RouteMemberStatus.MOVING, friend.status)
        assertEquals(36.0, friend.latitude!!, 0.0)
        assertEquals(126.0, friend.longitude!!, 0.0)
        assertEquals(RouteMemberStatus.NOT_STARTED, vm.friend("3").status)
    }

    @Test
    fun `입장 시 받은 내 위치는 내 좌표가 없을 때만 담는다`() {
        val vm = vm(
            RouteSampleData.overview,
            FakeTravel(TravelResult.Success(listOf(snapshot(1L, 36.5, 126.5))))
        )

        val me = vm.uiState.value.members.first { it.isMe }
        assertEquals(36.5, me.latitude!!, 0.0)
        assertEquals(126.5, me.longitude!!, 0.0)
    }

    @Test
    fun `입장 시 받은 위치가 늦게 와도 실시간으로 먼저 받은 위치를 덮어쓰지 않는다`() {
        val gate = CompletableDeferred<Unit>()
        val vm = vm(
            RouteSampleData.overview,
            FakeTravel(TravelResult.Success(listOf(snapshot(2L, 36.0, 126.0))), gate)
        )

        realtime.locations.tryEmit(location(2L, MemberDepartureStatus.DEPARTED))
        dispatcher.scheduler.runCurrent()
        gate.complete(Unit)
        dispatcher.scheduler.runCurrent()

        assertEquals(37.5, vm.friend("2").latitude!!, 0.0)
        assertEquals(127.0, vm.friend("2").longitude!!, 0.0)
    }

    @Test
    fun `입장 시 위치를 받지 못해도 화면은 그대로 두고 실시간 소식은 계속 받는다`() {
        val vm = vm(
            RouteSampleData.overview,
            FakeTravel(TravelResult.Failure(retryable = true))
        )
        val before = vm.uiState.value.members

        assertEquals(before, vm.uiState.value.members)

        realtime.locations.tryEmit(location(2L, MemberDepartureStatus.DEPARTED))
        dispatcher.scheduler.runCurrent()

        assertEquals(RouteMemberStatus.MOVING, vm.friend("2").status)
    }

    @Test
    fun `입장 시 받은 친구의 도착 예정은 남은 분만 담고 이동수단은 바꾸지 않는다`() {
        val eta = MemberEtaUpdate(2L, "2026-11-20T16:50:00", 35, "2026-11-20T16:15:00", 0, false)
        val vm = vm(
            RouteSampleData.overview,
            FakeTravel(TravelResult.Success(listOf(snapshot(2L, eta = eta))))
        )

        assertEquals(35, vm.friend("2").remainingMinutes)
        assertEquals("이동 중 · 35분 남음", vm.friend("2").description)
        assertNull(vm.friend("2").transport)
    }

    // ---- 약속 종료로 위치 공유 종료 ----

    @Test
    fun `약속이 종료됐다는 소식을 받으면 마커를 내리고 남은 분을 지우며 안내를 한 번만 띄운다`() {
        val vm = vm(RouteSampleData.overview)
        realtime.locations.tryEmit(location(2L, MemberDepartureStatus.DEPARTED))
        realtime.locations.tryEmit(location(3L, MemberDepartureStatus.DEPARTED))
        realtime.etas.tryEmit(MemberEtaUpdate(2L, "2026-11-20T16:50:00", 30))
        dispatcher.scheduler.runCurrent()
        assertEquals("이동 중 · 30분 남음", vm.friend("2").description)

        realtime.ends.tryEmit(LocationShareEnd(2L, LocationShareEndReason.APPOINTMENT_ENDED))
        dispatcher.scheduler.runCurrent()

        val friend = vm.friend("2")
        assertNull(friend.latitude)
        assertNull(friend.remainingMinutes)
        assertEquals("이동 중", friend.description)
        assertEquals(RouteMemberStatus.MOVING, friend.status)
        assertTrue(vm.uiState.value.locationSharingEnded)
        assertTrue(vm.uiState.value.locationSharingEndedNotice)

        vm.onLocationSharingEndedNoticeShown()
        realtime.ends.tryEmit(LocationShareEnd(3L, LocationShareEndReason.APPOINTMENT_ENDED))
        dispatcher.scheduler.runCurrent()

        assertNull(vm.friend("3").latitude)
        assertFalse(vm.uiState.value.locationSharingEndedNotice)
    }

    @Test
    fun `약속이 취소돼 내 위치 공유가 끝나면 더 보내지 않고 내 마커를 지운다`() {
        val vm = vm()
        vm.depart()
        myPositions.tryEmit(RouteCoordinates(37.1, 127.1))
        dispatcher.scheduler.runCurrent()
        assertEquals(1, realtime.sent.size)

        realtime.ends.tryEmit(LocationShareEnd(1L, LocationShareEndReason.APPOINTMENT_CANCELED))
        dispatcher.scheduler.runCurrent()
        now += 10_000L
        myPositions.tryEmit(RouteCoordinates(37.2, 127.2))
        dispatcher.scheduler.runCurrent()

        assertEquals(1, realtime.sent.size)
        assertNull(vm.friend("1").latitude)
        assertTrue(vm.uiState.value.locationSharingEnded)
    }

    @Test
    fun `서버가 위치 공유가 종료됐다고 거절하면 더 보내지 않고 내 마커를 지우며 안내를 한 번만 띄운다`() {
        val vm = vm()
        vm.depart()
        myPositions.tryEmit(RouteCoordinates(37.1, 127.1))
        dispatcher.scheduler.runCurrent()
        assertEquals(37.1, vm.friend("1").latitude!!, 0.0)

        realtime.errors.tryEmit(LocationShareError.SHARING_ENDED)
        dispatcher.scheduler.runCurrent()
        assertNull(vm.friend("1").latitude)
        assertTrue(vm.uiState.value.locationSharingEnded)
        assertTrue(vm.uiState.value.locationSharingEndedNotice)

        vm.onLocationSharingEndedNoticeShown()
        realtime.errors.tryEmit(LocationShareError.SHARING_ENDED)
        now += 10_000L
        myPositions.tryEmit(RouteCoordinates(37.2, 127.2))
        dispatcher.scheduler.runCurrent()

        assertEquals(1, realtime.sent.size)
        assertFalse(vm.uiState.value.locationSharingEndedNotice)
    }

    @Test
    fun `위치 공유가 종료된 뒤에 오는 친구의 위치와 도착 예정은 무시한다`() {
        val vm = vm(RouteSampleData.overview)
        realtime.ends.tryEmit(LocationShareEnd(2L, LocationShareEndReason.APPOINTMENT_ENDED))
        dispatcher.scheduler.runCurrent()

        realtime.locations.tryEmit(location(3L, MemberDepartureStatus.DEPARTED))
        realtime.etas.tryEmit(MemberEtaUpdate(3L, "2026-11-20T16:50:00", 20))
        dispatcher.scheduler.runCurrent()

        assertEquals(RouteMemberStatus.NOT_STARTED, vm.friend("3").status)
        assertNull(vm.friend("3").latitude)
        assertNull(vm.friend("3").remainingMinutes)
    }

    @Test
    fun `이미 위치 공유가 종료된 약속은 안내만 띄우고 위치를 받거나 보내지 않으며 권한 없음 화면도 보여 주지 않는다`() {
        val ended = RouteSampleData.selecting.selectTransport(RouteTransport.BUS).copy(locationSharingEnded = true)
        val vm = vm(ended)
        assertTrue(vm.uiState.value.locationSharingEndedNotice)

        vm.depart()
        vm.onLocationPermissionChecked(false)
        myPositions.tryEmit(RouteCoordinates(37.1, 127.1))
        realtime.locations.tryEmit(location(2L, MemberDepartureStatus.DEPARTED))
        dispatcher.scheduler.runCurrent()

        assertTrue(realtime.sent.isEmpty())
        assertNull(vm.friend("2").latitude)
        assertFalse(vm.uiState.value.needsLocationPermission)
    }

    @Test
    fun `이동 중에 위치 공유가 종료되면 도착 버튼을 막고 종료 상태로 보여 준다`() {
        val vm = vm()
        vm.depart()
        assertFalse(vm.uiState.value.showsSharingEnded)

        realtime.ends.tryEmit(LocationShareEnd(1L, LocationShareEndReason.APPOINTMENT_ENDED))
        dispatcher.scheduler.runCurrent()

        val state = vm.uiState.value
        assertTrue(state.showsSharingEnded)
        assertFalse(state.canArrive())
    }

    @Test
    fun `이미 도착했다면 위치 공유가 종료돼도 종료 상태로 바꾸지 않는다`() {
        val vm = vm()
        vm.depart()
        realtime.arrivals.tryEmit(MemberArrival(1L, "2026-11-20T16:50:00"))
        dispatcher.scheduler.runCurrent()

        realtime.ends.tryEmit(LocationShareEnd(2L, LocationShareEndReason.APPOINTMENT_ENDED))
        dispatcher.scheduler.runCurrent()

        assertFalse(vm.uiState.value.showsSharingEnded)
        assertEquals(true, vm.uiState.value.moving?.hasArrived)
    }

    // ---- 위치 공유 꺼짐 ----

    @Test
    fun `친구가 위치 공유를 직접 끄면 지도의 마커만 지우고 이동 중 상태는 그대로 둔다`() {
        val vm = vm(RouteSampleData.overview)
        realtime.locations.tryEmit(location(2L, MemberDepartureStatus.DEPARTED))
        dispatcher.scheduler.runCurrent()
        assertEquals(37.5, vm.friend("2").latitude!!, 0.0)

        realtime.ends.tryEmit(LocationShareEnd(2L, LocationShareEndReason.USER_REQUEST))
        dispatcher.scheduler.runCurrent()

        assertNull(vm.friend("2").latitude)
        assertNull(vm.friend("2").longitude)
        assertEquals(RouteMemberStatus.MOVING, vm.friend("2").status)
        assertFalse(vm.uiState.value.locationSharingDisabledNotice)
    }

    @Test
    fun `친구가 설정에서 위치 공유를 끄면 마커를 지우되 내게 안내하지는 않는다`() {
        val vm = vm(RouteSampleData.overview)
        realtime.locations.tryEmit(location(2L, MemberDepartureStatus.DEPARTED))
        realtime.locations.tryEmit(location(3L, MemberDepartureStatus.DEPARTED))
        dispatcher.scheduler.runCurrent()

        realtime.ends.tryEmit(LocationShareEnd(2L, LocationShareEndReason.SETTING_DISABLED))
        dispatcher.scheduler.runCurrent()

        assertNull(vm.friend("2").latitude)
        assertEquals(RouteMemberStatus.MOVING, vm.friend("2").status)
        assertEquals(37.5, vm.friend("3").latitude!!, 0.0)
        assertFalse(vm.uiState.value.locationSharingDisabledNotice)
    }

    @Test
    fun `도착해서 끝난 공유는 도착한 자리의 마커를 지우지 않는다`() {
        val vm = vm(RouteSampleData.overview)
        realtime.locations.tryEmit(location(2L, MemberDepartureStatus.DEPARTED))
        dispatcher.scheduler.runCurrent()

        realtime.ends.tryEmit(LocationShareEnd(2L, LocationShareEndReason.ARRIVED))
        dispatcher.scheduler.runCurrent()

        assertEquals(37.5, vm.friend("2").latitude!!, 0.0)
    }

    @Test
    fun `서버가 설정 때문에 내 위치를 거절하면 전송을 멈추고 내 마커를 지우며 안내를 한 번만 띄운다`() {
        val vm = vm()
        vm.depart()
        myPositions.tryEmit(RouteCoordinates(37.1, 127.1))
        dispatcher.scheduler.runCurrent()
        assertEquals(1, realtime.sent.size)
        assertEquals(37.1, vm.friend("1").latitude!!, 0.0)

        realtime.errors.tryEmit(LocationShareError.SETTING_DISABLED)
        dispatcher.scheduler.runCurrent()

        assertNull(vm.friend("1").latitude)
        assertEquals(true, vm.uiState.value.locationSharingDisabledNotice)
        now += 10_000L
        myPositions.tryEmit(RouteCoordinates(37.2, 127.2))
        dispatcher.scheduler.runCurrent()
        assertEquals(1, realtime.sent.size)

        vm.onLocationSharingNoticeShown()
        realtime.errors.tryEmit(LocationShareError.SETTING_DISABLED)
        dispatcher.scheduler.runCurrent()
        assertFalse(vm.uiState.value.locationSharingDisabledNotice)
    }

    @Test
    fun `내 위치 공유가 설정 때문에 끝났다는 소식을 받으면 전송을 멈추고 안내를 띄운다`() {
        val vm = vm()
        vm.depart()

        realtime.ends.tryEmit(LocationShareEnd(1L, LocationShareEndReason.SETTING_DISABLED))
        dispatcher.scheduler.runCurrent()
        myPositions.tryEmit(RouteCoordinates(37.1, 127.1))
        dispatcher.scheduler.runCurrent()

        assertEquals(true, vm.uiState.value.locationSharingDisabledNotice)
        assertTrue(realtime.sent.isEmpty())
        // 설정이 꺼졌어도 이동 중 상태와 화면 단계는 그대로다.
        assertEquals(RouteStage.MOVING, vm.uiState.value.stage)
    }

    @Test
    fun `공유가 끝난 친구의 입장 시 위치는 약속 정보가 바뀌어도 다시 그려지지 않는다`() {
        val travel = FakeTravel(locations = TravelResult.Success(listOf(snapshot(2L))))
        val vm = vm(RouteSampleData.overview, travel)
        assertEquals(36.0, vm.friend("2").latitude!!, 0.0)

        realtime.ends.tryEmit(LocationShareEnd(2L, LocationShareEndReason.SETTING_DISABLED))
        dispatcher.scheduler.runCurrent()
        vm.onAppointmentInfoChanged(RouteSampleData.overview)

        assertNull(vm.friend("2").latitude)
    }

    // ---- 오래된 위치("N분 전 위치") ----

    private fun snapshotAt(memberId: Long, updatedAt: String) = MemberLocationSnapshot(
        MemberLocationUpdate(memberId, 36.0, 126.0, MemberDepartureStatus.DEPARTED, updatedAt)
    )

    private fun staleVm(updatedAt: String) = vm(
        RouteSampleData.overview,
        FakeTravel(TravelResult.Success(listOf(snapshotAt(2L, updatedAt))))
    )

    @Test
    fun `입장 시 받은 위치가 3분 이상 지났으면 지난 분을 담고 오래된 위치로 본다`() {
        val vm = staleVm("2026-11-20T16:03:00")

        val friend = vm.friend("2")
        assertEquals(12, friend.staleMinutes)
        assertEquals(RouteTime.parseServer("2026-11-20T16:03:00"), friend.locationUpdatedAtMillis)
        assertTrue(friend.hasStaleLocation)
    }

    @Test
    fun `입장 시 받은 위치가 3분이 안 됐으면 오래된 위치로 보지 않고 3분부터 본다`() {
        assertNull(staleVm("2026-11-20T16:13:00").friend("2").staleMinutes)
        assertEquals(3, staleVm("2026-11-20T16:12:00").friend("2").staleMinutes)
    }

    @Test
    fun `위치를 받은 시각을 모르면 오래된 위치로 보지 않는다`() {
        val vm = vm(
            RouteSampleData.overview,
            FakeTravel(
                TravelResult.Success(
                    listOf(MemberLocationSnapshot(MemberLocationUpdate(2L, 36.0, 126.0, MemberDepartureStatus.DEPARTED, null)))
                )
            )
        )

        assertNull(vm.friend("2").locationUpdatedAtMillis)
        assertNull(vm.friend("2").staleMinutes)
        assertFalse(vm.friend("2").hasStaleLocation)
    }

    @Test
    fun `시간이 흐르면 지난 분이 저절로 다시 계산된다`() {
        val vm = staleVm("2026-11-20T16:14:00")
        assertNull(vm.friend("2").staleMinutes)

        now = RouteTime.parseServer("2026-11-20T16:20:00")!!
        dispatcher.scheduler.advanceTimeBy(30_001L)
        dispatcher.scheduler.runCurrent()

        assertEquals(6, vm.friend("2").staleMinutes)
    }

    @Test
    fun `새 위치를 받으면 오래된 위치 표시를 지우고 받은 시각을 지금으로 바꾼다`() {
        val vm = staleVm("2026-11-20T16:03:00")
        assertEquals(12, vm.friend("2").staleMinutes)

        realtime.locations.tryEmit(location(2L, MemberDepartureStatus.DEPARTED))
        dispatcher.scheduler.runCurrent()

        val friend = vm.friend("2")
        assertNull(friend.staleMinutes)
        assertEquals(now, friend.locationUpdatedAtMillis)
        assertFalse(friend.hasStaleLocation)
    }

    @Test
    fun `서버가 보낸 위치 시각이 오래됐어도 실시간으로 방금 받은 위치는 오래된 위치로 보지 않는다`() {
        val vm = vm(RouteSampleData.overview)

        realtime.locations.tryEmit(
            MemberLocationUpdate(2L, 37.5, 127.0, MemberDepartureStatus.DEPARTED, "2026-11-20T15:00:00")
        )
        dispatcher.scheduler.runCurrent()

        assertNull(vm.friend("2").staleMinutes)
        assertEquals(now, vm.friend("2").locationUpdatedAtMillis)
    }

    @Test
    fun `도착한 친구는 위치가 오래돼도 오래된 위치로 보지 않는다`() {
        val vm = staleVm("2026-11-20T16:03:00")

        realtime.arrivals.tryEmit(MemberArrival(2L, "2026-11-20T16:10:00"))
        dispatcher.scheduler.runCurrent()

        assertEquals(RouteMemberStatus.ARRIVED, vm.friend("2").status)
        assertFalse(vm.friend("2").hasStaleLocation)
    }

    @Test
    fun `친구의 위치 공유가 끝나 마커를 내리면 지난 분도 함께 지운다`() {
        val vm = staleVm("2026-11-20T16:03:00")

        realtime.ends.tryEmit(LocationShareEnd(2L, LocationShareEndReason.SETTING_DISABLED))
        dispatcher.scheduler.runCurrent()

        assertNull(vm.friend("2").latitude)
        assertNull(vm.friend("2").locationUpdatedAtMillis)
        assertNull(vm.friend("2").staleMinutes)
    }

    @Test
    fun `약속 정보가 바뀌어도 받아 둔 위치의 지난 분은 지키고 내 카드는 건드리지 않는다`() {
        val vm = staleVm("2026-11-20T16:03:00")

        vm.onAppointmentInfoChanged(RouteSampleData.overview)

        assertEquals(12, vm.friend("2").staleMinutes)
        assertNull(vm.uiState.value.members.first { it.isMe }.staleMinutes)
    }

    // ---- 실시간 연결 복구 시 다시 불러오기 ----

    private fun reconnect() {
        realtime.setConnected(false)
        dispatcher.scheduler.runCurrent()
        realtime.setConnected(true)
        dispatcher.scheduler.runCurrent()
    }

    @Test
    fun `처음 연결될 때는 위치를 다시 불러오지 않고 약속 상세도 새로 받지 않는다`() {
        var refreshes = 0
        val travel = FakeTravel(TravelResult.Success(listOf(snapshot(2L))))
        vm(RouteSampleData.overview, travel) { refreshes++ }

        realtime.setConnected(true)
        dispatcher.scheduler.runCurrent()

        assertEquals(1, travel.locationCalls)
        assertEquals(0, refreshes)
    }

    @Test
    fun `연결이 끊겼다가 복구되면 위치를 다시 불러와 친구 위치를 최신 값으로 덮어쓴다`() {
        val travel = FakeTravel(TravelResult.Success(listOf(snapshot(2L, 36.0, 126.0))))
        val vm = vm(RouteSampleData.overview, travel)
        realtime.setConnected(true)
        dispatcher.scheduler.runCurrent()
        assertEquals(36.0, vm.friend("2").latitude!!, 0.0)

        travel.locations = TravelResult.Success(listOf(snapshot(2L, 36.7, 126.7)))
        reconnect()

        assertEquals(2, travel.locationCalls)
        assertEquals(36.7, vm.friend("2").latitude!!, 0.0)
        assertEquals(126.7, vm.friend("2").longitude!!, 0.0)
    }

    @Test
    fun `연결이 복구되면 약속 상세를 조용히 다시 받아 오라는 신호를 한 번 보낸다`() {
        var refreshes = 0
        vm(RouteSampleData.overview) { refreshes++ }
        realtime.setConnected(true)
        dispatcher.scheduler.runCurrent()

        reconnect()

        assertEquals(1, refreshes)
    }

    @Test
    fun `위치를 다시 불러오지 못해도 기존 위치는 그대로 두고 약속 상세는 다시 받는다`() {
        var refreshes = 0
        val travel = FakeTravel(TravelResult.Success(listOf(snapshot(2L, 36.0, 126.0))))
        val vm = vm(RouteSampleData.overview, travel) { refreshes++ }
        realtime.setConnected(true)
        dispatcher.scheduler.runCurrent()

        travel.locations = TravelResult.Failure(retryable = true)
        reconnect()

        assertEquals(36.0, vm.friend("2").latitude!!, 0.0)
        assertEquals(1, refreshes)
    }

    @Test
    fun `위치 공유를 끈 친구는 연결이 복구돼 다시 불러와도 마커가 되살아나지 않는다`() {
        val travel = FakeTravel(TravelResult.Success(listOf(snapshot(2L))))
        val vm = vm(RouteSampleData.overview, travel)
        realtime.setConnected(true)
        dispatcher.scheduler.runCurrent()
        realtime.ends.tryEmit(LocationShareEnd(2L, LocationShareEndReason.SETTING_DISABLED))
        dispatcher.scheduler.runCurrent()
        assertNull(vm.friend("2").latitude)

        reconnect()

        assertNull(vm.friend("2").latitude)
    }

    @Test
    fun `끈 친구가 다시 위치를 보내면 이후 다시 불러올 때도 마커를 그린다`() {
        val travel = FakeTravel(TravelResult.Success(listOf(snapshot(2L, 36.0, 126.0))))
        val vm = vm(RouteSampleData.overview, travel)
        realtime.setConnected(true)
        dispatcher.scheduler.runCurrent()
        realtime.ends.tryEmit(LocationShareEnd(2L, LocationShareEndReason.SETTING_DISABLED))
        dispatcher.scheduler.runCurrent()
        realtime.locations.tryEmit(location(2L, MemberDepartureStatus.DEPARTED))
        dispatcher.scheduler.runCurrent()

        travel.locations = TravelResult.Success(listOf(snapshot(2L, 36.7, 126.7)))
        reconnect()

        assertEquals(36.7, vm.friend("2").latitude!!, 0.0)
    }

    @Test
    fun `이미 위치 공유가 종료된 약속은 연결이 복구돼도 위치를 다시 불러오지 않는다`() {
        val ended = RouteSampleData.overview.copy(locationSharingEnded = true)
        val travel = FakeTravel(TravelResult.Success(listOf(snapshot(2L))))
        val vm = vm(ended, travel)
        realtime.setConnected(true)
        dispatcher.scheduler.runCurrent()

        reconnect()

        assertEquals(0, travel.locationCalls)
        assertNull(vm.friend("2").latitude)
    }

    private fun elapse(millis: Long) {
        dispatcher.scheduler.advanceTimeBy(millis)
        dispatcher.scheduler.runCurrent()
    }

    @Test
    fun `화면이 앞에 있는 동안 30초마다 위치와 약속 상세를 다시 받아 온다`() {
        var refreshes = 0
        val travel = FakeTravel(TravelResult.Success(listOf(snapshot(2L, 36.0, 126.0))))
        val vm = vm(RouteSampleData.overview, travel) { refreshes++ }

        vm.onScreenActive(true)
        dispatcher.scheduler.runCurrent()
        // 처음 앞에 올 때는 입장 시 불러온 값이 있어서 바로 다시 받지 않는다.
        assertEquals(1, travel.locationCalls)
        assertEquals(0, refreshes)

        elapse(29_999L)
        assertEquals(1, travel.locationCalls)
        elapse(1L)
        assertEquals(2, travel.locationCalls)
        assertEquals(1, refreshes)

        elapse(30_000L)
        assertEquals(3, travel.locationCalls)
        assertEquals(2, refreshes)
        vm.onScreenActive(false)
    }

    @Test
    fun `다시 받아 온 위치는 서버 값으로 덮어쓴다`() {
        val travel = FakeTravel(TravelResult.Success(listOf(snapshot(2L, 36.0, 126.0))))
        val vm = vm(RouteSampleData.overview, travel)
        vm.onScreenActive(true)
        dispatcher.scheduler.runCurrent()

        travel.locations = TravelResult.Success(listOf(snapshot(2L, 36.5, 126.5)))
        elapse(30_000L)

        assertEquals(36.5, vm.friend("2").latitude!!, 0.0)
        vm.onScreenActive(false)
    }

    @Test
    fun `화면이 뒤로 가면 다시 받아 오기를 멈춘다`() {
        var refreshes = 0
        val travel = FakeTravel(TravelResult.Success(listOf(snapshot(2L))))
        val vm = vm(RouteSampleData.overview, travel) { refreshes++ }
        vm.onScreenActive(true)
        dispatcher.scheduler.runCurrent()

        vm.onScreenActive(false)
        elapse(120_000L)

        assertEquals(1, travel.locationCalls)
        assertEquals(0, refreshes)
    }

    @Test
    fun `앱을 다시 열어 화면이 앞으로 돌아오면 바로 한 번 받아 오고 이어서 반복한다`() {
        var refreshes = 0
        val travel = FakeTravel(TravelResult.Success(listOf(snapshot(2L))))
        val vm = vm(RouteSampleData.overview, travel) { refreshes++ }
        vm.onScreenActive(true)
        dispatcher.scheduler.runCurrent()
        vm.onScreenActive(false)
        elapse(100_000L)
        assertEquals(0, refreshes)

        vm.onScreenActive(true)
        dispatcher.scheduler.runCurrent()
        assertEquals(1, refreshes)
        assertEquals(2, travel.locationCalls)

        elapse(30_000L)
        assertEquals(2, refreshes)
        vm.onScreenActive(false)
    }

    @Test
    fun `앞으로 여러 번 알려도 다시 받아 오기는 한 줄기로만 돈다`() {
        var refreshes = 0
        val vm = vm(RouteSampleData.overview) { refreshes++ }
        vm.onScreenActive(true)
        vm.onScreenActive(true)
        dispatcher.scheduler.runCurrent()

        elapse(30_000L)

        assertEquals(1, refreshes)
        vm.onScreenActive(false)
    }

    @Test
    fun `이미 위치 공유가 종료된 약속은 일정 간격으로도 다시 받아 오지 않는다`() {
        var refreshes = 0
        val ended = RouteSampleData.overview.copy(locationSharingEnded = true)
        val travel = FakeTravel(TravelResult.Success(listOf(snapshot(2L))))
        val vm = vm(ended, travel) { refreshes++ }

        vm.onScreenActive(true)
        dispatcher.scheduler.runCurrent()
        elapse(120_000L)

        assertEquals(0, travel.locationCalls)
        assertEquals(0, refreshes)
        assertNull(vm.friend("2").latitude)
    }

    @Test
    fun `화면 모델이 정리되면 일정 간격 다시 받아 오기도 멈춘다`() {
        var refreshes = 0
        val vm = vm(RouteSampleData.overview) { refreshes++ }
        vm.onScreenActive(true)
        dispatcher.scheduler.runCurrent()

        vm.clear()
        elapse(120_000L)

        assertEquals(0, refreshes)
    }

    @Test
    fun `새로고침을 시작하면 표시가 켜지고 위치와 약속 상세를 다시 받은 뒤 꺼진다`() {
        var refreshes = 0
        val travel = FakeTravel(TravelResult.Success(listOf(snapshot(2L, 36.0, 126.0))))
        val vm = vm(RouteSampleData.overview, travel) { refreshes++ }
        dispatcher.scheduler.runCurrent()
        val callsBefore = travel.locationCalls
        travel.locations = TravelResult.Success(listOf(snapshot(2L, 36.5, 126.5)))

        vm.onRefresh()
        dispatcher.scheduler.runCurrent()

        assertTrue(vm.uiState.value.isRefreshing)
        assertEquals(callsBefore + 1, travel.locationCalls)
        assertEquals(1, refreshes)
        assertEquals(36.5, vm.friend("2").latitude!!, 0.0)

        elapse(600L)
        assertFalse(vm.uiState.value.isRefreshing)
    }

    @Test
    fun `새로고침 중에 다시 당겨도 요청을 겹쳐 보내지 않는다`() {
        var refreshes = 0
        val travel = FakeTravel(TravelResult.Success(listOf(snapshot(2L))))
        val vm = vm(RouteSampleData.overview, travel) { refreshes++ }
        dispatcher.scheduler.runCurrent()
        val callsBefore = travel.locationCalls

        vm.onRefresh()
        vm.onRefresh()
        dispatcher.scheduler.runCurrent()

        assertEquals(callsBefore + 1, travel.locationCalls)
        assertEquals(1, refreshes)
        elapse(600L)
        assertFalse(vm.uiState.value.isRefreshing)
    }

    @Test
    fun `새로고침이 끝나면 다시 새로고침할 수 있다`() {
        var refreshes = 0
        val vm = vm(RouteSampleData.overview) { refreshes++ }
        dispatcher.scheduler.runCurrent()

        vm.onRefresh()
        elapse(600L)
        vm.onRefresh()
        elapse(600L)

        assertEquals(2, refreshes)
        assertFalse(vm.uiState.value.isRefreshing)
    }

    @Test
    fun `이미 위치 공유가 종료된 약속은 새로고침해도 위치를 받지 않고 표시는 꺼진다`() {
        var refreshes = 0
        val ended = RouteSampleData.overview.copy(locationSharingEnded = true)
        val travel = FakeTravel(TravelResult.Success(listOf(snapshot(2L))))
        val vm = vm(ended, travel) { refreshes++ }

        vm.onRefresh()
        elapse(600L)

        assertEquals(0, travel.locationCalls)
        assertEquals(1, refreshes)
        assertFalse(vm.uiState.value.isRefreshing)
    }
}
