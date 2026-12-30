package com.jigmnnaga.presentation.appointment.route

import com.jigmnnaga.R
import com.jigmnnaga.core.designsystem.component.map.AppMapMarkerKind
import com.jigmnnaga.core.designsystem.component.map.AppMapPoint
import com.jigmnnaga.domain.model.TravelCoordinate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RouteMapStateTest {

    private fun member(
        id: String,
        name: String,
        isMe: Boolean = false,
        latitude: Double? = null,
        longitude: Double? = null,
        profileColor: String? = null,
        profileImageUrl: String? = null
    ) = RouteMemberUiState(
        id = id,
        name = name,
        isMe = isMe,
        description = "",
        latitude = latitude,
        longitude = longitude,
        profileColor = profileColor,
        profileImageUrl = profileImageUrl
    )

    private fun option(path: List<TravelCoordinate>) = RouteOptionUiState(
        transport = RouteTransport.BUS,
        title = "버스",
        durationLabel = "20분",
        summary = "",
        path = path
    )

    @Test
    fun `약속 장소 좌표가 없으면 지도 지점도 없다`() {
        val state = RouteUiState(destinationLatitude = 37.5)

        assertNull(state.destinationPoint())
        assertEquals(emptyList<Any>(), state.toMapMarkers())
    }

    @Test
    fun `약속 장소 좌표가 있으면 도착지 마커를 만든다`() {
        val state = RouteUiState(destinationLatitude = 37.5, destinationLongitude = 127.0)

        val markers = state.toMapMarkers()

        assertEquals(1, markers.size)
        assertEquals(DestinationMarkerId, markers[0].id)
        assertEquals(AppMapMarkerKind.DESTINATION, markers[0].kind)
        assertEquals(37.5, markers[0].latitude, 0.0)
        assertEquals(127.0, markers[0].longitude, 0.0)
    }

    @Test
    fun `위치를 보낸 친구만 마커가 되고 그 친구의 프로필을 담는다`() {
        val state = RouteUiState(
            destinationLatitude = 37.5,
            destinationLongitude = 127.0,
            members = listOf(
                member(
                    "2", "태양", latitude = 37.51, longitude = 127.01,
                    profileColor = "PEACH", profileImageUrl = "https://example.com/sun.png"
                ),
                member("3", "하은")
            )
        )

        val friends = state.toMapMarkers().filter { it.kind == AppMapMarkerKind.FRIEND }

        assertEquals(1, friends.size)
        assertEquals(FriendMarkerIdPrefix + "2", friends[0].id)
        assertEquals("PEACH", friends[0].profileColor)
        assertEquals("https://example.com/sun.png", friends[0].profileImageUrl)
    }

    @Test
    fun `내 좌표가 있으면 내 마커는 그 좌표를 쓴다`() {
        val state = RouteUiState(
            members = listOf(
                member(
                    "1", "나", isMe = true, latitude = 37.4, longitude = 127.2,
                    profileColor = "SAGE", profileImageUrl = "https://example.com/me.png"
                )
            ),
            startLocation = RouteStartLocation("s", RouteStartKind.BASIC, "집", latitude = 37.0, longitude = 127.0)
        )

        assertEquals(AppMapPoint(37.4, 127.2), state.myMapPoint())
        val me = state.toMapMarkers().single { it.kind == AppMapMarkerKind.ME }
        assertEquals("SAGE", me.profileColor)
        assertEquals("https://example.com/me.png", me.profileImageUrl)
        assertEquals(37.4, me.latitude, 0.0)
    }

    @Test
    fun `내 좌표가 없으면 고른 출발 위치를 내 위치로 쓴다`() {
        val state = RouteUiState(
            members = listOf(member("1", "나", isMe = true)),
            startLocation = RouteStartLocation("s", RouteStartKind.BASIC, "집", latitude = 37.0, longitude = 127.0)
        )

        assertEquals(AppMapPoint(37.0, 127.0), state.myMapPoint())
    }

    @Test
    fun `내 좌표도 출발 위치도 없으면 내 위치는 없다`() {
        val state = RouteUiState(members = listOf(member("1", "나", isMe = true)))

        assertNull(state.myMapPoint())
        assertEquals(0, state.toMapMarkers().count { it.kind == AppMapMarkerKind.ME })
    }

    @Test
    fun `경로선은 보여 줄 옵션의 좌표를 그대로 옮긴다`() {
        val state = RouteUiState(
            options = listOf(option(listOf(TravelCoordinate(37.0, 127.0), TravelCoordinate(37.1, 127.1)))),
            selectedTransport = RouteTransport.BUS
        )

        assertEquals(
            listOf(AppMapPoint(37.0, 127.0), AppMapPoint(37.1, 127.1)),
            state.mapRoutePoints()
        )
    }

    @Test
    fun `보여 줄 경로가 없으면 경로선도 비어 있다`() {
        assertEquals(emptyList<AppMapPoint>(), RouteUiState().mapRoutePoints())
    }

    private fun movingFriend(
        status: RouteMemberStatus,
        transport: RouteTransport? = null,
        remainingMinutes: Int? = null
    ) = member("2", "태양", latitude = 37.51, longitude = 127.01).copy(
        status = status,
        transport = transport,
        remainingMinutes = remainingMinutes
    )

    private fun friendBadge(friend: RouteMemberUiState) =
        RouteUiState(members = listOf(friend)).toMapMarkers().single { it.kind == AppMapMarkerKind.FRIEND }.badge

    @Test
    fun `이동 중인 친구 마커에는 이동수단 아이콘과 남은 분 배지를 담는다`() {
        val badge = friendBadge(movingFriend(RouteMemberStatus.MOVING, RouteTransport.SUBWAY, 12))

        assertEquals(RouteTransport.SUBWAY.iconRes(), badge?.iconRes)
        assertEquals("12분 후 도착", badge?.text)
        assertEquals(false, badge?.emphasized)
    }

    @Test
    fun `남은 분을 아직 모르는 이동 중 친구는 아이콘만 담는다`() {
        val badge = friendBadge(movingFriend(RouteMemberStatus.MOVING, RouteTransport.BUS))

        assertEquals(RouteTransport.BUS.iconRes(), badge?.iconRes)
        assertNull(badge?.text)
    }

    @Test
    fun `이동수단도 남은 분도 모르는 이동 중 친구는 배지가 없다`() {
        assertNull(friendBadge(movingFriend(RouteMemberStatus.MOVING)))
    }

    @Test
    fun `도착한 친구 마커에는 체크와 도착 배지를 담는다`() {
        val badge = friendBadge(movingFriend(RouteMemberStatus.ARRIVED))

        assertEquals(R.drawable.check, badge?.iconRes)
        assertEquals("도착", badge?.text)
    }

    @Test
    fun `출발 전 친구 마커에는 배지가 없다`() {
        assertNull(friendBadge(movingFriend(RouteMemberStatus.NOT_STARTED)))
    }

    private fun movingState(hasArrived: Boolean, remainingMinutes: Int) = RouteUiState(
        stage = RouteStage.MOVING,
        members = listOf(member("1", "나", isMe = true, latitude = 37.4, longitude = 127.2)),
        moving = RouteMovingUiState(
            myTransport = RouteTransport.BUS,
            myTitle = "",
            myMapLabel = "",
            mySubtitle = "",
            routeTotalLabel = "",
            steps = emptyList(),
            footnote = "",
            timeSummary = RouteTimeSummaryUiState(
                startCaption = "", startTime = "", startNote = "",
                endCaption = "", endTime = "", endNote = ""
            ),
            hasArrived = hasArrived,
            remainingMinutes = remainingMinutes
        )
    )

    @Test
    fun `이동 중인 내 마커에는 내 이동수단과 남은 분을 진한 배지로 담는다`() {
        val me = movingState(hasArrived = false, remainingMinutes = 25)
            .toMapMarkers().single { it.kind == AppMapMarkerKind.ME }

        assertEquals(RouteTransport.BUS.iconRes(), me.badge?.iconRes)
        assertEquals("25분 후 도착", me.badge?.text)
        assertEquals(true, me.badge?.emphasized)
    }

    @Test
    fun `도착한 내 마커에는 체크와 도착 배지를 담는다`() {
        val me = movingState(hasArrived = true, remainingMinutes = 0)
            .toMapMarkers().single { it.kind == AppMapMarkerKind.ME }

        assertEquals(R.drawable.check, me.badge?.iconRes)
        assertEquals("도착", me.badge?.text)
    }

    @Test
    fun `이동 단계가 아니면 내 마커에는 배지가 없다`() {
        val state = RouteUiState(
            members = listOf(member("1", "나", isMe = true, latitude = 37.4, longitude = 127.2))
        )

        assertNull(state.toMapMarkers().single { it.kind == AppMapMarkerKind.ME }.badge)
    }

    @Test
    fun `내 좌표 대신 출발 위치를 써도 내 마커에는 내 프로필을 담는다`() {
        val state = RouteUiState(
            members = listOf(member("1", "나", isMe = true, profileColor = "LIME")),
            startLocation = RouteStartLocation("s", RouteStartKind.BASIC, "집", latitude = 37.0, longitude = 127.0)
        )

        val me = state.toMapMarkers().single { it.kind == AppMapMarkerKind.ME }

        assertEquals(37.0, me.latitude, 0.0)
        assertEquals("LIME", me.profileColor)
        assertNull(me.profileImageUrl)
    }

    // ---- 오래된 위치("N분 전 위치") ----

    private fun staleFriend(minutes: Int?, status: RouteMemberStatus = RouteMemberStatus.MOVING) =
        movingFriend(status, RouteTransport.SUBWAY, 12).copy(staleMinutes = minutes)

    private fun friendMarker(friend: RouteMemberUiState) =
        RouteUiState(members = listOf(friend)).toMapMarkers().singleOrNull { it.kind == AppMapMarkerKind.FRIEND }

    @Test
    fun `오래된 위치의 이동 중 친구는 남은 분 대신 N분 전을 점선 배지로 담고 흐리게 그린다`() {
        val marker = friendMarker(staleFriend(12))!!

        assertEquals("12분 전", marker.badge?.text)
        assertEquals(RouteTransport.SUBWAY.iconRes(), marker.badge?.iconRes)
        assertEquals(true, marker.badge?.stale)
        assertEquals(true, marker.dimmed)
    }

    @Test
    fun `60분이 넘은 위치는 N시간 전으로 담는다`() {
        assertEquals("1시간 전", friendMarker(staleFriend(75))!!.badge?.text)
        assertEquals("1시간 전", friendMarker(staleFriend(60))!!.badge?.text)
        assertEquals("59분 전", friendMarker(staleFriend(59))!!.badge?.text)
    }

    @Test
    fun `오래되지 않은 친구는 원래 배지로 그리고 흐리게 하지 않는다`() {
        val marker = friendMarker(staleFriend(null))!!

        assertEquals("12분 후 도착", marker.badge?.text)
        assertEquals(false, marker.badge?.stale)
        assertEquals(false, marker.dimmed)
    }

    @Test
    fun `도착한 친구는 위치가 오래돼도 도착 배지 그대로 흐리게 하지 않는다`() {
        val marker = friendMarker(staleFriend(30, RouteMemberStatus.ARRIVED))!!

        assertEquals("도착", marker.badge?.text)
        assertEquals(false, marker.dimmed)
    }

    @Test
    fun `서버가 보관하는 2시간이 지난 위치는 지도에서 마커를 뺀다`() {
        assertNull(friendMarker(staleFriend(120)))
        assertEquals("1시간 전", friendMarker(staleFriend(119))!!.badge?.text)
    }

    @Test
    fun `위치가 오래됐다는 판단은 3분부터이고 시각을 모르거나 시계가 어긋나면 하지 않는다`() {
        val updated = RouteTime.parseServer("2026-11-20T16:00:00")!!

        assertNull(staleMinutesOf(updated, updated + RouteTime.minutesToMillis(2) + 59_000L))
        assertEquals(3, staleMinutesOf(updated, updated + RouteTime.minutesToMillis(3)))
        assertNull(staleMinutesOf(null, updated))
        assertNull(staleMinutesOf(updated, updated - RouteTime.minutesToMillis(10)))
    }

    @Test
    fun `지도 말풍선의 남은 시간 문구는 몇 분 뒤에 도착하는지 보여 준다`() {
        assertEquals("66분 후 도착", RouteTravelLabels().mapRemaining.format(66))
        assertEquals("0분 후 도착", RouteTravelLabels().mapRemaining.format(0))
    }

    @Test
    fun `이동 중 친구 카드 문구는 마지막 위치와 경과 시간을 함께 보여 준다`() {
        assertEquals("마지막 위치 · 12분 전", RouteTravelLabels().staleCardLine(12))
        assertEquals("마지막 위치 · 2시간 전", RouteTravelLabels().staleCardLine(125))
    }
}
