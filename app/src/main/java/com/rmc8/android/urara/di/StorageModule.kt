package com.rmc8.android.urara.di

import android.content.Context
import androidx.room.Room
import com.rmc8.android.urara.data.local.AndroidKeyStoreSessionCipher
import com.rmc8.android.urara.data.local.AppPreferencesStore
import com.rmc8.android.urara.data.local.DataStoreAppPreferencesStore
import com.rmc8.android.urara.data.local.DataStoreDraftStore
import com.rmc8.android.urara.data.local.DataStoreSessionStore
import com.rmc8.android.urara.data.local.DataStoreThemePreferencesStore
import com.rmc8.android.urara.data.local.DraftStore
import com.rmc8.android.urara.data.local.RoomTimelineCacheStore
import com.rmc8.android.urara.data.local.SessionCipher
import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.data.local.ThemePreferencesStore
import com.rmc8.android.urara.data.local.TimelineCacheDao
import com.rmc8.android.urara.data.local.TimelineCacheStore
import com.rmc8.android.urara.data.local.UraraDatabase
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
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
    abstract fun bindSessionCipher(impl: AndroidKeyStoreSessionCipher): SessionCipher

    @Binds
    @Singleton
    abstract fun bindThemePreferencesStore(impl: DataStoreThemePreferencesStore): ThemePreferencesStore

    @Binds
    @Singleton
    abstract fun bindAppPreferencesStore(impl: DataStoreAppPreferencesStore): AppPreferencesStore

    @Binds
    @Singleton
    abstract fun bindDraftStore(impl: DataStoreDraftStore): DraftStore

    @Binds
    @Singleton
    abstract fun bindTimelineCacheStore(impl: RoomTimelineCacheStore): TimelineCacheStore

    companion object {
        @Provides
        @Singleton
        fun provideUraraDatabase(
            @ApplicationContext context: Context,
        ): UraraDatabase =
            Room
                .databaseBuilder(
                    context,
                    UraraDatabase::class.java,
                    "urara.db",
                ).fallbackToDestructiveMigration(dropAllTables = true)
                .build()

        @Provides
        fun provideTimelineCacheDao(database: UraraDatabase): TimelineCacheDao = database.timelineCacheDao()
    }
}
