package com.jigmnnaga.presentation.mypage

import com.jigmnnaga.presentation.common.error.ErrorType
import java.util.Locale

/**
 * 마이페이지 메인 화면 UI 상태.
 *
 * API 연동 전에는 Mock 데이터로, 연동 후에는 MypageViewModel이 채운다.
 */
data class MypageUiState(
    val nickname: String = "",
    val email: String = "",
    /** 프로필 아바타에 표시할 첫 글자. null이면 기본 아이콘 표시. */
    val profileInitial: String? = null,
    /** 프로필 이미지 URL. null이면 이니셜 또는 기본 아이콘 표시. */
    val profileImageUrl: String? = null,
    /** 프로필 색상 인덱스 (0=OLIVE, 1=SAGE, 2=LIME, 3=YELLOW, 4=PEACH, 5=MAUVE, 6=LAVENDER). */
    val profileColorIndex: Int = 0,
    val totalAppointments: Int = 0,
    val onTimeCount: Int = 0,
    val lateCount: Int = 0,
    val noShowCount: Int = 0,
    /**
     * BE에서 내려준 제때 도착률 (0.0~100.0).
     * 집계 대상 약속이 없으면 null, 모두 지각이면 0.0.
     */
    val onTimeRate: Double? = null,
    val isProfileLoading: Boolean = false,
    val isStatsLoading: Boolean = false,
    /** null이면 정상, non-null이면 오류 유형. */
    val profileError: ErrorType? = null,
    /** null이면 정상, non-null이면 오류 유형. */
    val statsError: ErrorType? = null,
    val loginRequired: Boolean = false
) {
    /**
     * 차트용 도착률 (0~100 Float).
     * onTimeRate가 null(집계 대상 약속 없음)이면 0f를 반환해 빈 아크를 그린다.
     */
    val onTimeRatePercent: Float
        get() = onTimeRate?.toFloat() ?: 0f

    /**
     * 도착률 표시 텍스트.
     * - onTimeRate == null : "-" (집계 대상 약속 없음)
     * - onTimeRate == 0.0  : "0.00%" (모두 지각)
     * - 그 외              : "XX.XX%"
     */
    val onTimeRateText: String
        get() = onTimeRate?.let { String.format(Locale.US, "%.2f%%", it) } ?: "-"

    companion object {
        /** Preview: 기본 마이페이지 화면 */
        val PreviewDefault = MypageUiState(
            nickname = "김지금",
            email = "jigeum@kakao.com",
            profileInitial = "나",
            totalAppointments = 23,
            onTimeCount = 22,
            lateCount = 1,
            noShowCount = 0,
            onTimeRate = 95.65
        )

        /** Preview: 프로필 이미지(이니셜)가 없는 화면 */
        val PreviewNoProfileImage = MypageUiState(
            nickname = "김지금",
            email = "jigeum@kakao.com",
            profileInitial = null,
            totalAppointments = 23,
            onTimeCount = 22,
            lateCount = 1,
            onTimeRate = 95.65
        )

        /** Preview: 긴 닉네임 및 이메일 */
        val PreviewLongName = MypageUiState(
            nickname = "매우길고긴닉네임이엄청나게길어요",
            email = "very.long.email.address.here@example.com",
            profileInitial = "매",
            totalAppointments = 23,
            onTimeCount = 22,
            lateCount = 1,
            onTimeRate = 95.65
        )

        /** Preview: 집계 대상 약속 없음 (onTimeRate == null) */
        val PreviewNoStats = MypageUiState(
            nickname = "김지금",
            email = "jigeum@kakao.com",
            profileInitial = "나",
            totalAppointments = 0,
            onTimeCount = 0,
            lateCount = 0,
            onTimeRate = null
        )

        /** Preview: 모두 지각 (onTimeRate == 0.0) */
        val PreviewZeroRate = MypageUiState(
            nickname = "김지금",
            email = "jigeum@kakao.com",
            profileInitial = "나",
            totalAppointments = 3,
            onTimeCount = 0,
            lateCount = 3,
            onTimeRate = 0.0
        )

        /** Preview: 통계 API 실패 */
        val PreviewStatsError = MypageUiState(
            nickname = "김지금",
            email = "jigeum@kakao.com",
            profileInitial = "나",
            statsError = ErrorType.Service
        )
    }
}
