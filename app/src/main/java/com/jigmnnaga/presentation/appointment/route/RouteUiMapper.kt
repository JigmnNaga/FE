package com.jigmnnaga.presentation.appointment.route

import com.jigmnnaga.domain.model.AppointmentDetail
import com.jigmnnaga.domain.model.AppointmentMember
import com.jigmnnaga.domain.model.AppointmentMemberRole
import com.jigmnnaga.domain.model.AppointmentTravelMode
import com.jigmnnaga.domain.model.MemberDepartureStatus
import com.jigmnnaga.presentation.appointment.detail.placeSummary

/** 이동 경로 화면 멤버 카드에 보여 줄 문구. */
data class RouteMemberLabels(
    val notStarted: String,
    val waiting: String,
    val setRoute: String
)

/**
 * 약속 상세로 이동 경로 화면(ROU-001) 상태를 만든다.
 * 제목, 멤버 요약, 약속 시각, 약속 장소, 멤버 목록은 약속 상세 값이다. 경로 선택지와 도착 예정 시각은
 * 출발 위치를 고른 뒤 이동 API로 받아 오므로 처음에는 비어 있다.
 * 서버 응답에는 내 멤버 ID가 없을 수 있어서, [myMemberId]를 알 수 없으면 방장일 때만 방장 멤버를 "나"로 본다.
 * 친구 카드는 약속 상세가 알려 준 출발 상태(출발 전·이동 중·도착)로 처음부터 맞게 그린다.
 * 내 카드는 이 화면의 단계가 정하므로 항상 출발 전으로 시작한다. 이미 출발했거나 도착했다면([RouteUiState.myDepartureStatus])
 * [RouteViewModel]이 화면을 열 때 서버에서 이동 경로를 받아 그 상태로 되돌린다.
 */
internal fun AppointmentDetail.toRouteUiState(
    memberSummary: String,
    labels: RouteMemberLabels,
    myMemberId: Long?,
    travelLabels: RouteTravelLabels = RouteTravelLabels()
): RouteUiState {
    val isMeOf: (AppointmentMember) -> Boolean = { member ->
        if (myMemberId != null) {
            member.memberId == myMemberId
        } else {
            myRole == AppointmentMemberRole.HOST && member.role == AppointmentMemberRole.HOST
        }
    }
    val routeMembers = members.map { member ->
        val isMe = isMeOf(member)
        val planned = if (isMe) null else member.travelMode?.toRouteTransport()
        val status = if (isMe) RouteMemberStatus.NOT_STARTED else member.departureStatus.toRouteStatus()
        RouteMemberUiState(
            id = member.memberId.toString(),
            name = member.nickname,
            isMe = isMe,
            status = status,
            statusLabel = if (status == RouteMemberStatus.NOT_STARTED) labels.notStarted else null,
            profileColor = member.profileColor,
            profileImageUrl = member.profileImageUrl,
            description = when {
                isMe -> labels.setRoute
                status == RouteMemberStatus.MOVING -> travelLabels.friendMovingText(planned)
                status == RouteMemberStatus.ARRIVED -> travelLabels.friendArrived
                else -> labels.waiting
            },
            transport = if (status == RouteMemberStatus.MOVING) planned else null,
            plannedTransport = planned
        )
    }.sortedByDescending { it.isMe }

    val destination = destinationCoordinates()

    return RouteUiState(
        appointmentTitle = title,
        memberSummary = memberSummary,
        destinationName = placeSummary().orEmpty(),
        destinationLatitude = destination?.first,
        destinationLongitude = destination?.second,
        meetingTimeLabel = RouteTime.formatClockText(confirmedTime),
        meetingDate = confirmedDate,
        members = routeMembers,
        myDepartureStatus = myDepartureStatus,
        myPlannedTransport = myTravelMode?.toRouteTransport(),
        myDepartedAt = members.firstOrNull(isMeOf)?.departedAt,
        myArrivedAt = members.firstOrNull(isMeOf)?.arrivedAt,
        locationSharingEnded = locationSharingEnded
    )
}

/**
 * 서버가 이동 경로의 도착지로 쓰는 좌표와 같은 값. 세부 장소 좌표가 있으면 그것을, 없으면 확정된 장소 좌표를 쓴다.
 * 어느 쪽도 좌표가 없으면 null이다.
 */
private fun AppointmentDetail.destinationCoordinates(): Pair<Double, Double>? {
    val detail = detailPlace
    val detailLat = detail?.latitude
    val detailLng = detail?.longitude
    if (detailLat != null && detailLng != null) return detailLat to detailLng
    val place = confirmedLocation
    val placeLat = place?.latitude
    val placeLng = place?.longitude
    if (placeLat != null && placeLng != null) return placeLat to placeLng
    return null
}

private fun MemberDepartureStatus.toRouteStatus(): RouteMemberStatus = when (this) {
    MemberDepartureStatus.DEPARTED -> RouteMemberStatus.MOVING
    MemberDepartureStatus.ARRIVED -> RouteMemberStatus.ARRIVED
    MemberDepartureStatus.BEFORE_DEPARTURE, MemberDepartureStatus.UNKNOWN -> RouteMemberStatus.NOT_STARTED
}

private fun AppointmentTravelMode.toRouteTransport(): RouteTransport? = when (this) {
    AppointmentTravelMode.BUS -> RouteTransport.BUS
    AppointmentTravelMode.SUBWAY -> RouteTransport.SUBWAY
    AppointmentTravelMode.TAXI -> RouteTransport.TAXI
    AppointmentTravelMode.OTHER -> null
}
