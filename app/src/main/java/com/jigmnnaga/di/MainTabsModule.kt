package com.jigmnnaga.di

import com.jigmnnaga.domain.repository.MypageRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Hilt가 직접 만들지 않는 MainTabsViewModel에 저장소를 넘겨 주기 위한 진입점이다.
 * MypageRepository 바인딩은 [MypageModule]에서 제공한다.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface MainTabsEntryPoint {
    fun mypageRepository(): MypageRepository
}
