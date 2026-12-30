package com.jigmnnaga.presentation.appointment.route

import com.jigmnnaga.domain.model.MemberDepartureStatus
import com.jigmnnaga.domain.model.AppointmentTravelMode
import com.jigmnnaga.domain.model.AppointmentAttendanceStatus
import com.jigmnnaga.domain.model.AppointmentDateSelectionType
import com.jigmnnaga.domain.model.AppointmentDetail
import com.jigmnnaga.domain.model.AppointmentDetailPlace
import com.jigmnnaga.domain.model.AppointmentLocation
import com.jigmnnaga.domain.model.AppointmentMember
import com.jigmnnaga.domain.model.AppointmentMemberRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteUiMapperTest {

    private val labels = RouteMemberLabels(
        notStarted = "미출발",
        waiting = "아직 출발 전이에요",
        setRoute = "이동 경로를 설정해주세요."
    )

    private fun member(id: Long, name: String, role: AppointmentMemberRole = AppointmentMemberRole.MEMBER) =
        AppointmentMember(id, name, null, role, false, AppointmentAttendanceStatus.PENDING, null)

    private fun detail(myRole: AppointmentMemberRole? = AppointmentMemberRole.HOST) = AppointmentDetail(
        appointmentId = 7L,
        title = "중간고사 카공 모임",
        canceled = false,
        dateSelectionType = AppointmentDateSelectionType.MULTIPLE,
        candidateDates = listOf("2026-11-20"),
        candidateLocations = emptyList(),
        responseDeadline = null,
        inviteUrl = null,
        confirmed = true,
        confirmedDate = "2026-11-20",
        confirmedTime = "15:00",
        confirmedLocation = AppointmentLocation(3L, "강남역", null, null, null, null),
        detailPlace = AppointmentDetailPlace("카공카페", null, null, null),
        myRole = myRole,
        myAttendanceStatus = AppointmentAttendanceStatus.PENDING,
        myNotificationEnabled = false,
        myTravelMode = null,
        joinedCount = 3,
        scheduleSubmittedCount = 2,
        members = listOf(
            member(1L, "나", AppointmentMemberRole.HOST),
            member(2L, "태양"),
            member(3L, "하은")
        )
    )

    @Test
    fun `제목과 멤버 요약과 약속 장소는 약속 상세 값으로 채운다`() {
        val state = detail().toRouteUiState("3명", labels, myMemberId = 1L)

        assertEquals("중간고사 카공 모임", state.appointmentTitle)
        assertEquals("3명", state.memberSummary)
        assertEquals("강남역 · 카공카페", state.destinationName)
        assertEquals(RouteStage.OVERVIEW, state.stage)
    }

    @Test
    fun `내 멤버 ID가 같은 멤버가 나이고 맨 앞에 온다`() {
        val state = detail(AppointmentMemberRole.MEMBER).toRouteUiState("3명", labels, myMemberId = 3L)

        assertEquals(listOf("3", "1", "2"), state.members.map { it.id })
        assertEquals(listOf(true, false, false), state.members.map { it.isMe })
    }

    @Test
    fun `내 멤버 ID를 모르면 방장일 때만 방장이 나이다`() {
        val asHost = detail(AppointmentMemberRole.HOST).toRouteUiState("3명", labels, myMemberId = null)
        assertEquals("1", asHost.members.single { it.isMe }.id)

        val asMember = detail(AppointmentMemberRole.MEMBER).toRouteUiState("3명", labels, myMemberId = null)
        assertTrue(asMember.members.none { it.isMe })
    }

    @Test
    fun `나는 경로 설정 안내를, 다른 멤버는 출발 전 안내를 보여 준다`() {
        val state = detail().toRouteUiState("3명", labels, myMemberId = 1L)

        val me = state.members.first { it.isMe }
        assertEquals("이동 경로를 설정해주세요.", me.description)
        assertEquals("미출발", me.statusLabel)
        val other = state.members.first { !it.isMe }
        assertEquals("아직 출발 전이에요", other.description)
        assertFalse(other.isMe)
        assertTrue(state.members.all { it.status == RouteMemberStatus.NOT_STARTED })
    }

    @Test
    fun `경로 선택지와 이동 정보는 출발 위치를 고른 뒤 서버에서 받으므로 처음에는 비어 있다`() {
        val state = detail().toRouteUiState("3명", labels, myMemberId = 1L)

        assertTrue(state.options.isEmpty())
        assertEquals(null, state.moving)
        assertEquals("", state.destinationEstimateTitle)
    }

    @Test
    fun `약속 시각은 확정된 시간을 오전 오후 문구로 보여 준다`() {
        val state = detail().toRouteUiState("3명", labels, myMemberId = 1L)

        assertEquals(RouteTime.formatClockText("15:00"), state.meetingTimeLabel)
        assertTrue(state.meetingTimeLabel.endsWith("3:00"))
    }

    @Test
    fun `약속 확정 날짜를 이동 화면 상태에 담는다`() {
        val state = detail().toRouteUiState("3명", labels, myMemberId = 1L)

        assertEquals("2026-11-20", state.meetingDate)
    }


    private fun withStatuses(vararg statuses: Pair<Long, MemberDepartureStatus>): AppointmentDetail {
        val base = detail()
        val byId = statuses.toMap()
        return base.copy(
            members = base.members.map {
                it.copy(
                    departureStatus = byId[it.memberId] ?: MemberDepartureStatus.BEFORE_DEPARTURE,
                    travelMode = if (it.memberId == 2L) AppointmentTravelMode.SUBWAY else null
                )
            }
        )
    }

    @Test
    fun `출발한 친구는 이동 중으로 이동수단과 함께 그린다`() {
        val state = withStatuses(2L to MemberDepartureStatus.DEPARTED)
            .toRouteUiState("3명", labels, myMemberId = 1L)

        val friend = state.members.single { it.id == "2" }
        assertEquals(RouteMemberStatus.MOVING, friend.status)
        assertEquals(null, friend.statusLabel)
        assertEquals("지하철로 이동 중", friend.description)
        assertEquals(RouteTransport.SUBWAY, friend.transport)
        assertEquals(RouteMemberStatus.NOT_STARTED, state.members.single { it.id == "3" }.status)
    }

    @Test
    fun `도착한 친구는 도착 완료로 그린다`() {
        val state = withStatuses(3L to MemberDepartureStatus.ARRIVED)
            .toRouteUiState("3명", labels, myMemberId = 1L)

        val friend = state.members.single { it.id == "3" }
        assertEquals(RouteMemberStatus.ARRIVED, friend.status)
        assertEquals("도착 완료", friend.description)
        assertEquals(null, friend.statusLabel)
    }

    @Test
    fun `출발 상태를 모르는 친구는 출발 전으로 둔다`() {
        val state = withStatuses(2L to MemberDepartureStatus.UNKNOWN)
            .toRouteUiState("3명", labels, myMemberId = 1L)

        val friend = state.members.single { it.id == "2" }
        assertEquals(RouteMemberStatus.NOT_STARTED, friend.status)
        assertEquals("미출발", friend.statusLabel)
        assertEquals("아직 출발 전이에요", friend.description)
    }

    @Test
    fun `내 카드는 서버의 출발 상태와 상관없이 출발 전으로 시작한다`() {
        val state = withStatuses(1L to MemberDepartureStatus.DEPARTED)
            .toRouteUiState("3명", labels, myMemberId = 1L)

        val me = state.members.single { it.isMe }
        assertEquals(RouteMemberStatus.NOT_STARTED, me.status)
        assertEquals("이동 경로를 설정해주세요.", me.description)
    }

    @Test
    fun `약속 장소 좌표는 상세 장소를 우선 쓴다`() {
        val base = detail()
        val withBoth = base.copy(
            confirmedLocation = AppointmentLocation(3L, "강남역", null, null, 37.1, 127.1),
            detailPlace = AppointmentDetailPlace("카공카페", null, 37.2, 127.2)
        )

        val state = withBoth.toRouteUiState("3명", labels, myMemberId = 1L)

        assertEquals(37.2, state.destinationLatitude!!, 0.0)
        assertEquals(127.2, state.destinationLongitude!!, 0.0)
    }

    @Test
    fun `상세 장소 좌표가 없으면 확정 장소 좌표를 쓴다`() {
        val fallback = detail().copy(
            confirmedLocation = AppointmentLocation(3L, "강남역", null, null, 37.1, 127.1),
            detailPlace = AppointmentDetailPlace("카공카페", null, null, null)
        )

        val state = fallback.toRouteUiState("3명", labels, myMemberId = 1L)

        assertEquals(37.1, state.destinationLatitude!!, 0.0)
        assertEquals(127.1, state.destinationLongitude!!, 0.0)
    }

    @Test
    fun `어느 장소에도 좌표가 없으면 약속 장소 좌표는 비어 있다`() {
        val state = detail().toRouteUiState("3명", labels, myMemberId = 1L)

        assertNull(state.destinationLatitude)
        assertNull(state.destinationLongitude)
    }

    @Test
    fun `약속 상세가 알려 준 내 출발 상태와 이동수단과 도착 시각을 이동 화면 상태에 담는다`() {
        val base = detail()
        val withMe = base.copy(
            myDepartureStatus = MemberDepartureStatus.ARRIVED,
            myTravelMode = AppointmentTravelMode.TAXI,
            members = base.members.map {
                if (it.memberId == 1L) it.copy(arrivedAt = "2026-11-20T16:10:00") else it
            }
        )

        val state = withMe.toRouteUiState("3명", labels, myMemberId = 1L)

        assertEquals(MemberDepartureStatus.ARRIVED, state.myDepartureStatus)
        assertEquals(RouteTransport.TAXI, state.myPlannedTransport)
        assertEquals("2026-11-20T16:10:00", state.myArrivedAt)
        assertTrue(state.needsRestore)
    }

    @Test
    fun `약속 상세가 알려 준 내 출발 시각을 이동 화면 상태에 담는다`() {
        val base = detail()
        val withMe = base.copy(
            myDepartureStatus = MemberDepartureStatus.DEPARTED,
            members = base.members.map {
                if (it.memberId == 1L) it.copy(departedAt = "2026-11-20T15:40:00") else it
            }
        )

        val state = withMe.toRouteUiState("3명", labels, myMemberId = 1L)

        assertEquals("2026-11-20T15:40:00", state.myDepartedAt)
    }

    @Test
    fun `출발 전이거나 상태를 모르면 복원이 필요 없다`() {
        val state = detail().toRouteUiState("3명", labels, myMemberId = 1L)

        assertEquals(MemberDepartureStatus.UNKNOWN, state.myDepartureStatus)
        assertFalse(state.needsRestore)
    }
}
