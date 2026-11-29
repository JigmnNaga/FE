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
        if (!imageChanged && !nicknameChanged) return

        viewModelScope.launch {
            if (imageChanged) {
                val ok = if (snapshot.pendingPreviewUri != null) uploadPendingImage()
                         else deletePendingImage()
                if (!ok) return@launch
            }
            if (nicknameChanged) {
                when (val result = repository.updateNickname(nickname)) {
                    is ProfileUpdateResult.Success -> _uiState.update {
                        it.copy(
                            nickname = result.updatedProfile.nickname,
                            originalNickname = result.updatedProfile.nickname,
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
                    is ProfileResult.Success -> state.copy(
                        isLoading = false,
                        nickname = result.profile.nickname,
                        originalNickname = result.profile.nickname,
                        profileImageUrl = result.profile.profileImageUrl
                    )
                    ProfileResult.LoginRequired -> state.copy(isLoading = false, loginRequired = true)
                    is ProfileResult.Failure -> state.copy(
                        isLoading = false,
                        loadError = if (result.isNetworkError) ErrorType.Network else ErrorType.Service
                    )
                }
            }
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
