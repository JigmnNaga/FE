package com.jigmnnaga.presentation.appointment.route

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** 도착 시각 수정(CORRECTION) 요청과 승인 팝업 상태(#355). */
class RouteCorrectionTest {
    private val minute = 60_000L
    private val dayStart = 1_797_692_400_000L
    private val now = dayStart + 17 * 60 * minute
    private val myArrival = now - 10 * minute
    private val friendArrival = now - 2 * minute

    /** 나와 태양(2)은 도착했고 하은(3)은 아직 도착하지 않았다. */
    private val arrived: RouteUiState = RouteSampleData.arrived.let { state ->
        state.copy(
            members = state.members.map { member ->
                when (member.id) {
                    "1" -> member.copy(arrivedAtMillis = myArrival)
                    "2" -> member.copy(status = RouteMemberStatus.ARRIVED, arrivedAtMillis = friendArrival)
                    else -> member.copy(status = RouteMemberStatus.MOVING)
                }
            }
        )
    }

    @Test
    fun `도착한 참여자와 승인해 줄 다른 참여자가 있으면 수정할 수 있다`() {
        assertTrue(arrived.canRequestCorrection)
        assertEquals(listOf("1", "2"), arrived.arrivedMembers.map { it.id })
    }

    @Test
    fun `아무도 도착하지 않았거나 혼자면 수정할 수 없다`() {
        assertFalse(RouteSampleData.moving.canRequestCorrection)
        val alone = arrived.copy(members = arrived.members.filter { it.isMe })
        assertFalse(alone.canRequestCorrection)
        assertSame(alone, alone.openCorrectionSheet(dayStart, now))
    }

    @Test
    fun `바텀시트를 열면 참여자를 고르기 전에는 수정 요청을 할 수 없다`() {
        val open = arrived.openCorrectionSheet(dayStart, now)
        assertTrue(open.correctionSheet.isOpen)
        assertFalse(open.correctionSheet.canSubmit)
        assertSame(open, open.selectCorrectionTime(now))
        assertSame(open, open.submitCorrection())
    }

    @Test
    fun `도착하지 않은 참여자는 고를 수 없다`() {
        val open = arrived.openCorrectionSheet(dayStart, now)
        assertSame(open, open.selectCorrectionTarget("3"))
    }

    @Test
    fun `참여자를 고르면 바꿀 시각은 그 참여자의 지금 기록에서 시작한다`() {
        val selected = arrived.openCorrectionSheet(dayStart, now).selectCorrectionTarget("2")
        assertEquals("2", selected.correctionSheet.targetId)
        assertEquals(friendArrival, selected.correctionSheet.arrivedAtMillis)
        assertTrue(selected.correctionSheet.canSubmit)
    }

    @Test
    fun `바꿀 시각은 약속 당일 0시부터 지금까지만 고를 수 있다`() {
        val selected = arrived.openCorrectionSheet(dayStart, now).selectCorrectionTarget("2")
        assertEquals(dayStart, selected.selectCorrectionTime(dayStart - minute).correctionSheet.arrivedAtMillis)
        assertEquals(now, selected.selectCorrectionTime(now + minute).correctionSheet.arrivedAtMillis)
        assertEquals(now - 6 * minute, selected.selectCorrectionTime(now - 6 * minute).correctionSheet.arrivedAtMillis)
    }

    @Test
    fun `수정 요청을 하면 바텀시트를 닫고 승인을 기다린다`() {
        val requested = arrived.openCorrectionSheet(dayStart, now)
            .selectCorrectionTarget("2")
            .selectCorrectionTime(now - 6 * minute)
            .submitCorrection()
        assertFalse(requested.correctionSheet.isOpen)
        val request = requested.correctionRequest!!
        assertEquals("태양", request.targetName)
        assertFalse(request.targetIsMe)
        assertEquals(friendArrival, request.previousArrivedAtMillis)
        assertEquals(now - 6 * minute, request.proposedArrivedAtMillis)
        assertFalse(requested.canRequestCorrection)
    }

    @Test
    fun `수정 요청을 취소하면 다시 요청할 수 있다`() {
        val requested = arrived.openCorrectionSheet(dayStart, now).selectCorrectionTarget("1").submitCorrection()
        assertTrue(requested.correctionRequest!!.targetIsMe)
        val cleared = requested.clearCorrectionRequest()
        assertNull(cleared.correctionRequest)
        assertTrue(cleared.canRequestCorrection)
    }

    @Test
    fun `바텀시트를 닫으면 고른 값도 지운다`() {
        val closed = arrived.openCorrectionSheet(dayStart, now).selectCorrectionTarget("2").closeCorrectionSheet()
        assertFalse(closed.correctionSheet.isOpen)
        assertNull(closed.correctionSheet.targetId)
    }

    @Test
    fun `도착 시각 수정 승인 팝업은 시각을 바꿀 수 없다`() {
        val request = RouteIncomingArrivalRequest(
            approvalId = 201L,
            requesterId = "3",
            requesterName = "하은",
            requestedAtMillis = now,
            selectedArrivedAtMillis = now - 6 * minute,
            correction = RouteIncomingCorrection(
                targetId = "2",
                targetName = "태양",
                previousArrivedAtMillis = friendArrival,
                proposedArrivedAtMillis = now - 6 * minute
            )
        )
        val state = RouteUiState().receiveArrivalRequest(request)
        assertSame(state, state.selectIncomingArrivalTime(now - 9 * minute, now))
    }

    @Test
    fun `뷰모델은 약속 당일 범위로 바텀시트를 열고 승인되면 친구의 도착 시각을 바꾼다`() {
        val vm = RouteViewModel(arrived.copy(meetingDate = RouteTime.dayOf(now)), nowMillis = { now })
        vm.onOpenCorrectionSheet()
        val sheet = vm.uiState.value.correctionSheet
        assertTrue(sheet.isOpen)
        assertEquals(RouteTime.startOfDay(RouteTime.dayOf(now)), sheet.earliestMillis)
        assertEquals(now, sheet.latestMillis)

        vm.onSelectCorrectionTarget("2")
        vm.onSelectCorrectionTime(now - 6 * minute)
        vm.onSubmitCorrection()
        assertNotNull(vm.uiState.value.correctionRequest)

        vm.onCorrectionRequestApproved()
        val state = vm.uiState.value
        assertNull(state.correctionRequest)
        assertEquals(now - 6 * minute, state.members.first { it.id == "2" }.arrivedAtMillis)
    }

    @Test
    fun `뷰모델은 내 도착 시각 수정이 승인되면 내 도착 시각을 바꾸고 거절되면 그대로 둔다`() {
        val vm = RouteViewModel(arrived.copy(meetingDate = RouteTime.dayOf(now)), nowMillis = { now })
        vm.onOpenCorrectionSheet()
        vm.onSelectCorrectionTarget("1")
        vm.onSelectCorrectionTime(now - 15 * minute)
        vm.onSubmitCorrection()
        vm.onCorrectionRequestRejected()
        assertNull(vm.uiState.value.correctionRequest)
        assertEquals(myArrival, vm.uiState.value.members.first { it.isMe }.arrivedAtMillis)

        vm.onOpenCorrectionSheet()
        vm.onSelectCorrectionTarget("1")
        vm.onSelectCorrectionTime(now - 15 * minute)
        vm.onSubmitCorrection()
        vm.onCorrectionRequestApproved()
        val me = vm.uiState.value.members.first { it.isMe }
        assertEquals(now - 15 * minute, me.arrivedAtMillis)
        assertTrue(vm.uiState.value.moving!!.mySubtitle.startsWith(RouteTime.formatClock(now - 15 * minute)))
    }

    @Test
    fun `대기 중인 요청은 한 사람당 하나라 도착 확인과 수정 요청을 함께 보낼 수 없다`() {
        val correcting = arrived.openCorrectionSheet(dayStart, now).selectCorrectionTarget("2").submitCorrection()
        val movingWithCorrection = RouteSampleData.moving.copy(correctionRequest = correcting.correctionRequest)
        assertFalse(movingWithCorrection.canArrive())

        val waitingArrival = arrived.copy(
            arrivalRequest = RouteArrivalRequestUiState(status = RouteArrivalRequestStatus.PENDING)
        )
        assertFalse(waitingArrival.canRequestCorrection)
    }
}
