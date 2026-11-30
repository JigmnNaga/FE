package com.jigmnnaga.presentation.common.login

import android.content.Context

/** Google Credential Manager 호출을 추상화한 인터페이스. */
interface GoogleCredentialClient {

    /**
     * Google 계정 선택 UI를 표시하고 Google ID Token을 반환합니다.
     * suspend 함수이므로 코루틴 컨텍스트에서 호출해야 합니다.
     */
    suspend fun getGoogleIdToken(context: Context): GoogleCredentialResult
}

/** [GoogleCredentialClient.getGoogleIdToken] 호출 결과. */
sealed interface GoogleCredentialResult {
    /** 성공 — [idToken]은 백엔드 Google 로그인 API 호출에 사용합니다. */
    data class Success(val idToken: String) : GoogleCredentialResult

    /** 사용자가 직접 계정 선택을 취소한 경우. */
    data object Cancelled : GoogleCredentialResult

    /** 기기에 Google 계정이 없거나 사용 가능한 Credential이 없는 경우. */
    data object NoCredentialAvailable : GoogleCredentialResult

    /** Credential Manager 오류, 잘못된 Credential 타입 등 그 외 실패. */
    data class Failure(val cause: Throwable) : GoogleCredentialResult
}
