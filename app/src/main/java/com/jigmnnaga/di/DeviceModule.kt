package com.jigmnnaga.di

import com.jigmnnaga.data.remote.api.DeviceApi
import com.jigmnnaga.data.repository.DeviceRepositoryImpl
import com.jigmnnaga.data.repository.FcmTokenManager
import com.jigmnnaga.domain.repository.DeviceRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DeviceModule {

    @Binds
    @Singleton
    abstract fun bindDeviceRepository(
        impl: DeviceRepositoryImpl
    ): DeviceRepository

    companion object {
        @Provides
        @Singleton
        fun provideDeviceApi(retrofit: Retrofit): DeviceApi =
            retrofit.create(DeviceApi::class.java)
    }
}

/**
 * [com.jigmnnaga.presentation.common.splash.SplashViewModel]에서
 * FCM 토큰을 등록할 수 있도록 하는 진입점.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface FcmTokenEntryPoint {
    fun fcmTokenManager(): FcmTokenManager
}
