package com.jigmnnaga.presentation.appointment.route

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteDistanceTest {
    @Test
    fun `같은 좌표 사이의 거리는 0이다`() {
        assertEquals(0.0, distanceMeters(RouteCoordinates(37.5, 127.0), 37.5, 127.0), 0.001)
    }

    @Test
    fun `위도 0_01도 차이는 약 1_1km다`() {
        assertEquals(1112.0, distanceMeters(RouteCoordinates(37.5, 127.0), 37.51, 127.0), 5.0)
    }

    @Test
    fun `경도 차이는 위도에 따라 줄어든다`() {
        val meters = distanceMeters(RouteCoordinates(37.5, 127.0), 37.5, 127.01)
        assertEquals(883.0, meters, 5.0)
    }

    @Test
    fun `출발지에서 88m는 기준 안이고 880m는 기준 밖이다`() {
        val from = RouteCoordinates(37.5, 127.0)
        assertTrue(distanceMeters(from, 37.5, 127.001) <= FAR_FROM_START_METERS)
        assertTrue(distanceMeters(from, 37.5, 127.01) > FAR_FROM_START_METERS)
    }
}
