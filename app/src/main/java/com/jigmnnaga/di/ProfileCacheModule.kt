package com.jigmnnaga.di

import com.jigmnnaga.core.datastore.ProfileCache
import com.jigmnnaga.core.datastore.ProfileCacheImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ProfileCacheModule {

    @Binds
    @Singleton
    abstract fun bindProfileCache(impl: ProfileCacheImpl): ProfileCache
}
