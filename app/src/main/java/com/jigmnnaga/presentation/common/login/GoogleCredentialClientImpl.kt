package com.jigmnnaga.presentation.common.login

import android.content.Context
import android.util.Log
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

private const val TAG = "GoogleCredentialClient"

/**
 * Android Credential Manager를 사용하여 Google ID Token을 발급받는 구현체.
 *
 * [webClientId]는 Google Cloud Console에서 생성한 **웹 OAuth 클라이언트 ID**입니다.
 * Android OAuth 클라이언트 ID가 아니며, ID Token의 aud(audience) 클레임으로 사용됩니다.
 * BE의 `GoogleAuthClient`가 이 값을 허용 audience로 등록하고 있어야 합니다.
 */
class GoogleCredentialClientImpl(private val webClientId: String) : GoogleCredentialClient {

    override suspend fun getGoogleIdToken(context: Context): GoogleCredentialResult {
        if (webClientId.isBlank()) {
            Log.e(TAG, "Google Web Client ID가 설정되지 않았습니다. local.properties에 google.web.client.id를 추가하세요.")
            return GoogleCredentialResult.Failure(
                IllegalStateException("Google Web Client ID가 설정되지 않았습니다.")
            )
        }

        val credentialManager = CredentialManager.create(context)

        // 1차 시도: GetGoogleIdOption (One Tap 방식)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(webClientId)
            .setAutoSelectEnabled(false)
            .build()
        val firstRequest = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        return try {
            val result = credentialManager.getCredential(context = context, request = firstRequest)
            handleCredential(result.credential)
        } catch (e: GetCredentialCancellationException) {
            Log.d(TAG, "사용자가 Google 로그인을 취소했습니다.")
            GoogleCredentialResult.Cancelled
        } catch (e: NoCredentialException) {
            // 2차 시도: GetSignInWithGoogleOption (표준 계정 선택 UI).
            // GetGoogleIdOption은 Android OAuth 클라이언트가 미등록된 경우 NoCredentialException을 던지므로
            // GetSignInWithGoogleOption 단독으로 폴백합니다.
            // 주의: GetSignInWithGoogleOption은 다른 옵션과 함께 사용할 수 없습니다.
            Log.d(TAG, "One Tap 사용 불가, 표준 Google 계정 선택 UI로 폴백합니다.")
            fallbackToSignInWithGoogle(context, credentialManager)
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Credential Manager 오류 (${e.javaClass.simpleName}): ${e.message}")
            GoogleCredentialResult.Failure(e)
        }
    }

    private suspend fun fallbackToSignInWithGoogle(
        context: Context,
        credentialManager: CredentialManager
    ): GoogleCredentialResult {
        val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId).build()
        val fallbackRequest = GetCredentialRequest.Builder()
            .addCredentialOption(signInWithGoogleOption)
            .build()
        return try {
            val result = credentialManager.getCredential(context = context, request = fallbackRequest)
            handleCredential(result.credential)
        } catch (e: GetCredentialCancellationException) {
            Log.d(TAG, "사용자가 Google 로그인을 취소했습니다.")
            GoogleCredentialResult.Cancelled
        } catch (e: NoCredentialException) {
            Log.w(TAG, "사용 가능한 Google 계정이 없습니다.")
            GoogleCredentialResult.NoCredentialAvailable
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Credential Manager 오류 (${e.javaClass.simpleName}): ${e.message}")
            GoogleCredentialResult.Failure(e)
        }
    }

    private fun handleCredential(credential: Credential): GoogleCredentialResult {
        return when {
            credential is GoogleIdTokenCredential -> {
                Log.d(TAG, "Google ID Token 발급 성공 (GoogleIdTokenCredential)")
                GoogleCredentialResult.Success(credential.idToken)
            }
            credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL -> {
                Log.d(TAG, "Google ID Token 발급 성공 (CustomCredential)")
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                GoogleCredentialResult.Success(googleIdTokenCredential.idToken)
            }
            else -> {
                Log.e(TAG, "예상치 못한 Credential 타입: ${credential.type}")
                GoogleCredentialResult.Failure(
                    IllegalStateException("예상치 못한 Credential 타입: ${credential.type}")
                )
            }
        }
    }
}
