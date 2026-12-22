package com.jigmnnaga.presentation.appointment.route

import com.jigmnnaga.domain.model.ArrivalApproval
import com.jigmnnaga.domain.model.ArrivalApprovalCooldown
import com.jigmnnaga.domain.model.ArrivalApprovalDetail
import com.jigmnnaga.domain.model.ArrivalApprovalEvent
import com.jigmnnaga.domain.model.ArrivalApprovalStatus
import com.jigmnnaga.domain.model.ArrivalApprovalType
import com.jigmnnaga.domain.model.LocationShareEnd
import com.jigmnnaga.domain.model.LocationShareError
import com.jigmnnaga.domain.model.MemberArrival
import com.jigmnnaga.domain.model.MemberDepartureStatus
import com.jigmnnaga.domain.model.MemberEtaUpdate
import com.jigmnnaga.domain.model.MemberLocationUpdate
import com.jigmnnaga.domain.model.MyLatestArrivalApproval
import com.jigmnnaga.domain.model.TravelRejectReason
import com.jigmnnaga.domain.model.TravelResult
import com.jigmnnaga.domain.repository.ArrivalApprovalRepository
import com.jigmnnaga.domain.repository.LocationRealtime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** 수동 도착 승인 API·실시간 소식 연동(#357). 나는 1번, 태양은 2번, 하은은 3번 참여자다. */
@OptIn(ExperimentalCoroutinesApi::class)
class RouteArrivalApprovalApiTest {
    private class FakeApprovals : ArrivalApprovalRepository {
        val calls = mutableListOf<String>()
        var pending: TravelResult<List<ArrivalApproval>> = TravelResult.Success(emptyList())
        var request: TravelResult<Long> = TravelResult.Success(101L)
        var approve: TravelResult<Unit> = TravelResult.Success(Unit)
        var reject: TravelResult<Unit> = TravelResult.Success(Unit)
        var cancel: TravelResult<Unit> = TravelResult.Success(Unit)
        var cooldown: TravelResult<ArrivalApprovalCooldown> = TravelResult.Failure(retryable = true)
        val details = mutableMapOf<Long, TravelResult<ArrivalApprovalDetail>>()
        var latest: TravelResult<MyLatestArrivalApproval?> = TravelResult.Success(null)

        override suspend fun requestArrival(appointmentId: Long): TravelResult<Long> {
            calls += "arrival:$appointmentId"
            return request
        }

        override suspend fun requestCorrection(
            appointmentId: Long,
            targetMemberId: Long,
            proposedArrivedAt: String
        ): TravelResult<Long> {
            calls += "correction:$appointmentId:$targetMemberId:$proposedArrivedAt"
            return request
        }

        override suspend fun getPendingApprovals(appointmentId: Long): TravelResult<List<ArrivalApproval>> {
            calls += "pending:$appointmentId"
            return pending
        }

        override suspend fun approve(appointmentId: Long, approvalId: Long, arrivedAt: String?): TravelResult<Unit> {
            calls += "approve:$approvalId:$arrivedAt"
            return approve
        }

        override suspend fun reject(appointmentId: Long, approvalId: Long): TravelResult<Unit> {
            calls += "reject:$approvalId"
            return reject
        }

        override suspend fun cancel(appointmentId: Long, approvalId: Long): TravelResult<Unit> {
            calls += "cancel:$approvalId"
            return cancel
        }

        override suspend fun getCooldown(
            appointmentId: Long,
            type: ArrivalApprovalType
        ): TravelResult<ArrivalApprovalCooldown> {
            calls += "cooldown:$type"
            return cooldown
        }

        override suspend fun getApproval(appointmentId: Long, approvalId: Long): TravelResult<ArrivalApprovalDetail> {
            calls += "detail:$approvalId"
            return details[approvalId] ?: TravelResult.Failure(retryable = true)
        }

        override suspend fun getMyLatest(appointmentId: Long): TravelResult<MyLatestArrivalApproval?> {
            calls += "latest"
            return latest
        }
    }

    private class FakeRealtime : LocationRealtime {
        val connected = MutableStateFlow(true)
        override val isConnected: Flow<Boolean> = connected
        val approvals = MutableSharedFlow<ArrivalApprovalEvent>(extraBufferCapacity = 16)
        override fun connect() = Unit
        override fun disconnect() = Unit
        override fun locations(appointmentId: Long): Flow<MemberLocationUpdate> = emptyFlow()
        override fun etas(appointmentId: Long): Flow<MemberEtaUpdate> = emptyFlow()
        override fun arrivals(appointmentId: Long): Flow<MemberArrival> = emptyFlow()
        override fun sharingEnds(appointmentId: Long): Flow<LocationShareEnd> = emptyFlow()
        override fun errors(): Flow<LocationShareError> = emptyFlow()
        override fun arrivalApprovals(appointmentId: Long): Flow<ArrivalApprovalEvent> = approvals
        override fun sendLocation(appointmentId: Long, latitude: Double, longitude: Double) = true
    }

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeApprovals()
    private val realtime = FakeRealtime()
    private val requestedAt = "2026-12-20T16:50:00"
    private var now = RouteTime.parseServer("2026-12-20T16:52:00")!!

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun vm(state: RouteUiState = RouteSampleData.moving) = RouteViewModel(
        initialState = state,
        appointmentId = 7L,
        nowMillis = { now },
        locationRealtime = realtime,
        arrivalApprovalRepository = repository,
        // 전역 새로고침 신호를 쓰면 다른 테스트가 만든 객체가 받아 오류를 낼 수 있어서 비워 둔다.
        onRefreshAppointment = {}
    ).also { dispatcher.scheduler.runCurrent() }

    private fun approval(
        id: Long,
        requesterId: Long,
        type: ArrivalApprovalType = ArrivalApprovalType.ARRIVAL,
        targetMemberId: Long? = null,
        departure: MemberDepartureStatus = MemberDepartureStatus.DEPARTED
    ) = ArrivalApproval(
        id = id,
        requesterId = requesterId,
        requesterNickname = mapOf(1L to "나", 2L to "태양", 3L to "하은")[requesterId].orEmpty(),
        targetMemberId = targetMemberId,
        targetMemberNickname = targetMemberId?.let { mapOf(1L to "나", 2L to "태양")[it] },
        type = type,
        status = ArrivalApprovalStatus.PENDING,
        requestedAt = requestedAt,
        proposedArrivedAt = if (type == ArrivalApprovalType.CORRECTION) "2026-12-20T16:45:00" else null,
        previousArrivedAt = if (type == ArrivalApprovalType.CORRECTION) "2026-12-20T16:48:00" else null,
        requesterDepartureStatus = departure
    )

    private fun event(
        id: Long,
        status: ArrivalApprovalStatus,
        type: ArrivalApprovalType = ArrivalApprovalType.ARRIVAL,
        approverId: Long? = null,
        approverNickname: String? = null
    ) {
        realtime.approvals.tryEmit(ArrivalApprovalEvent(id, 7L, type, status, approverId, approverNickname))
        dispatcher.scheduler.runCurrent()
    }

    @Test
    fun `들어오면 대기 중인 요청을 받아 내 요청은 승인 대기로, 다른 참여자 요청은 팝업으로 되돌린다`() {
        repository.pending = TravelResult.Success(
            listOf(
                approval(101, requesterId = 1),
                approval(102, requesterId = 2, departure = MemberDepartureStatus.ARRIVED),
                approval(103, requesterId = 3, type = ArrivalApprovalType.CORRECTION, targetMemberId = 1)
            )
        )
        val vm = vm()

        val state = vm.uiState.value
        assertTrue(state.arrivalRequest.isPending)
        assertEquals(101L, state.arrivalRequest.approvalId)
        assertEquals(listOf(102L, 103L), state.incomingArrivalRequests.map { it.approvalId })
        val first = state.incomingArrivalRequest!!
        assertEquals("태양", first.requesterName)
        assertTrue(first.requesterArrived)
        assertEquals(RouteTime.parseServer(requestedAt), first.selectedArrivedAtMillis)
        val correction = state.incomingArrivalRequests[1].correction!!
        assertTrue(correction.targetIsMe)
        assertEquals(RouteTime.parseServer("2026-12-20T16:48:00"), correction.previousArrivedAtMillis)
        assertEquals(RouteTime.parseServer("2026-12-20T16:45:00"), correction.proposedArrivedAtMillis)
    }

    @Test
    fun `내 도착 시각 수정 요청도 승인 대기로 되돌린다`() {
        repository.pending = TravelResult.Success(
            listOf(approval(104, requesterId = 1, type = ArrivalApprovalType.CORRECTION, targetMemberId = 2))
        )
        val vm = vm(RouteSampleData.arrived)

        val request = vm.uiState.value.correctionRequest!!
        assertEquals(104L, request.approvalId)
        assertEquals("태양", request.targetName)
        assertFalse(request.targetIsMe)
    }

    @Test
    fun `도착했어요를 누르면 서버에 요청하고 받은 ID로 승인을 기다린다`() {
        val vm = vm()
        vm.onArrive()
        assertEquals(RouteRequestStatus.LOADING, vm.uiState.value.actionStatus)
        dispatcher.scheduler.runCurrent()

        assertTrue(repository.calls.contains("arrival:7"))
        val state = vm.uiState.value
        assertTrue(state.arrivalRequest.isPending)
        assertEquals(101L, state.arrivalRequest.approvalId)
        assertEquals(RouteRequestStatus.IDLE, state.actionStatus)
    }

    @Test
    fun `도착 요청이 실패하면 승인 대기로 바꾸지 않고 다시 누를 수 있다`() {
        repository.request = TravelResult.Failure(retryable = true)
        val vm = vm()
        vm.onArrive()
        dispatcher.scheduler.runCurrent()

        val state = vm.uiState.value
        assertFalse(state.arrivalRequest.isPending)
        assertEquals(RouteRequestStatus.FAILED, state.actionStatus)
        assertTrue(state.canArrive())
    }

    @Test
    fun `요청 취소는 서버에 알리고 이미 처리된 요청이어도 대기 상태를 닫는다`() {
        val vm = vm()
        vm.onArrive()
        dispatcher.scheduler.runCurrent()

        repository.cancel = TravelResult.Rejected(TravelRejectReason.APPROVAL_NOT_PENDING)
        vm.onCancelArrivalRequest()
        dispatcher.scheduler.runCurrent()

        assertTrue(repository.calls.contains("cancel:101"))
        assertFalse(vm.uiState.value.arrivalRequest.isPending)
        assertEquals(RouteRequestStatus.IDLE, vm.uiState.value.actionStatus)
    }

    @Test
    fun `요청 취소가 실패하면 승인 대기를 유지한다`() {
        val vm = vm()
        vm.onArrive()
        dispatcher.scheduler.runCurrent()

        repository.cancel = TravelResult.Failure(retryable = true)
        vm.onCancelArrivalRequest()
        dispatcher.scheduler.runCurrent()

        assertTrue(vm.uiState.value.arrivalRequest.isPending)
        assertEquals(RouteRequestStatus.FAILED, vm.uiState.value.actionStatus)
    }

    @Test
    fun `내 요청이 거절됐다는 소식을 받으면 1분 동안 다시 요청할 수 없다`() {
        val vm = vm()
        vm.onArrive()
        dispatcher.scheduler.runCurrent()

        event(101, ArrivalApprovalStatus.REJECTED)

        assertTrue(vm.uiState.value.arrivalRequest.isCoolingDown)
        assertEquals(60, vm.uiState.value.arrivalRequest.retryRemainingSeconds)
    }

    @Test
    fun `내 요청이 승인되거나 자동 취소됐다는 소식을 받으면 승인 대기를 닫는다`() {
        val vm = vm()
        vm.onArrive()
        dispatcher.scheduler.runCurrent()
        event(101, ArrivalApprovalStatus.APPROVED)
        assertFalse(vm.uiState.value.arrivalRequest.isPending)

        vm.onArrive()
        dispatcher.scheduler.runCurrent()
        event(101, ArrivalApprovalStatus.CANCELLED)
        assertFalse(vm.uiState.value.arrivalRequest.isPending)
        assertTrue(vm.uiState.value.canArrive())
    }

    @Test
    fun `팝업에서 승인하면 고른 도착 시각을 보내고 팝업을 닫는다`() {
        repository.pending = TravelResult.Success(listOf(approval(102, requesterId = 2)))
        val vm = vm()
        repository.pending = TravelResult.Success(emptyList())

        vm.onSelectIncomingArrivalTime(RouteTime.parseServer("2026-12-20T16:47:00")!!)
        vm.onApproveIncomingArrival()
        assertEquals(RouteRequestStatus.LOADING, vm.uiState.value.incomingArrivalStatus)
        dispatcher.scheduler.runCurrent()

        assertTrue(repository.calls.contains("approve:102:2026-12-20T16:47:00"))
        assertNull(vm.uiState.value.incomingArrivalRequest)
        assertFalse(vm.uiState.value.arrivalRequestHandledNotice)
    }

    @Test
    fun `도착 시각 수정 요청은 빈 본문으로 승인한다`() {
        repository.pending = TravelResult.Success(
            listOf(approval(103, requesterId = 3, type = ArrivalApprovalType.CORRECTION, targetMemberId = 2))
        )
        val vm = vm()

        vm.onApproveIncomingArrival()
        dispatcher.scheduler.runCurrent()

        assertTrue(repository.calls.contains("approve:103:null"))
    }

    @Test
    fun `팝업에서 거절하면 서버에 알리고 팝업을 닫는다`() {
        repository.pending = TravelResult.Success(listOf(approval(102, requesterId = 2)))
        val vm = vm()

        vm.onRejectIncomingArrival()
        dispatcher.scheduler.runCurrent()

        assertTrue(repository.calls.contains("reject:102"))
        assertNull(vm.uiState.value.incomingArrivalRequest)
    }

    @Test
    fun `이미 처리된 요청을 승인하면 팝업을 닫고 안내한다`() {
        repository.pending = TravelResult.Success(listOf(approval(102, requesterId = 2)))
        val vm = vm()
        repository.approve = TravelResult.Rejected(TravelRejectReason.APPROVAL_NOT_PENDING)

        vm.onApproveIncomingArrival()
        dispatcher.scheduler.runCurrent()

        assertNull(vm.uiState.value.incomingArrivalRequest)
        assertTrue(vm.uiState.value.arrivalRequestHandledNotice)
    }

    @Test
    fun `승인이 실패하면 팝업을 그대로 두고 안내한다`() {
        repository.pending = TravelResult.Success(listOf(approval(102, requesterId = 2)))
        val vm = vm()
        repository.approve = TravelResult.Failure(retryable = true)

        vm.onApproveIncomingArrival()
        dispatcher.scheduler.runCurrent()

        assertEquals(102L, vm.uiState.value.incomingArrivalRequest?.approvalId)
        assertEquals(RouteRequestStatus.FAILED, vm.uiState.value.incomingArrivalStatus)
    }

    @Test
    fun `다른 참여자가 먼저 승인했다는 소식을 받으면 팝업을 닫고 안내한다`() {
        repository.pending = TravelResult.Success(listOf(approval(102, requesterId = 2)))
        val vm = vm()
        repository.pending = TravelResult.Success(emptyList())

        event(102, ArrivalApprovalStatus.APPROVED)

        assertNull(vm.uiState.value.incomingArrivalRequest)
        assertTrue(vm.uiState.value.arrivalRequestHandledNotice)
    }

    @Test
    fun `요청한 참여자가 취소했다는 소식을 받으면 안내 없이 팝업을 닫는다`() {
        repository.pending = TravelResult.Success(listOf(approval(102, requesterId = 2)))
        val vm = vm()
        repository.pending = TravelResult.Success(emptyList())

        event(102, ArrivalApprovalStatus.CANCELLED)

        assertNull(vm.uiState.value.incomingArrivalRequest)
        assertFalse(vm.uiState.value.arrivalRequestHandledNotice)
    }

    @Test
    fun `새 요청 소식을 받으면 목록을 다시 받아 팝업을 띄운다`() {
        val vm = vm()
        assertNull(vm.uiState.value.incomingArrivalRequest)

        repository.pending = TravelResult.Success(listOf(approval(105, requesterId = 3)))
        event(105, ArrivalApprovalStatus.PENDING)

        assertEquals(105L, vm.uiState.value.incomingArrivalRequest?.approvalId)
    }

    @Test
    fun `도착 시각 수정 요청은 대상 ID와 바꿀 시각을 서버에 보낸다`() {
        val arrived = RouteSampleData.arrived.let { state ->
            state.copy(
                meetingDate = "2026-12-20",
                members = state.members.map { member ->
                    if (member.id == "2") member.copy(status = RouteMemberStatus.ARRIVED) else member
                }
            )
        }
        val vm = vm(arrived)
        vm.onOpenCorrectionSheet()
        vm.onSelectCorrectionTarget("2")
        vm.onSelectCorrectionTime(RouteTime.parseServer("2026-12-20T16:45:00")!!)
        vm.onSubmitCorrection()
        assertEquals(RouteRequestStatus.LOADING, vm.uiState.value.correctionSheet.submitStatus)
        dispatcher.scheduler.runCurrent()

        assertTrue(repository.calls.contains("correction:7:2:2026-12-20T16:45:00"))
        assertFalse(vm.uiState.value.correctionSheet.isOpen)
        assertEquals(101L, vm.uiState.value.correctionRequest?.approvalId)
    }

    @Test
    fun `도착 시각 수정 요청이 실패하면 바텀시트를 그대로 두고 안내한다`() {
        repository.request = TravelResult.Failure(retryable = false)
        val arrived = RouteSampleData.arrived.let { state ->
            state.copy(
                meetingDate = "2026-12-20",
                members = state.members.map { member ->
                    if (member.id == "2") member.copy(status = RouteMemberStatus.ARRIVED) else member
                }
            )
        }
        val vm = vm(arrived)
        vm.onOpenCorrectionSheet()
        vm.onSelectCorrectionTarget("2")
        vm.onSubmitCorrection()
        dispatcher.scheduler.runCurrent()

        assertTrue(vm.uiState.value.correctionSheet.isOpen)
        assertEquals(RouteRequestStatus.FAILED, vm.uiState.value.correctionSheet.submitStatus)
        assertNull(vm.uiState.value.correctionRequest)
    }

    private fun detail(id: Long, status: ArrivalApprovalStatus, proposedArrivedAt: String? = null) =
        TravelResult.Success(
            ArrivalApprovalDetail(
                id = id,
                type = ArrivalApprovalType.ARRIVAL,
                status = status,
                proposedArrivedAt = proposedArrivedAt
            )
        )

    @Test
    fun `거절 후 서버가 알려 준 재요청 가능 시각으로 남은 초를 맞춘다`() {
        repository.cooldown = TravelResult.Success(
            ArrivalApprovalCooldown(
                lastRejectedAt = "2026-12-20T16:51:45",
                retryAvailableAt = "2026-12-20T16:52:45",
                serverNow = "2026-12-20T16:52:00"
            )
        )
        val vm = vm()
        vm.onArrive()
        dispatcher.scheduler.runCurrent()

        event(101, ArrivalApprovalStatus.REJECTED)

        assertTrue(repository.calls.contains("cooldown:ARRIVAL"))
        assertEquals(45, vm.uiState.value.arrivalRequest.retryRemainingSeconds)
        assertFalse(vm.uiState.value.canArrive())
    }

    @Test
    fun `내 도착 확인이 승인되면 승인한 참여자가 고른 시각으로 도착 완료가 된다`() {
        repository.details[101L] = detail(101, ArrivalApprovalStatus.APPROVED, "2026-12-20T16:47:00")
        val vm = vm()
        vm.onArrive()
        dispatcher.scheduler.runCurrent()

        event(101, ArrivalApprovalStatus.APPROVED)

        assertTrue(repository.calls.contains("detail:101"))
        val state = vm.uiState.value
        assertTrue(state.moving!!.hasArrived)
        assertFalse(state.arrivalRequest.isPending)
        assertEquals(RouteTime.parseServer("2026-12-20T16:47:00"), state.members.first { it.isMe }.arrivedAtMillis)
    }

    @Test
    fun `소식을 놓쳐 내 요청이 목록에서 빠졌으면 결과를 조회해 반영한다`() {
        val vm = vm()
        vm.onArrive()
        dispatcher.scheduler.runCurrent()
        repository.details[101L] = detail(101, ArrivalApprovalStatus.REJECTED)

        repository.pending = TravelResult.Success(listOf(approval(106, requesterId = 2)))
        event(106, ArrivalApprovalStatus.PENDING)

        assertTrue(repository.calls.contains("detail:101"))
        assertTrue(vm.uiState.value.arrivalRequest.isCoolingDown)
        assertEquals(106L, vm.uiState.value.incomingArrivalRequest?.approvalId)
    }

    @Test
    fun `없는 요청이면 승인 대기를 닫는다`() {
        val vm = vm()
        vm.onArrive()
        dispatcher.scheduler.runCurrent()
        repository.details[101L] = TravelResult.Rejected(TravelRejectReason.APPROVAL_NOT_PENDING)

        event(101, ArrivalApprovalStatus.UNKNOWN)
        repository.pending = TravelResult.Success(emptyList())
        event(107, ArrivalApprovalStatus.PENDING)

        assertFalse(vm.uiState.value.arrivalRequest.isPending)
        assertTrue(vm.uiState.value.canArrive())
    }

    @Test
    fun `앱을 다시 열었을 때 최근 요청이 거절이면 남은 재요청 대기 시간을 되돌린다`() {
        repository.latest = TravelResult.Success(
            MyLatestArrivalApproval(
                approvalId = 42,
                type = ArrivalApprovalType.ARRIVAL,
                status = ArrivalApprovalStatus.REJECTED,
                cooldown = ArrivalApprovalCooldown(
                    lastRejectedAt = "2026-12-21T02:29:00",
                    retryAvailableAt = "2026-12-21T02:30:00",
                    serverNow = "2026-12-21T02:29:30"
                )
            )
        )
        val vm = vm()

        assertTrue(repository.calls.contains("latest"))
        assertEquals(30, vm.uiState.value.arrivalRequest.retryRemainingSeconds)
        assertFalse(vm.uiState.value.canArrive())

        now += 30_000L
        dispatcher.scheduler.advanceTimeBy(30_001L)
        dispatcher.scheduler.runCurrent()
        assertTrue(vm.uiState.value.canArrive())
    }

    @Test
    fun `최근 요청이 이미 재요청 가능하면 거절 상태로 바꾸지 않는다`() {
        repository.latest = TravelResult.Success(
            MyLatestArrivalApproval(
                approvalId = 42,
                type = ArrivalApprovalType.ARRIVAL,
                status = ArrivalApprovalStatus.REJECTED,
                cooldown = ArrivalApprovalCooldown(retryAvailableAt = null, serverNow = "2026-12-21T02:31:00")
            )
        )
        val vm = vm()

        assertFalse(vm.uiState.value.arrivalRequest.isCoolingDown)
        assertTrue(vm.uiState.value.canArrive())
    }

    @Test
    fun `이미 대기 중인 요청이 있다는 응답이면 대기 목록을 받아 승인 대기로 맞춘다`() {
        val vm = vm()
        repository.request = TravelResult.Rejected(TravelRejectReason.APPROVAL_ALREADY_PENDING)
        repository.pending = TravelResult.Success(listOf(approval(108, requesterId = 1)))

        vm.onArrive()
        dispatcher.scheduler.runCurrent()

        val state = vm.uiState.value
        assertEquals(RouteRequestStatus.IDLE, state.actionStatus)
        assertTrue(state.arrivalRequest.isPending)
        assertEquals(108L, state.arrivalRequest.approvalId)
    }

    @Test
    fun `거절 후 1분이 안 됐다는 응답이면 서버가 알려 준 남은 시간으로 카운트다운한다`() {
        val vm = vm()
        repository.request = TravelResult.Rejected(TravelRejectReason.APPROVAL_COOLDOWN)
        repository.cooldown = TravelResult.Success(
            ArrivalApprovalCooldown(retryAvailableAt = "2026-12-20T16:52:20", serverNow = "2026-12-20T16:52:00")
        )

        vm.onArrive()
        dispatcher.scheduler.runCurrent()

        val state = vm.uiState.value
        assertEquals(RouteRequestStatus.IDLE, state.actionStatus)
        assertTrue(state.arrivalRequest.isCoolingDown)
        assertEquals(20, state.arrivalRequest.retryRemainingSeconds)
    }

    @Test
    fun `도착 시각 수정이 거절 후 1분 안이면 바텀시트에 그 이유를 보여 준다`() {
        repository.request = TravelResult.Rejected(TravelRejectReason.APPROVAL_COOLDOWN)
        val arrived = RouteSampleData.arrived.let { state ->
            state.copy(
                meetingDate = "2026-12-20",
                members = state.members.map { member ->
                    if (member.id == "2") member.copy(status = RouteMemberStatus.ARRIVED) else member
                }
            )
        }
        val vm = vm(arrived)
        vm.onOpenCorrectionSheet()
        vm.onSelectCorrectionTarget("2")
        vm.onSubmitCorrection()
        dispatcher.scheduler.runCurrent()

        val sheet = vm.uiState.value.correctionSheet
        assertTrue(sheet.isOpen)
        assertEquals(RouteRequestStatus.FAILED, sheet.submitStatus)
        assertEquals(RouteCorrectionSubmitError.COOLDOWN, sheet.submitError)
    }

    @Test
    fun `실시간 연결이 끊겼다가 복구되면 대기 중인 요청을 다시 받아 놓친 요청을 되살린다`() {
        val vm = vm()
        assertNull(vm.uiState.value.incomingArrivalRequest)
        repository.pending = TravelResult.Success(listOf(approval(102, requesterId = 2)))

        realtime.connected.value = false
        dispatcher.scheduler.runCurrent()
        realtime.connected.value = true
        dispatcher.scheduler.runCurrent()

        assertEquals(2, repository.calls.count { it == "pending:7" })
        assertEquals(102L, vm.uiState.value.incomingArrivalRequest?.approvalId)
    }

    @Test
    fun `연결이 끊긴 채로 있거나 처음 연결될 때는 대기 중인 요청을 다시 받지 않는다`() {
        vm()
        assertEquals(1, repository.calls.count { it == "pending:7" })

        realtime.connected.value = false
        dispatcher.scheduler.runCurrent()

        assertEquals(1, repository.calls.count { it == "pending:7" })
    }

    @Test
    fun `승인 완료 소식에 승인자 이름이 있으면 누가 승인했는지 안내한다`() {
        val vm = vm()

        event(102, ArrivalApprovalStatus.APPROVED, approverId = 3L, approverNickname = "하은")

        assertEquals(RouteApprovalNotice("하은", correction = false), vm.uiState.value.approvalNotice)
        vm.onApprovalNoticeShown()
        assertNull(vm.uiState.value.approvalNotice)
    }

    @Test
    fun `도착 시각 수정 승인은 수정 안내로 보여 준다`() {
        val vm = vm()

        event(102, ArrivalApprovalStatus.APPROVED, ArrivalApprovalType.CORRECTION, approverId = 3L, approverNickname = "하은")

        assertEquals(RouteApprovalNotice("하은", correction = true), vm.uiState.value.approvalNotice)
    }

    @Test
    fun `승인자 정보가 없거나 승인이 아닌 소식은 승인 안내를 띄우지 않는다`() {
        val vm = vm()

        event(102, ArrivalApprovalStatus.APPROVED)
        event(103, ArrivalApprovalStatus.REJECTED)
        event(104, ArrivalApprovalStatus.CANCELLED)
        event(105, ArrivalApprovalStatus.REJECTED, approverId = 3L, approverNickname = "하은")

        assertNull(vm.uiState.value.approvalNotice)
    }
}
