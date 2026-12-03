package com.jigmnnaga.presentation.appointment.finalconfirmation

/** 약속 최종 확인 화면에서 고르는 참석 응답. */
enum class AppointmentAttendanceChoice {
    ATTENDING,
    NOT_ATTENDING
}

/** 참여자 응답 현황 줄에 보여 주는 멤버. [hasResponded]가 false면 흐리게 그린다. */
data class AppointmentFinalConfirmationMemberUiState(
    val name: String,
    val isCurrentUser: Boolean = false,
    val hasResponded: Boolean = false,
    val profileColor: String? = null,
    val profileImageUrl: String? = null
)

/**
 * 화면에 그릴 값은 호출하는 쪽이 넘긴다. 이 모델은 약속을 직접 불러오거나 확정하지 않는다.
 *
 * @param attendanceChoice 내가 이미 한 응답. 아직 응답하지 않았으면 null이다.
 * @param isSubmitting 응답을 서버에 보내는 중이면 true. 이 동안은 버튼을 누를 수 없다.
 */
data class AppointmentFinalConfirmationUiState(
    val appointmentTitle: String,
    val dateLabel: String,
    val timeLabel: String,
    val placeName: String,
    val detailLocation: String? = null,
    val members: List<AppointmentFinalConfirmationMemberUiState> = emptyList(),
    val attendanceChoice: AppointmentAttendanceChoice? = null,
    val isSubmitting: Boolean = false
)

/** 사용자가 한 동작은 모두 호출하는 쪽으로 전달한다. 응답이 저장됐다고 가정하지 않는다. */
data class AppointmentFinalConfirmationActions(
    val onBack: () -> Unit,
    val onRespond: (AppointmentAttendanceChoice) -> Unit
)
