package com.jigmnnaga.data.repository

import android.util.Log
import com.google.firebase.messaging.FirebaseMessaging
import com.jigmnnaga.domain.repository.DeviceRepository
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

private const val TAG = "FcmTokenManager"

/**
 * Firebase 현재 토큰을 취득하여 [DeviceRepository]에 등록·삭제하는 헬퍼.
 *
 * - 로그인 성공·세션 복원 → [registerCurrentToken]
 * - 로그아웃·회원탈퇴 직전 → [unregisterCurrentToken]
 * - [onNewToken] 콜백에서 직접 토큰을 받은 경우 → [DeviceRepository.registerToken] 호출
 */
@Singleton
open class FcmTokenManager @Inject constructor(
    private val deviceRepository: DeviceRepository
) {

    /** 현재 FCM 토큰을 취득하여 서버에 등록한다. 실패해도 호출부에 영향을 주지 않는다. */
    open suspend fun registerCurrentToken() {
        val token = currentFcmToken() ?: return
        deviceRepository.registerToken(token)
    }

    /** 현재 FCM 토큰을 취득하여 서버에서 삭제한다. 실패해도 호출부에 영향을 주지 않는다. */
    open suspend fun unregisterCurrentToken() {
        try {
            val token = currentFcmToken() ?: return
            deviceRepository.unregisterToken(token)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "FCM 토큰 삭제 실패 (무시): ${e.message}")
        }
    }

    private suspend fun currentFcmToken(): String? = suspendCoroutine { continuation ->
        FirebaseMessaging.getInstance().token
            .addOnSuccessListener { continuation.resume(it) }
            .addOnFailureListener {
                Log.w(TAG, "FCM 토큰 취득 실패: ${it.message}")
                continuation.resume(null)
            }
    }
}
