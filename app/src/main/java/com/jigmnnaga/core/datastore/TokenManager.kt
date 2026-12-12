package com.jigmnnaga.core.datastore

import kotlinx.coroutines.flow.Flow

interface TokenManager {

    val accessToken: Flow<String?>
    val refreshToken: Flow<String?>
    /** 현재 로그인된 회원의 ID. 미로그인 또는 로그아웃 시 null. */
    val memberId: Flow<Long?>

    suspend fun saveTokens(
        accessToken: String,
        refreshToken: String
    )

    /** 로그인 성공 시 호출하여 회원 ID를 저장한다. */
    suspend fun saveMemberId(memberId: Long)

    suspend fun clearTokens()

    suspend fun isAccessTokenExpired(): Boolean

    suspend fun isRefreshTokenExpired(): Boolean

    suspend fun validateAndClearInvalidTokens(): Boolean
}