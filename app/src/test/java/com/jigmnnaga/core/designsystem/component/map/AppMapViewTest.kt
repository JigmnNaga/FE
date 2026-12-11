package com.jigmnnaga.core.designsystem.component.map

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppMapViewTest {

    @Test
    fun `앱 키가 비어 있으면 지도를 쓸 수 없다`() {
        assertFalse(isMapSupported(""))
        assertFalse(isMapSupported("   "))
    }

    @Test
    fun `앱 키가 있으면 지도를 쓸 수 있다`() {
        assertTrue(isMapSupported("test-key"))
    }

    @Test
    fun `점이 없으면 카메라를 움직이지 않는다`() {
        assertEquals(AppMapCameraTarget.None, cameraTargetOf(emptyList()))
    }

    @Test
    fun `점이 하나면 그 점을 가운데에 둔다`() {
        val point = AppMapPoint(37.5, 127.0)

        assertEquals(AppMapCameraTarget.Center(point), cameraTargetOf(listOf(point)))
    }

    @Test
    fun `같은 좌표만 여러 개면 한 점으로 보고 가운데에 둔다`() {
        val point = AppMapPoint(37.5, 127.0)

        assertEquals(AppMapCameraTarget.Center(point), cameraTargetOf(listOf(point, point, point)))
    }

    @Test
    fun `서로 다른 점이 둘 이상이면 모두 보이게 맞춘다`() {
        val a = AppMapPoint(37.5, 127.0)
        val b = AppMapPoint(37.6, 127.1)

        assertEquals(AppMapCameraTarget.Fit(listOf(a, b)), cameraTargetOf(listOf(a, b, a)))
    }

    @Test
    fun `프로필 사진 주소는 비어 있는 것을 빼고 중복 없이 모은다`() {
        val markers = listOf(
            AppMapMarker("a", 37.5, 127.0, AppMapMarkerKind.ME, profileImageUrl = "https://example.com/a.png"),
            AppMapMarker("b", 37.5, 127.0, AppMapMarkerKind.FRIEND, profileImageUrl = "https://example.com/a.png"),
            AppMapMarker("c", 37.5, 127.0, AppMapMarkerKind.FRIEND, profileImageUrl = "  "),
            AppMapMarker("d", 37.5, 127.0, AppMapMarkerKind.FRIEND, profileImageUrl = null),
            AppMapMarker("e", 37.5, 127.0, AppMapMarkerKind.FRIEND, profileImageUrl = "https://example.com/e.png")
        )

        assertEquals(
            listOf("https://example.com/a.png", "https://example.com/e.png"),
            markers.profileImageUrls()
        )
    }

    @Test
    fun `마커가 없으면 프로필 사진 주소도 없다`() {
        assertEquals(emptyList<String>(), emptyList<AppMapMarker>().profileImageUrls())
    }
}
