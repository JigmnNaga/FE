package com.jigmnnaga.domain.model

/**
 * 약속 참여자 프로필 도메인 모델.
 * - [profileColor]: "OLIVE", "SAGE", "LIME", "YELLOW", "PEACH", "MAUVE", "LAVENDER" 중 하나 (null 가능)
 */
data class AppointmentParticipant(
    val memberId: Long,
    val nickname: String,
    val profileImageUrl: String?,
    val profileColor: String?
)

/**
 * 홈 화면 약속 목록 아이템.
 *
 * 날짜는 서버 문자열 그대로 보관 (minSdk 24, java.time 미사용).
 * - [confirmedDate]: `yyyy-MM-dd` (미확정이면 null)
 * - [confirmedTime]: `HH:mm` (미확정이면 null)
 * - [candidateStartDate], [candidateEndDate]: `yyyy-MM-dd`
 */
data class HomeAppointment(
    val appointmentId: Long,
    val title: String,
    val canceled: Boolean,
    val confirmed: Boolean,
    val confirmedDate: String?,
    val confirmedTime: String?,
    val confirmedLocationName: String?,
    val detailPlaceName: String?,
    val candidateStartDate: String?,
    val candidateEndDate: String?,
    val memberCount: Int,
    val participants: List<AppointmentParticipant> = emptyList(),
    val unreadMessageCount: Int
)

/** 홈 화면 약속 목록 조회 결과. */
sealed interface HomeAppointmentListResult {
    data class Success(val appointments: List<HomeAppointment>) : HomeAppointmentListResult
    data object LoginRequired : HomeAppointmentListResult
    /**
     * @param retryable 재시도 가능 여부
     * @param isNetworkError true = IOException 등 네트워크 연결 오류, false = 서버/클라이언트 오류
     */
    data class Failure(val retryable: Boolean, val isNetworkError: Boolean = false) : HomeAppointmentListResult
}

/** 홈 화면 다음 약속 조회 결과. [appointment]가 null이면 다음 확정 약속 없음. */
sealed interface NextAppointmentResult {
    data class Success(val appointment: HomeAppointment?) : NextAppointmentResult
    data object LoginRequired : NextAppointmentResult
    data class Failure(val retryable: Boolean, val isNetworkError: Boolean = false) : NextAppointmentResult
}

/** 대기 중인 초대 수 조회 결과. */
sealed interface PendingInviteCountResult {
    data class Success(val count: Int) : PendingInviteCountResult
    data object LoginRequired : PendingInviteCountResult
    data class Failure(val retryable: Boolean, val isNetworkError: Boolean = false) : PendingInviteCountResult
}
