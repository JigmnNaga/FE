package com.jigmnnaga.presentation.mypage.profile

import com.jigmnnaga.presentation.common.error.ErrorType

data class ProfileEditUiState(
    val nickname: String = "",
    val originalNickname: String = "",
    val profileImageUrl: String? = null,
    val pendingPreviewUri: String? = null,
    val isPendingDelete: Boolean = false,
    val joinDate: String = "",
    val totalAppointments: Int = 0,
    /** 선택된 프로필 색상 인덱스 (0~6). */
    val selectedProfileColor: Int = 0,
    /** 최초 로드 시 프로필 색상 인덱스 (저장 여부 판단 기준). */
    val originalProfileColor: Int = 0,
    val isLoading: Boolean = false,
    /** null이면 정상, non-null이면 초기 프로필 로드 오류 유형. */
    val loadError: ErrorType? = null,
    val isSaveEnabled: Boolean = false,
    val saveSuccess: Boolean = false,
    val saveFailed: Boolean = false,
    val isImageUploading: Boolean = false,
    val imageUploadFailed: Boolean = false,
    val loginRequired: Boolean = false
) {
    /** 화면에 보여 줄 이미지 URL. 삭제 대기면 null, 선택 대기면 로컬 URI, 그 외 서버 URL. */
    val displayImageUrl: String?
        get() = when {
            isPendingDelete -> null
            pendingPreviewUri != null -> pendingPreviewUri
            else -> profileImageUrl
        }

    /** 아바타에 표시할 첫 글자. 이미지가 있으면 null. */
    val profileInitial: String?
        get() = if (displayImageUrl == null) nickname.firstOrNull()?.toString() else null

    companion object {
        val PreviewDefault = ProfileEditUiState(
            nickname = "김지금",
            originalNickname = "김지금",
            joinDate = "2026. 04. 12",
            totalAppointments = 23,
            isSaveEnabled = true
        )

        val PreviewDisabled = ProfileEditUiState(
            nickname = "",
            originalNickname = "",
            joinDate = "2026. 04. 12",
            totalAppointments = 0,
            isSaveEnabled = false
        )
    }
}
