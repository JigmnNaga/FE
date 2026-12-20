package com.jigmnnaga.data.remote.api

import com.jigmnnaga.data.remote.dto.DeviceTokenRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.Header
import retrofit2.http.PUT
import retrofit2.http.Query

interface DeviceApi {

    /** FCM 기기 토큰 등록·갱신. 로그인 후 및 토큰 갱신 시 호출한다. */
    @PUT("api/v1/devices/token")
    suspend fun registerToken(
        @Header("Authorization") authorization: String,
        @Body request: DeviceTokenRequestDto
    ): Response<Unit>

    /** FCM 기기 토큰 삭제. 로그아웃·회원탈퇴 시 호출한다. */
    @DELETE("api/v1/devices/token")
    suspend fun unregisterToken(
        @Header("Authorization") authorization: String,
        @Query("token") token: String
    ): Response<Unit>
}
