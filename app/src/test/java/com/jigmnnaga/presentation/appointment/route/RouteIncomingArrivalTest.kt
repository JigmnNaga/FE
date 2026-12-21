package com.jigmnnaga.presentation.appointment.route

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** 다른 참여자의 도착 요청을 승인·거절하는 팝업 상태(#354). */
class RouteIncomingArrivalTest {
    private val minute = 60_000L
    private val requestedAt = 1_797_760_320_000L
    private val request = RouteIncomingArrivalRequest(
        approvalId = 101L,
        requesterId = "2",
        requesterName = "태양",
        requestedAtMillis = requestedAt
    )
    private val other = request.copy(approvalId = 102L, requesterId = "3", requesterName = "하은")

    @Test
    fun `받은 요청을 순서대로 쌓고 맨 앞 요청을 보여 준다`() {
        val state = RouteUiState().receiveArrivalRequest(request).receiveArrivalRequest(other)
        assertEquals(request, state.incomingArrivalRequest)
        assertEquals(2, state.incomingArrivalRequests.size)
    }

    @Test
    fun `같은 요청을 두 번 받으면 한 번만 쌓는다`() {
        val once = RouteUiState().receiveArrivalRequest(request)
        assertSame(once, once.receiveArrivalRequest(request.copy(requesterName = "다른 이름")))
    }

    @Test
    fun `처음 고른 도착 시각은 요청 시각이다`() {
        assertEquals(requestedAt, request.selectedArrivedAtMillis)
        assertEquals(requestedAt - 10 * minute, request.earliestArrivedAtMillis)
    }

    @Test
    fun `도착 시각은 요청 10분 전부터 지금까지만 고를 수 있다`() {
        val now = requestedAt + 3 * minute
        val state = RouteUiState().receiveArrivalRequest(request)

        val inRange = state.selectIncomingArrivalTime(requestedAt - 5 * minute, now)
        assertEquals(requestedAt - 5 * minute, inRange.incomingArrivalRequest!!.selectedArrivedAtMillis)

        val tooEarly = state.selectIncomingArrivalTime(requestedAt - 20 * minute, now)
        assertEquals(requestedAt - 10 * minute, tooEarly.incomingArrivalRequest!!.selectedArrivedAtMillis)

        val future = state.selectIncomingArrivalTime(now + 5 * minute, now)
        assertEquals(now, future.incomingArrivalRequest!!.selectedArrivedAtMillis)
    }

    @Test
    fun `요청이 없으면 시각을 골라도 그대로다`() {
        val empty = RouteUiState()
        assertSame(empty, empty.selectIncomingArrivalTime(requestedAt, requestedAt))
        assertSame(empty, empty.finishIncomingArrivalRequest())
    }

    @Test
    fun `승인하거나 거절하면 다음 요청을 보여 준다`() {
        val state = RouteUiState().receiveArrivalRequest(request).receiveArrivalRequest(other)
        val next = state.finishIncomingArrivalRequest()
        assertEquals(other, next.incomingArrivalRequest)
        assertNull(next.finishIncomingArrivalRequest().incomingArrivalRequest)
    }

    @Test
    fun `요청자가 취소하면 안내 없이 팝업을 닫는다`() {
        val closed = RouteUiState().receiveArrivalRequest(request)
            .removeIncomingArrivalRequest(101L, handledByOther = false)
        assertNull(closed.incomingArrivalRequest)
        assertFalse(closed.arrivalRequestHandledNotice)
    }

    @Test
    fun `다른 참여자가 먼저 처리하면 팝업을 닫고 안내한다`() {
        val closed = RouteUiState().receiveArrivalRequest(request).receiveArrivalRequest(other)
            .removeIncomingArrivalRequest(101L, handledByOther = true)
        assertEquals(other, closed.incomingArrivalRequest)
        assertTrue(closed.arrivalRequestHandledNotice)
    }

    @Test
    fun `없는 요청을 빼면 그대로다`() {
        val state = RouteUiState().receiveArrivalRequest(request)
        assertSame(state, state.removeIncomingArrivalRequest(999L, handledByOther = true))
    }

    @Test
    fun `시각 목록은 지금부터 요청 10분 전까지 1분 간격으로 최근 시각부터 담는다`() {
        val now = requestedAt + 2 * minute + 30_000L
        val options = arrivalTimeOptions(request.earliestArrivedAtMillis, now)
        assertEquals(requestedAt + 2 * minute, options.first())
        assertEquals(requestedAt - 10 * minute, options.last())
        assertEquals(13, options.size)
        assertTrue(options.zipWithNext().all { (a, b) -> a - b == minute })
    }

    @Test
    fun `지금이 고를 수 있는 가장 이른 시각보다 이르면 지금 한 개만 담는다`() {
        val now = requestedAt - 11 * minute
        assertEquals(listOf(now), arrivalTimeOptions(request.earliestArrivedAtMillis, now))
    }

    @Test
    fun `뷰모델은 요청을 받아 시각을 고르고 승인하면 팝업을 닫는다`() {
        val now = requestedAt + minute
        val vm = RouteViewModel(nowMillis = { now })
        vm.onArrivalRequestReceived(request)
        vm.onSelectIncomingArrivalTime(requestedAt - 2 * minute)
        assertEquals(requestedAt - 2 * minute, vm.uiState.value.incomingArrivalRequest!!.selectedArrivedAtMillis)

        vm.onApproveIncomingArrival()
        assertNull(vm.uiState.value.incomingArrivalRequest)
    }

    @Test
    fun `뷰모델은 거절·취소·먼저 처리됨을 각각 반영한다`() {
        val vm = RouteViewModel(nowMillis = { requestedAt })
        vm.onArrivalRequestReceived(request)
        vm.onRejectIncomingArrival()
        assertNull(vm.uiState.value.incomingArrivalRequest)

        vm.onArrivalRequestReceived(request)
        vm.onIncomingArrivalRequestCancelled(101L)
        assertNull(vm.uiState.value.incomingArrivalRequest)
        assertFalse(vm.uiState.value.arrivalRequestHandledNotice)

        vm.onArrivalRequestReceived(request)
        vm.onIncomingArrivalRequestHandledByOther(101L)
        assertNull(vm.uiState.value.incomingArrivalRequest)
        assertTrue(vm.uiState.value.arrivalRequestHandledNotice)

        vm.onArrivalRequestHandledNoticeShown()
        assertFalse(vm.uiState.value.arrivalRequestHandledNotice)
    }
}
