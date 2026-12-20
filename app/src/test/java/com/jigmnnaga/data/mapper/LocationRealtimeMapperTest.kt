package com.jigmnnaga.data.mapper

import com.jigmnnaga.data.remote.dto.LocationSharingEndedDto
import com.jigmnnaga.domain.model.LocationShareEndReason
import com.jigmnnaga.domain.model.LocationShareError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocationRealtimeMapperTest {
    @Test
    fun `위치 공유 종료 사유를 도착과 직접 종료와 설정 꺼짐으로 나눈다`() {
        fun reason(value: String?) = LocationSharingEndedDto(1L, value).toDomain().reason

        assertEquals(LocationShareEndReason.ARRIVED, reason("ARRIVED"))
        assertEquals(LocationShareEndReason.USER_REQUEST, reason("USER_REQUEST"))
        assertEquals(LocationShareEndReason.SETTING_DISABLED, reason("SETTING_DISABLED"))
        assertEquals(LocationShareEndReason.UNKNOWN, reason("SOMETHING_NEW"))
        assertEquals(LocationShareEndReason.UNKNOWN, reason(null))
    }

    @Test
    fun `약속이 끝나거나 취소되어 위치 공유가 종료된 사유를 알아본다`() {
        fun reason(value: String?) = LocationSharingEndedDto(1L, value).toDomain().reason

        assertEquals(LocationShareEndReason.APPOINTMENT_ENDED, reason("APPOINTMENT_ENDED"))
        assertEquals(LocationShareEndReason.APPOINTMENT_CANCELED, reason("APPOINTMENT_CANCELED"))
    }

    @Test
    fun `약속이 끝나 위치 공유가 종료된 오류 코드를 알아본다`() {
        assertEquals(LocationShareError.SHARING_ENDED, locationShareErrorOf("LOCATION_SHARING_ENDED"))
    }

    @Test
    fun `설정 때문에 위치 공유가 거절된 오류 코드를 알아본다`() {
        assertEquals(
            LocationShareError.SETTING_DISABLED,
            locationShareErrorOf("LOCATION_SHARING_DISABLED_BY_SETTING")
        )
        assertEquals(LocationShareError.SHARING_STOPPED, locationShareErrorOf("LOCATION_SHARING_STOPPED"))
    }

    @Test
    fun `위치와 상관없는 오류 코드는 무시한다`() {
        assertNull(locationShareErrorOf("CHAT_SOMETHING"))
        assertNull(locationShareErrorOf(null))
    }
}
