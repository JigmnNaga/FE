package com.jigmnnaga.presentation.appointment.route

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** 현재 위치가 출발지에서 이만큼(미터) 넘게 떨어져 있으면 출발 전에 한 번 더 확인한다. */
const val FAR_FROM_START_METERS = 300.0

private const val EARTH_RADIUS_METERS = 6_371_000.0

/** 두 좌표 사이의 직선 거리(미터). 지구를 구로 보고 계산하며, 수백 미터 단위 비교에는 충분하다. */
fun distanceMeters(from: RouteCoordinates, toLatitude: Double, toLongitude: Double): Double {
    val lat1 = Math.toRadians(from.latitude)
    val lat2 = Math.toRadians(toLatitude)
    val dLat = lat2 - lat1
    val dLon = Math.toRadians(toLongitude - from.longitude)
    val a = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)
    return 2 * EARTH_RADIUS_METERS * asin(sqrt(a))
}
