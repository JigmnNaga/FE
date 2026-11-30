package com.jigmnnaga.data.mapper

import com.jigmnnaga.data.remote.dto.MemberProfileDto
import com.jigmnnaga.data.remote.dto.MyAppointmentResponseDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeAppointmentMapperTest {

    // ── MemberProfileDto.toDomain() ──────────────────────────────────────────

    @Test
    fun `모든 필드가 있는 MemberProfileDto를 도메인으로 변환한다`() {
        val dto = MemberProfileDto(
            memberId = 1L,
            nickname = "김지금",
            profileImageUrl = "https://example.com/profile.jpg",
            profileColor = "OLIVE"
        )

        val participant = dto.toDomain()

        assertEquals(1L, participant.memberId)
        assertEquals("김지금", participant.nickname)
        assertEquals("https://example.com/profile.jpg", participant.profileImageUrl)
        assertEquals("OLIVE", participant.profileColor)
    }

    @Test
    fun `nickname이 null이면 빈 문자열로 변환된다`() {
        val dto = MemberProfileDto(
            memberId = 2L,
            nickname = null,
            profileImageUrl = null,
            profileColor = "SAGE"
        )

        val participant = dto.toDomain()

        assertEquals("", participant.nickname)
    }

    @Test
    fun `profileImageUrl이 null이면 도메인 모델의 profileImageUrl도 null이다`() {
        val dto = MemberProfileDto(
            memberId = 3L,
            nickname = "이지금",
            profileImageUrl = null,
            profileColor = "LIME"
        )

        val participant = dto.toDomain()

        assertNull(participant.profileImageUrl)
    }

    @Test
    fun `profileColor가 null이면 도메인 모델의 profileColor도 null이다`() {
        val dto = MemberProfileDto(
            memberId = 4L,
            nickname = "박지금",
            profileImageUrl = null,
            profileColor = null
        )

        val participant = dto.toDomain()

        assertNull(participant.profileColor)
    }

    @Test
    fun `profileColor에 알 수 없는 값이 오면 도메인 모델에 그대로 담긴다`() {
        // Mapper는 색상 검증 없이 그대로 전달한다
        // profileColor → index 변환은 HomeViewModel 담당
        val dto = MemberProfileDto(
            memberId = 5L,
            nickname = "최지금",
            profileImageUrl = null,
            profileColor = "UNKNOWN_COLOR"
        )

        val participant = dto.toDomain()

        assertEquals("UNKNOWN_COLOR", participant.profileColor)
    }

    // ── MyAppointmentResponseDto.toDomain() — participants 매핑 ──────────────

    @Test
    fun `participants 목록이 도메인 모델로 그대로 매핑된다`() {
        val dto = appointmentDto(
            participants = listOf(
                MemberProfileDto(10L, "가나다", "https://cdn.test/a.jpg", "YELLOW"),
                MemberProfileDto(11L, "라마바", null, "PEACH")
            )
        )

        val domain = dto.toDomain()

        assertEquals(2, domain.participants.size)
        assertEquals(10L, domain.participants[0].memberId)
        assertEquals("가나다", domain.participants[0].nickname)
        assertEquals("https://cdn.test/a.jpg", domain.participants[0].profileImageUrl)
        assertEquals("YELLOW", domain.participants[0].profileColor)
        assertEquals(11L, domain.participants[1].memberId)
        assertEquals("라마바", domain.participants[1].nickname)
        assertNull(domain.participants[1].profileImageUrl)
        assertEquals("PEACH", domain.participants[1].profileColor)
    }

    @Test
    fun `participants가 빈 목록이면 도메인 모델도 빈 목록이다`() {
        val dto = appointmentDto(participants = emptyList())

        val domain = dto.toDomain()

        assertEquals(emptyList<Any>(), domain.participants)
    }

    @Test
    fun `participants 순서가 서버 응답 순서 그대로 유지된다`() {
        val dtos = (1L..5L).map { id ->
            MemberProfileDto(id, "닉$id", null, "OLIVE")
        }
        val dto = appointmentDto(participants = dtos)

        val domain = dto.toDomain()

        (1L..5L).forEachIndexed { index, expectedId ->
            assertEquals(expectedId, domain.participants[index].memberId)
        }
    }

    // ── 헬퍼 ─────────────────────────────────────────────────────────────────

    private fun appointmentDto(
        participants: List<MemberProfileDto> = emptyList()
    ) = MyAppointmentResponseDto(
        appointmentId = 1L,
        title = "테스트 약속",
        canceled = false,
        confirmed = true,
        confirmedDate = "2025-10-24",
        confirmedTime = "15:00",
        confirmedLocationName = "강남역",
        detailPlaceName = null,
        candidateStartDate = null,
        candidateEndDate = null,
        memberCount = participants.size,
        participants = participants,
        unreadMessageCount = 0
    )
}
