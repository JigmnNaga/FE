package com.jigmnnaga.data.repository

import com.jigmnnaga.domain.model.DepartureEstimate
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class DepartureEstimateParseTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `서버가 계산한 예상 시간과 도착 예정 시각을 꺼낸다`() {
        val body = """
            {"success":true,"message":"출발","data":{"durationMinutes":18,"estimatedArrivalTime":"2027-01-01T15:18:00","calculatedAt":"2027-01-01T15:00:00"}}
        """.trimIndent()

        assertEquals(DepartureEstimate(18, "2027-01-01T15:18:00"), parseDepartureEstimate(json, body))
    }

    @Test
    fun `경로를 계산하지 못해 값이 null이면 값 없는 결과를 준다`() {
        val body = """{"success":true,"data":{"durationMinutes":null,"estimatedArrivalTime":null,"calculatedAt":null}}"""

        assertEquals(DepartureEstimate(null, null), parseDepartureEstimate(json, body))
    }

    @Test
    fun `위치를 보내지 않아 data가 null이면 값 없는 결과를 준다`() {
        assertEquals(DepartureEstimate(null, null), parseDepartureEstimate(json, """{"success":true,"data":null}"""))
    }

    @Test
    fun `본문이 없거나 읽을 수 없어도 출발은 성공으로 두고 값 없는 결과를 준다`() {
        assertEquals(DepartureEstimate(null, null), parseDepartureEstimate(json, null))
        assertEquals(DepartureEstimate(null, null), parseDepartureEstimate(json, ""))
        assertEquals(DepartureEstimate(null, null), parseDepartureEstimate(json, "not json"))
    }
}
