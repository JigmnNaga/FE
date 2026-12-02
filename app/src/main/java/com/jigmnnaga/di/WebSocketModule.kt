package com.jigmnnaga.di

import android.util.Log
import com.jigmnnaga.BuildConfig
import com.jigmnnaga.core.datastore.JwtUtils
import com.jigmnnaga.core.datastore.TokenManager
import com.jigmnnaga.core.websocket.OkHttpStompTransportFactory
import com.jigmnnaga.core.websocket.StompClient
import com.jigmnnaga.core.websocket.StompTokenRefresh
import com.jigmnnaga.core.websocket.stompServerUrl
import com.jigmnnaga.domain.model.ReissueResult
import com.jigmnnaga.domain.repository.AuthRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object WebSocketModule {

    private const val PING_INTERVAL_SECONDS = 25L
    private const val STOMP_TAG = "StompClient"

    /**
     * 앱 전체에서 STOMP 연결 하나를 같이 쓴다. 연결이 죽은 걸 알아채도록 주기적으로 ping을 보낸다.
     * 연결하기 전에 액세스 토큰이 만료됐으면 리프레시 토큰으로 새로 받는다(스플래시와 같은 재발급).
     */
    @Provides
    @Singleton
    fun provideStompClient(
        okHttpClient: OkHttpClient,
        tokenManager: TokenManager,
        authRepository: AuthRepository
    ): StompClient =
        StompClient(
            serverUrl = stompServerUrl(BuildConfig.BASE_URL),
            accessToken = { tokenManager.accessToken.first() },
            transportFactory = OkHttpStompTransportFactory(
                okHttpClient.newBuilder().pingInterval(PING_INTERVAL_SECONDS, TimeUnit.SECONDS).build()
            ),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            accessTokens = tokenManager.accessToken,
            onErrorFrame = { code, message -> Log.w(STOMP_TAG, "ERROR 프레임 수신: code=$code, message=$message") },
            isAccessTokenExpired = { token -> JwtUtils.isExpired(token) },
            refreshAccessToken = {
                when (authRepository.reissueTokens()) {
                    ReissueResult.Success -> StompTokenRefresh.REFRESHED
                    ReissueResult.TokenInvalidOrExpired -> StompTokenRefresh.LOGIN_REQUIRED
                    is ReissueResult.NetworkError, is ReissueResult.ServerError -> StompTokenRefresh.FAILED
                }
            }
        )
}

/**
 * Hilt가 직접 만들지 않는 화면 ViewModel에 STOMP 클라이언트를 넘겨 주기 위한 진입점이다.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface StompEntryPoint {
    fun stompClient(): StompClient
}
