package com.rmc8.android.urara.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import com.rmc8.android.urara.data.remote.model.TimelineResponse
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Entity(
    tableName = "cached_timelines",
    primaryKeys = ["accountDid", "feedKey"],
)
data class CachedTimelineEntity(
    val accountDid: String,
    val feedKey: String,
    val payloadJson: String,
    val updatedAtEpochMs: Long,
)

@Dao
interface TimelineCacheDao {
    @Query("SELECT * FROM cached_timelines WHERE accountDid = :accountDid AND feedKey = :feedKey LIMIT 1")
    suspend fun getTimeline(
        accountDid: String,
        feedKey: String,
    ): CachedTimelineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTimeline(entity: CachedTimelineEntity)

    @Query("DELETE FROM cached_timelines WHERE accountDid = :accountDid")
    suspend fun clearForAccount(accountDid: String)

    @Query("DELETE FROM cached_timelines")
    suspend fun clearAll()
}

@Database(
    entities = [CachedTimelineEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class UraraDatabase : RoomDatabase() {
    abstract fun timelineCacheDao(): TimelineCacheDao
}

interface TimelineCacheStore {
    suspend fun getCachedTimeline(
        accountDid: String,
        feedKey: String,
    ): TimelineResponse?

    suspend fun saveTimeline(
        accountDid: String,
        feedKey: String,
        response: TimelineResponse,
    )

    suspend fun clearForAccount(accountDid: String)

    suspend fun clearAll()
}

@Singleton
class RoomTimelineCacheStore
    @Inject
    constructor(
        private val dao: TimelineCacheDao,
        private val json: Json,
    ) : TimelineCacheStore {
        override suspend fun getCachedTimeline(
            accountDid: String,
            feedKey: String,
        ): TimelineResponse? {
            val entity = dao.getTimeline(accountDid, feedKey) ?: return null
            return runCatching { json.decodeFromString<TimelineResponse>(entity.payloadJson) }.getOrNull()
        }

        override suspend fun saveTimeline(
            accountDid: String,
            feedKey: String,
            response: TimelineResponse,
        ) {
            val trimmed = response.copy(feed = response.feed.take(50))
            val encoded = json.encodeToString(trimmed)
            dao.upsertTimeline(
                CachedTimelineEntity(
                    accountDid = accountDid,
                    feedKey = feedKey,
                    payloadJson = encoded,
                    updatedAtEpochMs = System.currentTimeMillis(),
                ),
            )
        }

        override suspend fun clearForAccount(accountDid: String) {
            dao.clearForAccount(accountDid)
        }

        override suspend fun clearAll() {
            dao.clearAll()
        }
    }
