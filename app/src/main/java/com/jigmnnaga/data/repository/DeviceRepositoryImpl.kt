package com.jigmnnaga.data.repository

import android.util.Log
import com.jigmnnaga.core.datastore.TokenManager
import com.jigmnnaga.data.remote.api.DeviceApi
import com.jigmnnaga.data.remote.dto.DeviceTokenRequestDto
import com.jigmnnaga.domain.repository.DeviceRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import javax.inject.Inject

private const val TAG = "DeviceRepository"

class DeviceRepositoryImpl @Inject constructor(
    private val api: DeviceApi,
    private val tokenManager: TokenManager
) : DeviceRepository {

    override suspend fun registerToken(fcmToken: String) {
        try {
            val accessToken = tokenManager.accessToken.first() ?: return
            api.registerToken(
                authorization = "Bearer $accessToken",
                request = DeviceTokenRequestDto(token = fcmToken)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "FCM 토큰 등록 실패 (무시): ${e.message}")
        }
    }

    override suspend fun unregisterToken(fcmToken: String) {
        try {
            val accessToken = tokenManager.accessToken.first() ?: return
            api.unregisterToken(
                authorization = "Bearer $accessToken",
                token = fcmToken
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "FCM 토큰 삭제 실패 (무시): ${e.message}")
        }
    }
}
