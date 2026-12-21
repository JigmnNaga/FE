package com.jigmnnaga.presentation.appointment.route

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteUiStateTest {
    private val overview = RouteSampleData.overview
    private val selecting = RouteSampleData.selecting

    @Test
    fun overviewStartsWithoutSelectionAndCannotStart() {
        assertEquals(RouteStage.OVERVIEW, overview.stage)
        assertNull(overview.selectedTransport)
        assertFalse(overview.canStart())
        assertFalse(overview.canArrive())
    }

    @Test
    fun openRouteSelectionMovesOverviewToSelect() {
        assertEquals(RouteStage.SELECT, overview.openRouteSelection().stage)
    }

    @Test
    fun openRouteSelectionKeepsOtherStages() {
        val moving = RouteSampleData.moving
        assertSame(moving, moving.openRouteSelection())
        assertSame(selecting, selecting.openRouteSelection())
    }

    @Test
    fun closeRouteSelectionReturnsToOverviewAndFoldsDetail() {
        val expanded = selecting.toggleOptionExpanded(RouteTransport.SUBWAY)
        val closed = expanded.closeRouteSelection()
        assertEquals(RouteStage.OVERVIEW, closed.stage)
        assertNull(closed.expandedTransport)
    }

    @Test
    fun closeRouteSelectionKeepsChosenTransport() {
        val chosen = selecting.selectTransport(RouteTransport.TAXI)
        assertEquals(RouteTransport.TAXI, chosen.closeRouteSelection().selectedTransport)
    }

    @Test
    fun closeRouteSelectionIgnoresOverviewAndMoving() {
        assertSame(overview, overview.closeRouteSelection())
        val moving = RouteSampleData.moving
        assertSame(moving, moving.closeRouteSelection())
    }

    @Test
    fun selectTransportSetsSelectionAndEnablesStart() {
        val chosen = selecting.selectTransport(RouteTransport.BUS)
        assertEquals(RouteTransport.BUS, chosen.selectedTransport)
        assertEquals(RouteTransport.BUS, chosen.selectedOption?.transport)
        assertTrue(chosen.canStart())
    }

    @Test
    fun selectTransportReplacesPreviousChoice() {
        val chosen = selecting.selectTransport(RouteTransport.BUS).selectTransport(RouteTransport.SUBWAY)
        assertEquals(RouteTransport.SUBWAY, chosen.selectedTransport)
    }

    @Test
    fun selectTransportIgnoresUnknownTransportAndOtherStages() {
        val withoutTaxi = selecting.copy(options = selecting.options.filter { it.transport != RouteTransport.TAXI })
        assertSame(withoutTaxi, withoutTaxi.selectTransport(RouteTransport.TAXI))
        assertSame(overview, overview.selectTransport(RouteTransport.BUS))
    }

    @Test
    fun toggleOptionExpandedOpensOneAtATime() {
        val bus = selecting.toggleOptionExpanded(RouteTransport.BUS)
        assertEquals(RouteTransport.BUS, bus.expandedTransport)
        val subway = bus.toggleOptionExpanded(RouteTransport.SUBWAY)
        assertEquals(RouteTransport.SUBWAY, subway.expandedTransport)
    }

    @Test
    fun toggleOptionExpandedFoldsWhenToggledTwice() {
        val folded = selecting
            .toggleOptionExpanded(RouteTransport.BUS)
            .toggleOptionExpanded(RouteTransport.BUS)
        assertNull(folded.expandedTransport)
    }

    @Test
    fun expandingDoesNotChangeSelection() {
        val chosen = selecting.selectTransport(RouteTransport.BUS)
        val expanded = chosen.toggleOptionExpanded(RouteTransport.TAXI)
        assertEquals(RouteTransport.BUS, expanded.selectedTransport)
        assertEquals(RouteTransport.TAXI, expanded.expandedTransport)
    }

    @Test
    fun toggleOptionExpandedIgnoresOverview() {
        assertSame(overview, overview.toggleOptionExpanded(RouteTransport.BUS))
    }

    @Test
    fun startMovingNeedsSelection() {
        assertSame(selecting, selecting.startMoving())
    }

    @Test
    fun startMovingNeedsMovingInformation() {
        val withoutMoving = selecting.selectTransport(RouteTransport.BUS).copy(moving = null)
        assertFalse(withoutMoving.canStart())
        assertSame(withoutMoving, withoutMoving.startMoving())
    }

    @Test
    fun startMovingMovesToMovingAndFoldsDetail() {
        val started = selecting
            .selectTransport(RouteTransport.BUS)
            .toggleOptionExpanded(RouteTransport.BUS)
            .startMoving()
        assertEquals(RouteStage.MOVING, started.stage)
        assertNull(started.expandedTransport)
    }

    @Test
    fun toggleMyRouteExpandedFlipsOnlyWhileMoving() {
        val moving = RouteSampleData.moving
        assertFalse(moving.isMyRouteExpanded)
        val expanded = moving.toggleMyRouteExpanded()
        assertTrue(expanded.isMyRouteExpanded)
        assertFalse(expanded.toggleMyRouteExpanded().isMyRouteExpanded)
        assertSame(overview, overview.toggleMyRouteExpanded())
    }

    @Test
    fun movingCanRequestArrivalWithoutWaitingForNearArrival() {
        assertTrue(RouteSampleData.moving.canArrive())
        assertTrue(RouteSampleData.nearArrival.canArrive())
    }

    @Test
    fun requestArrivalWaitsForApprovalInsteadOfArriving() {
        val before = RouteSampleData.moving
        val pending = before.requestArrival()
        assertTrue(pending.arrivalRequest.isPending)
        assertFalse(pending.moving!!.hasArrived)
        assertFalse(pending.canArrive())
        assertSame(pending, pending.requestArrival())
        assertEquals(before.members, pending.members)
    }

    @Test
    fun cancelledRequestCanBeSentAgainRightAway() {
        val cancelled = RouteSampleData.moving.requestArrival().cancelArrivalRequest()
        assertEquals(RouteArrivalRequestStatus.NONE, cancelled.arrivalRequest.status)
        assertTrue(cancelled.canArrive())
    }

    @Test
    fun rejectedRequestBlocksRetryUntilTheWaitEnds() {
        val rejected = RouteSampleData.moving.requestArrival().arrivalRequestRejected(60)
        assertTrue(rejected.arrivalRequest.isCoolingDown)
        assertEquals(60, rejected.arrivalRequest.retryRemainingSeconds)
        assertFalse(rejected.canArrive())

        val later = rejected.withArrivalRetryRemaining(1)
        assertEquals(1, later.arrivalRequest.retryRemainingSeconds)
        assertFalse(later.canArrive())

        val done = later.withArrivalRetryRemaining(0)
        assertEquals(RouteArrivalRequestStatus.NONE, done.arrivalRequest.status)
        assertTrue(done.canArrive())
    }

    @Test
    fun rejectionIsIgnoredWithoutPendingRequest() {
        val moving = RouteSampleData.moving
        assertSame(moving, moving.arrivalRequestRejected(60))
        assertSame(moving, moving.cancelArrivalRequest())
        assertSame(moving, moving.arrivalRequestApproved())
    }

    @Test
    fun cannotRequestArrivalWithoutAnotherMemberToApprove() {
        val alone = RouteSampleData.moving.let { state -> state.copy(members = state.members.filter { it.isMe }) }
        assertFalse(alone.hasArrivalApprover)
        assertFalse(alone.canArrive())
        assertSame(alone, alone.requestArrival())
    }

    @Test
    fun cannotRequestArrivalAfterArrivingOrWhenSharingEnded() {
        assertFalse(RouteSampleData.arrived.canArrive())
        assertFalse(RouteSampleData.moving.copy(locationSharingEnded = true).canArrive())
    }

    @Test
    fun gpsArrivalKeepsPendingRequestForArrivalTimeCheck() {
        val checking = RouteSampleData.moving.requestArrival().forceArrive()
        assertTrue(checking.moving!!.hasArrived)
        assertTrue(checking.arrivalRequest.isPending)
        assertTrue(checking.showsArrivalTimeCheck)
        assertFalse(RouteSampleData.moving.requestArrival().showsArrivalTimeCheck)
    }

    @Test
    fun approvedRequestEnds() {
        val approved = RouteSampleData.moving.requestArrival().arrivalRequestApproved()
        assertEquals(RouteArrivalRequestStatus.NONE, approved.arrivalRequest.status)
    }

    @Test
    fun locationPermissionGrantedByDefaultSoNoPermissionScreenShows() {
        assertTrue(RouteSampleData.moving.locationPermissionGranted)
        assertFalse(RouteSampleData.moving.needsLocationPermission)
    }

    @Test
    fun noPermissionScreenShowsOnlyWhileMovingWithoutPermission() {
        assertTrue(RouteSampleData.moving.copy(locationPermissionGranted = false).needsLocationPermission)
        assertFalse(overview.copy(locationPermissionGranted = false).needsLocationPermission)
        assertFalse(selecting.copy(locationPermissionGranted = false).needsLocationPermission)
    }

    @Test
    fun noPermissionScreenDoesNotShowAfterArrival() {
        assertFalse(RouteSampleData.arrived.copy(locationPermissionGranted = false).needsLocationPermission)
    }

    @Test
    fun startIsBlockedWhenTodayIsNotTheMeetingDay() {
        val chosen = selecting.selectTransport(RouteTransport.BUS)
        assertTrue(chosen.canStart())
        assertFalse(chosen.copy(departureOpen = false).canStart())
    }

    @Test
    fun startIsOpenByDefaultWhenMeetingDateIsUnknown() {
        assertNull(overview.meetingDate)
        assertTrue(overview.departureOpen)
    }


    private fun withCandidates(): RouteUiState {
        val bus = selecting.options.first { it.transport == RouteTransport.BUS }
        val candidates = listOf(
            bus.copy(durationMinutes = 35, durationLabel = "35분", candidateTag = "가장 빠름"),
            bus.copy(durationMinutes = 38, durationLabel = "38분", candidateTag = "버스+지하철"),
            bus.copy(durationMinutes = 42, durationLabel = "42분", candidateTag = "환승 1회")
        )
        val row = candidates.first().copy(candidates = candidates, candidateIndex = 0)
        return selecting.copy(options = selecting.options.map { if (it.transport == RouteTransport.BUS) row else it })
    }

    @Test
    fun selectCandidateReplacesRowWithChosenCandidateAndSelectsTransport() {
        val chosen = withCandidates().selectCandidate(RouteTransport.BUS, 1)

        val row = chosen.options.first { it.transport == RouteTransport.BUS }
        assertEquals(1, row.candidateIndex)
        assertEquals(38, row.durationMinutes)
        assertEquals(3, row.candidates.size)
        assertEquals(RouteTransport.BUS, chosen.selectedTransport)
        assertEquals(38, chosen.selectedOption?.durationMinutes)
    }

    @Test
    fun selectCandidateCanGoBackToFirstCandidate() {
        val back = withCandidates().selectCandidate(RouteTransport.BUS, 2).selectCandidate(RouteTransport.BUS, 0)

        assertEquals(0, back.selectedOption?.candidateIndex)
        assertEquals(35, back.selectedOption?.durationMinutes)
    }

    @Test
    fun selectCandidateIgnoresBadIndexMissingCandidatesAndOtherStages() {
        val state = withCandidates()
        assertSame(state, state.selectCandidate(RouteTransport.BUS, 3))
        assertSame(state, state.selectCandidate(RouteTransport.BUS, -1))
        assertSame(state, state.selectCandidate(RouteTransport.SUBWAY, 0))
        assertSame(overview, overview.selectCandidate(RouteTransport.BUS, 0))
    }
}
