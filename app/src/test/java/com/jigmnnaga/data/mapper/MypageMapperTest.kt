package com.jigmnnaga.data.mapper

import com.jigmnnaga.data.remote.dto.AppointmentStatsResponseDto
import com.jigmnnaga.data.remote.dto.MyInfoResponseDto
import com.jigmnnaga.domain.model.MyProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MypageMapperTest {

    @Test
    fun `모든 필드가 있는 DTO를 도메인 모델로 바꾼다`() {
        val dto = MyInfoResponseDto(
            memberId = 1L,
            nickname = "김지금",
            profileImageUrl = "https://example.com/profile.jpg",
            email = "jigeum@kakao.com"
        )

        val profile = dto.toDomain()

        assertEquals(1L, profile.memberId)
        assertEquals("김지금", profile.nickname)
        assertEquals("https://example.com/profile.jpg", profile.profileImageUrl)
        assertEquals("jigeum@kakao.com", profile.email)
    }

    @Test
    fun `email이 null이면 도메인 모델의 email도 null이다`() {
        val dto = MyInfoResponseDto(
            memberId = 2L,
            nickname = "이지금",
            profileImageUrl = null,
            email = null
        )

        val profile = dto.toDomain()

        assertNull(profile.email)
    }

    @Test
    fun `profileImageUrl이 null이면 도메인 모델의 profileImageUrl도 null이다`() {
        val dto = MyInfoResponseDto(
            memberId = 3L,
            nickname = "박지금",
            profileImageUrl = null,
            email = "park@kakao.com"
        )

        val profile = dto.toDomain()

        assertNull(profile.profileImageUrl)
        assertEquals("park@kakao.com", profile.email)
    }

    @Test
    fun `email과 profileImageUrl 모두 null이어도 역직렬화에 성공한다`() {
        val dto = MyInfoResponseDto(
            memberId = 4L,
            nickname = "최지금",
            profileImageUrl = null,
            email = null
        )

        val profile = dto.toDomain()

        assertEquals(
            MyProfile(
                memberId = 4L,
                nickname = "최지금",
                profileImageUrl = null,
                email = null
            ),
            profile
        )
    }

    // ─────────────────────────────────────────
    // AppointmentStatsResponseDto.toDomain()
    // ─────────────────────────────────────────

    @Test
    fun `통계 DTO를 도메인 모델로 변환할 때 onTimeRate 66_67이 그대로 전달된다`() {
        val dto = AppointmentStatsResponseDto(
            totalCount = 3,
            onTimeCount = 2,
            lateCount = 1,
            onTimeRate = 66.67
        )

        val stats = dto.toDomain()

        assertEquals(3, stats.totalCount)
        assertEquals(2, stats.onTimeCount)
        assertEquals(1, stats.lateCount)
        assertEquals(66.67, stats.onTimeRate)
    }

    @Test
    fun `통계 DTO를 도메인 모델로 변환할 때 noShowCount가 그대로 전달된다`() {
        val dto = AppointmentStatsResponseDto(
            totalCount = 5,
            onTimeCount = 3,
            lateCount = 1,
            noShowCount = 1,
            onTimeRate = 60.0
        )

        val stats = dto.toDomain()

        assertEquals(1, stats.noShowCount)
    }

    @Test
    fun `noShowCount가 없는 DTO는 도메인 모델에서 0이다`() {
        val dto = AppointmentStatsResponseDto(
            totalCount = 3,
            onTimeCount = 2,
            lateCount = 1,
            onTimeRate = 66.67
            // noShowCount 미전달 → 기본값 0
        )

        val stats = dto.toDomain()

        assertEquals(0, stats.noShowCount)
    }

    @Test
    fun `통계 DTO를 도메인 모델로 변환할 때 onTimeRate 0_0이 그대로 전달된다`() {
        val dto = AppointmentStatsResponseDto(
            totalCount = 3,
            onTimeCount = 0,
            lateCount = 3,
            onTimeRate = 0.0
        )

        val stats = dto.toDomain()

        assertEquals(0.0, stats.onTimeRate)
    }

    @Test
    fun `통계 DTO를 도메인 모델로 변환할 때 onTimeRate null이 그대로 전달된다`() {
        val dto = AppointmentStatsResponseDto(
            totalCount = 0,
            onTimeCount = 0,
            lateCount = 0,
            onTimeRate = null
        )

        val stats = dto.toDomain()

        assertNull(stats.onTimeRate)
    }
}
