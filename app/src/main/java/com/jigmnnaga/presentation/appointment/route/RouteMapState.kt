package com.jigmnnaga.presentation.appointment.route

import com.jigmnnaga.R
import com.jigmnnaga.core.designsystem.component.map.AppMapMarker
import com.jigmnnaga.core.designsystem.component.map.AppMapMarkerBadge
import com.jigmnnaga.core.designsystem.component.map.AppMapMarkerKind
import com.jigmnnaga.core.designsystem.component.map.AppMapPoint

internal const val DestinationMarkerId = "destination"
internal const val MyMarkerId = "me"
internal const val FriendMarkerIdPrefix = "friend-"

/** 약속 장소 좌표. 좌표를 모르면 null이라 카카오맵을 쓰지 않고 그림 지도로 보여 준다. */
internal fun RouteUiState.destinationPoint(): AppMapPoint? {
    val latitude = destinationLatitude ?: return null
    val longitude = destinationLongitude ?: return null
    return AppMapPoint(latitude, longitude)
}

/**
 * 내 위치. 출발한 뒤에는 서버로 보낸 마지막 위치이고, 그 전에는 고른 출발 위치다.
 * 어느 쪽도 모르면 null이다.
 */
internal fun RouteUiState.myMapPoint(): AppMapPoint? {
    val me = members.firstOrNull { it.isMe }
    val latitude = me?.latitude
    val longitude = me?.longitude
    if (latitude != null && longitude != null) return AppMapPoint(latitude, longitude)
    val start = startLocation
    val startLatitude = start?.latitude
    val startLongitude = start?.longitude
    if (startLatitude != null && startLongitude != null) return AppMapPoint(startLatitude, startLongitude)
    return null
}

/**
 * 지도에 올릴 마커. 약속 장소, 위치를 보낸 친구, 나 순서로 담는다.
 * 내 마커와 친구 마커에는 각자의 프로필 색과 프로필 사진 주소, 이동 중이면 이동수단과 남은 분 배지를 함께 넘긴다.
 */
internal fun RouteUiState.toMapMarkers(
    labels: RouteTravelLabels = RouteTravelLabels()
): List<AppMapMarker> = buildList {
    destinationPoint()?.let {
        add(AppMapMarker(DestinationMarkerId, it.latitude, it.longitude, AppMapMarkerKind.DESTINATION))
    }
    members.filter { !it.isMe && !it.isLocationExpired }.forEach { member ->
        val latitude = member.latitude
        val longitude = member.longitude
        if (latitude != null && longitude != null) {
            add(
                AppMapMarker(
                    id = FriendMarkerIdPrefix + member.id,
                    latitude = latitude,
                    longitude = longitude,
                    kind = AppMapMarkerKind.FRIEND,
                    profileColor = member.profileColor,
                    profileImageUrl = member.profileImageUrl,
                    badge = member.mapBadge(labels),
                    dimmed = member.hasStaleLocation
                )
            )
        }
    }
    myMapPoint()?.let {
        val me = members.firstOrNull { member -> member.isMe }
        add(
            AppMapMarker(
                id = MyMarkerId,
                latitude = it.latitude,
                longitude = it.longitude,
                kind = AppMapMarkerKind.ME,
                profileColor = me?.profileColor,
                profileImageUrl = me?.profileImageUrl,
                badge = myMapBadge(labels)
            )
        )
    }
}

/**
 * 친구 마커의 배지. 이동 중이면 이동수단 아이콘과 남은 분(아직 모르면 아이콘만), 도착했으면 체크와 "도착"이다.
 * 이동 중인데 마지막 위치가 오래됐으면 남은 분 대신 "N분 전"을 점선 배지로 보여 준다.
 * 출발 전이거나 보여 줄 것이 없으면 null이다.
 */
internal fun RouteMemberUiState.mapBadge(labels: RouteTravelLabels): AppMapMarkerBadge? = when (status) {
    RouteMemberStatus.MOVING -> if (staleMinutes != null) {
        // 마지막 위치가 오래됐으면 남은 분 대신 "N분 전"을 점선 배지로 보여 준다.
        AppMapMarkerBadge(iconRes = transport?.iconRes(), text = labels.staleAgo(staleMinutes), stale = true)
    } else {
        val icon = transport?.iconRes()
        val text = remainingMinutes?.let { labels.mapRemaining.format(it) }
        if (icon == null && text == null) null else AppMapMarkerBadge(iconRes = icon, text = text)
    }
    RouteMemberStatus.ARRIVED -> AppMapMarkerBadge(iconRes = R.drawable.check, text = labels.mapArrived)
    else -> null
}

/** 내 마커의 배지. 이동 중이면 내 이동수단과 남은 분, 도착했으면 체크와 "도착"이다. 이동 단계가 아니면 null이다. */
internal fun RouteUiState.myMapBadge(labels: RouteTravelLabels): AppMapMarkerBadge? {
    val current = moving?.takeIf { stage == RouteStage.MOVING } ?: return null
    return if (current.hasArrived) {
        AppMapMarkerBadge(iconRes = R.drawable.check, text = labels.mapArrived, emphasized = true)
    } else {
        AppMapMarkerBadge(
            iconRes = current.myTransport.iconRes(),
            text = labels.mapRemaining.format(current.remainingMinutes),
            emphasized = true
        )
    }
}

/** 지도에 그릴 경로선 좌표. 보여 줄 경로가 없거나 좌표가 없으면 빈 목록이다. */
internal fun RouteUiState.mapRoutePoints(): List<AppMapPoint> =
    mapRouteOption?.path.orEmpty().map { AppMapPoint(it.latitude, it.longitude) }
