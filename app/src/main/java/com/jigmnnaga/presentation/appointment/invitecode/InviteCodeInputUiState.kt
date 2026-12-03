package com.jigmnnaga.presentation.appointment.invitecode

/** 초대 코드 직접 입력 화면(APT-002-04)의 표시 데이터입니다. */
data class InviteCodeInputUiState(
    val code: String = "",
    val error: InviteCodeInputError? = null,
    val isSubmitting: Boolean = false
) {
    val canSubmit: Boolean
        get() = code.isNotBlank() && !isSubmitting
}

enum class InviteCodeInputError {
    /** 서버에 없는 코드(404 INVITE_NOT_FOUND) */
    INVALID,

    /** 만료된 코드(400 INVITE_EXPIRED) */
    EXPIRED,

    /** 네트워크 연결 문제 */
    NETWORK,

    /** 그 밖의 조회 실패 */
    FAILED
}

/** 화면이 한 번만 처리해야 하는 동작입니다. */
sealed interface InviteCodeInputEvent {
    /** 코드 조회가 끝나 기존 초대 수락/거절 화면으로 넘어갑니다. */
    data class OpenInvite(val inviteCode: String) : InviteCodeInputEvent

    /** 로그인이 필요합니다. 로그인 뒤 같은 코드로 다시 조회합니다. */
    data object LoginRequired : InviteCodeInputEvent
}

data class InviteCodeInputActions(
    val onBack: () -> Unit,
    val onCodeChange: (String) -> Unit,
    val onSubmit: () -> Unit
)
