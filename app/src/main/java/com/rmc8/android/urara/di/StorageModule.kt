package com.rmc8.android.urara.di

import com.rmc8.android.urara.data.local.DataStoreSessionStore
import com.rmc8.android.urara.data.local.DataStoreThemePreferencesStore
import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.data.local.ThemePreferencesStore
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class StorageModule {

    @Binds
    @Singleton
    abstract fun bindSessionStore(impl: DataStoreSessionStore): SessionStore

    @Binds
    @Singleton
    abstract fun bindThemePreferencesStore(impl: DataStoreThemePreferencesStore): ThemePreferencesStore
}
