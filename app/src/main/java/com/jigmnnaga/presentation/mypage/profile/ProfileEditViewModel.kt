package com.jigmnnaga.presentation.mypage.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jigmnnaga.domain.model.ProfileImageUploadUrlResult
import com.jigmnnaga.domain.model.ProfileResult
import com.jigmnnaga.domain.model.ProfileUpdateResult
import com.jigmnnaga.domain.repository.MypageRepository
import com.jigmnnaga.presentation.common.error.ErrorType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** BE profileColor 문자열 → UI 인덱스 (0~6) 매핑. 알 수 없는 값은 0. */
private val profileColorNameToIndex = mapOf(
    "OLIVE" to 0,
    "SAGE" to 1,
    "LIME" to 2,
    "YELLOW" to 3,
    "PEACH" to 4,
    "MAUVE" to 5,
    "LAVENDER" to 6
)

/** UI 인덱스 → BE profileColor 문자열 매핑. */
private val profileColorIndexToName = mapOf(
    0 to "OLIVE",
    1 to "SAGE",
    2 to "LIME",
    3 to "YELLOW",
    4 to "PEACH",
    5 to "MAUVE",
    6 to "LAVENDER"
)

class ProfileEditViewModel(
    private val repository: MypageRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileEditUiState(isLoading = true))
    val uiState: StateFlow<ProfileEditUiState> = _uiState.asStateFlow()

    // 저장하기 전 대기 중인 이미지 데이터
    private var pendingImageBytes: ByteArray? = null
    private var pendingImageContentType: String? = null
    private var pendingImageContentLength: Long = 0L

    init { loadProfile() }

    /** 프로필 로드 실패 후 재시도. */
    fun reload() { loadProfile() }

    fun onNicknameChange(nickname: String) {
        _uiState.update { state ->
            val imageChanged = state.pendingPreviewUri != null || state.isPendingDelete
            val colorChanged = state.selectedProfileColor != state.originalProfileColor
            state.copy(
                nickname = nickname,
                isSaveEnabled = nickname.isNotBlank() && (nickname != state.originalNickname || imageChanged || colorChanged)
            )
        }
    }

    fun onColorSelect(index: Int) {
        _uiState.update { state ->
            val imageChanged = state.pendingPreviewUri != null || state.isPendingDelete
            val nicknameChanged = state.nickname != state.originalNickname
            val colorChanged = index != state.originalProfileColor
            state.copy(
                selectedProfileColor = index,
                isSaveEnabled = state.nickname.isNotBlank() && (nicknameChanged || imageChanged || colorChanged)
            )
        }
    }

    fun onSaveClick() {
        val snapshot = _uiState.value
        val nickname = snapshot.nickname.trim()
        if (nickname.isBlank()) return
        val imageChanged = snapshot.pendingPreviewUri != null || snapshot.isPendingDelete
        val nicknameChanged = nickname != snapshot.originalNickname
        val colorChanged = snapshot.selectedProfileColor != snapshot.originalProfileColor
        if (!imageChanged && !nicknameChanged && !colorChanged) return

        viewModelScope.launch {
            if (imageChanged) {
                val ok = if (snapshot.pendingPreviewUri != null) uploadPendingImage()
                         else deletePendingImage()
                if (!ok) return@launch
            }
            if (nicknameChanged || colorChanged) {
                val newNickname = if (nicknameChanged) nickname else null
                val newColor = if (colorChanged) profileColorIndexToName[snapshot.selectedProfileColor] else null
                when (val result = repository.updateProfileFields(nickname = newNickname, profileColor = newColor)) {
                    is ProfileUpdateResult.Success -> _uiState.update {
                        it.copy(
                            nickname = result.updatedProfile.nickname,
                            originalNickname = result.updatedProfile.nickname,
                            originalProfileColor = it.selectedProfileColor,
                            isSaveEnabled = false,
                            saveSuccess = true
                        )
                    }
                    ProfileUpdateResult.LoginRequired -> _uiState.update { it.copy(loginRequired = true) }
                    is ProfileUpdateResult.Failure -> _uiState.update { it.copy(saveFailed = true) }
                }
            } else {
                _uiState.update { it.copy(isSaveEnabled = false, saveSuccess = true) }
            }
        }
    }

    /** 갤러리/카메라에서 이미지 선택 시 로컬 미리보기만 등록한다. 저장은 onSaveClick 에서 수행된다. */
    fun onImageSelected(previewUri: String, contentType: String, contentLength: Long, imageBytes: ByteArray) {
        pendingImageBytes = imageBytes
        pendingImageContentType = contentType
        pendingImageContentLength = contentLength
        _uiState.update { it.copy(pendingPreviewUri = previewUri, isPendingDelete = false, isSaveEnabled = true) }
    }

    /** 프로필 사진 삭제를 대기 상태로 등록한다. 저장은 onSaveClick 에서 수행된다. */
    fun onDeletePhoto() {
        clearPendingImage()
        _uiState.update { it.copy(pendingPreviewUri = null, isPendingDelete = true, isSaveEnabled = true) }
    }

    fun consumeSaveSuccess() = _uiState.update { it.copy(saveSuccess = false) }
    fun consumeSaveFailed() = _uiState.update { it.copy(saveFailed = false) }
    fun consumeImageUploadFailed() = _uiState.update { it.copy(imageUploadFailed = false) }
    fun consumeLoginRequired() = _uiState.update { it.copy(loginRequired = false) }

    private fun loadProfile() {
        viewModelScope.launch {
            val result = repository.getMyProfile()
            _uiState.update { state ->
                when (result) {
                    is ProfileResult.Success -> {
                        val profile = result.profile
                        val colorIndex = profileColorNameToIndex[profile.profileColor] ?: 0
                        // 사용자가 로드 완료 전에 이미 색상을 변경한 경우 덮어쓰지 않는다.
                        val finalColorIndex = if (state.originalProfileColor == state.selectedProfileColor) colorIndex
                                             else state.selectedProfileColor
                        state.copy(
                            isLoading = false,
                            nickname = profile.nickname,
                            originalNickname = profile.nickname,
                            profileImageUrl = profile.profileImageUrl,
                            joinDate = profile.joinedAt?.let { formatJoinDate(it) } ?: "",
                            selectedProfileColor = finalColorIndex,
                            originalProfileColor = colorIndex
                        )
                    }
                    ProfileResult.LoginRequired -> state.copy(isLoading = false, loginRequired = true)
                    is ProfileResult.Failure -> state.copy(
                        isLoading = false,
                        loadError = if (result.isNetworkError) ErrorType.Network else ErrorType.Service
                    )
                }
            }
        }
    }

    /**
     * BE에서 내려오는 joinedAt(yyyy-MM-dd) 형식을 UI 표시용(yyyy. MM. dd)으로 변환한다.
     * 파싱 실패 시 원본 문자열을 그대로 반환한다.
     */
    private fun formatJoinDate(raw: String): String {
        return try {
            val parts = raw.split("-")
            if (parts.size == 3) "${parts[0]}. ${parts[1]}. ${parts[2]}" else raw
        } catch (e: Exception) {
            raw
        }
    }

    private suspend fun uploadPendingImage(): Boolean {
        val bytes = pendingImageBytes ?: return false
        val contentType = pendingImageContentType ?: return false
        _uiState.update { it.copy(isImageUploading = true) }

        val urlResult = repository.getProfileImageUploadUrl(contentType, pendingImageContentLength)
        if (urlResult !is ProfileImageUploadUrlResult.Success) {
            handleImageUploadUrlError(urlResult)
            return false
        }
        val uploaded = withContext(Dispatchers.IO) {
            repository.uploadToS3(urlResult.uploadUrl, contentType, pendingImageContentLength, bytes)
        }
        if (!uploaded) {
            _uiState.update { it.copy(isImageUploading = false, imageUploadFailed = true) }
            return false
        }
        return when (val result = repository.updateProfileImage(urlResult.profileImageKey)) {
            is ProfileUpdateResult.Success -> {
                clearPendingImage()
                _uiState.update { it.copy(isImageUploading = false, profileImageUrl = result.updatedProfile.profileImageUrl, pendingPreviewUri = null) }
                true
            }
            ProfileUpdateResult.LoginRequired -> { _uiState.update { it.copy(isImageUploading = false, loginRequired = true) }; false }
            is ProfileUpdateResult.Failure -> { _uiState.update { it.copy(isImageUploading = false, imageUploadFailed = true) }; false }
        }
    }

    private suspend fun deletePendingImage(): Boolean {
        _uiState.update { it.copy(isImageUploading = true) }
        return when (val result = repository.deleteProfileImage()) {
            is ProfileUpdateResult.Success -> {
                _uiState.update { it.copy(isImageUploading = false, profileImageUrl = null, isPendingDelete = false) }
                true
            }
            ProfileUpdateResult.LoginRequired -> { _uiState.update { it.copy(isImageUploading = false, loginRequired = true) }; false }
            is ProfileUpdateResult.Failure -> { _uiState.update { it.copy(isImageUploading = false, imageUploadFailed = true) }; false }
        }
    }

    private fun clearPendingImage() {
        pendingImageBytes = null
        pendingImageContentType = null
        pendingImageContentLength = 0L
    }

    private fun handleImageUploadUrlError(result: ProfileImageUploadUrlResult) {
        _uiState.update { state ->
            when (result) {
                is ProfileImageUploadUrlResult.Success -> state
                ProfileImageUploadUrlResult.LoginRequired -> state.copy(isImageUploading = false, loginRequired = true)
                is ProfileImageUploadUrlResult.Failure -> state.copy(isImageUploading = false, imageUploadFailed = true)
            }
        }
    }
}
