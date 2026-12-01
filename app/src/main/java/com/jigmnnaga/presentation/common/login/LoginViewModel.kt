package com.jigmnnaga.presentation.common.login

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jigmnnaga.domain.model.LoginResult
import com.jigmnnaga.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * 로그인 화면의 상태를 관리합니다.
 *
 * 카카오 SDK 호출은 [KakaoLoginClient]에 위임하고,
 * Google Credential Manager 호출은 [GoogleCredentialClient]에 위임합니다.
 * 백엔드 로그인 API 호출 및 JWT 저장은 [AuthRepository]에 위임합니다.
 * Activity/Context는 호출 시점에 파라미터로 전달받아 저장하지 않습니다.
 */
class LoginViewModel(
    private val kakaoLoginClient: KakaoLoginClient,
    private val googleCredentialClient: GoogleCredentialClient,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<LoginUiState>(LoginUiState.Idle)
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    /** 카카오 로그인을 시작합니다. 이미 진행 중이면 무시합니다. */
    fun login(activity: Activity) {
        if (_uiState.value is LoginUiState.Loading) return
        _uiState.value = LoginUiState.Loading

        kakaoLoginClient.login(activity) { result ->
            when (result) {
                is KakaoLoginResult.Success -> viewModelScope.launch {
                    callBackendKakaoLogin(result.kakaoAccessToken)
                }
                KakaoLoginResult.Cancelled -> _uiState.value = LoginUiState.Idle
                KakaoLoginResult.SdkNotInitialized -> _uiState.value = LoginUiState.Failure.SdkNotInitialized
                is KakaoLoginResult.Failure -> _uiState.value = LoginUiState.Failure.KakaoAuthFailed
            }
        }
    }

    /** Google 로그인을 시작합니다. 이미 진행 중이면 무시합니다. */
    fun loginWithGoogle(context: Context) {
        if (_uiState.value is LoginUiState.Loading) return
        _uiState.value = LoginUiState.Loading

        viewModelScope.launch {
            when (val credResult = googleCredentialClient.getGoogleIdToken(context)) {
                is GoogleCredentialResult.Success -> callBackendGoogleLogin(credResult.idToken)
                GoogleCredentialResult.Cancelled -> _uiState.value = LoginUiState.Idle
                GoogleCredentialResult.NoCredentialAvailable -> _uiState.value = LoginUiState.Failure.NoGoogleAccount
                is GoogleCredentialResult.Failure -> _uiState.value = LoginUiState.Failure.GoogleAuthFailed
            }
        }
    }

    private suspend fun callBackendKakaoLogin(kakaoAccessToken: String) {
        _uiState.value = when (val result = authRepository.kakaoLogin(kakaoAccessToken)) {
            is LoginResult.Success -> LoginUiState.Success
            LoginResult.InvalidKakaoToken -> LoginUiState.Failure.InvalidKakaoToken
            LoginResult.WithdrawnMember -> LoginUiState.Failure.WithdrawnMember
            LoginResult.KakaoAccountInfoMissing -> LoginUiState.Failure.KakaoAccountInfoMissing
            is LoginResult.NetworkError -> LoginUiState.Failure.NetworkError(result.debugInfo)
            is LoginResult.ServerError -> LoginUiState.Failure.ServerError(result.debugInfo)
            // Google 전용 결과는 카카오 흐름에서 발생하지 않으나 sealed 완전성을 위해 처리
            LoginResult.InvalidGoogleToken -> LoginUiState.Failure.ServerError()
        }
    }

    private suspend fun callBackendGoogleLogin(idToken: String) {
        _uiState.value = when (val result = authRepository.googleLogin(idToken)) {
            is LoginResult.Success -> LoginUiState.Success
            LoginResult.InvalidGoogleToken -> LoginUiState.Failure.InvalidGoogleToken
            LoginResult.WithdrawnMember -> LoginUiState.Failure.WithdrawnMember
            is LoginResult.NetworkError -> LoginUiState.Failure.NetworkError(result.debugInfo)
            is LoginResult.ServerError -> LoginUiState.Failure.ServerError(result.debugInfo)
            // 카카오 전용 결과는 Google 흐름에서 발생하지 않으나 sealed 완전성을 위해 처리
            LoginResult.InvalidKakaoToken -> LoginUiState.Failure.ServerError()
            LoginResult.KakaoAccountInfoMissing -> LoginUiState.Failure.ServerError()
        }
    }

    /**
     * 성공 상태를 Idle로 초기화합니다.
     * [LoginRoute]에서 [LoginUiState.Success] 처리 직후 호출하여
     * Activity 재생성·화면 재진입 시 중복 처리를 방지합니다.
     */
    fun clearSuccess() {
        if (_uiState.value is LoginUiState.Success) {
            _uiState.value = LoginUiState.Idle
        }
    }

    /** 실패 상태를 Idle로 초기화합니다. 에러 메시지 표시 후 호출합니다. */
    fun clearFailure() {
        if (_uiState.value is LoginUiState.Failure) {
            _uiState.value = LoginUiState.Idle
        }
    }
}
