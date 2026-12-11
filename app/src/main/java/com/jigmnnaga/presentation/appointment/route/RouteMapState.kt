package com.jigmnnaga.presentation.appointment.route

import com.jigmnnaga.core.designsystem.component.map.AppMapMarker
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
 * 내 마커와 친구 마커에는 각자의 프로필 색과 프로필 사진 주소를 함께 넘긴다.
 */
internal fun RouteUiState.toMapMarkers(): List<AppMapMarker> = buildList {
    destinationPoint()?.let {
        add(AppMapMarker(DestinationMarkerId, it.latitude, it.longitude, AppMapMarkerKind.DESTINATION))
    }
    members.filter { !it.isMe }.forEach { member ->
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
                    profileImageUrl = member.profileImageUrl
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
                profileImageUrl = me?.profileImageUrl
            )
        )
    }
}

/** 지도에 그릴 경로선 좌표. 보여 줄 경로가 없거나 좌표가 없으면 빈 목록이다. */
internal fun RouteUiState.mapRoutePoints(): List<AppMapPoint> =
    mapRouteOption?.path.orEmpty().map { AppMapPoint(it.latitude, it.longitude) }
