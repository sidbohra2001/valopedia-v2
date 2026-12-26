package com.valopedia.core.database

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cache_entries")
data class CacheEntryEntity(
    @PrimaryKey val cacheKey: String,
    val payloadJson: String,
    val fetchedAtMillis: Long
)

@Entity(tableName = "favorite_teams")
data class FavoriteTeamEntity(
    @PrimaryKey val teamKey: String,
    val name: String,
    val regionSlug: String,
    val regionName: String,
    val logoUrl: String,
    val rank: Int,
    val country: String,
    val record: String,
    val earnings: String,
    val teamUrl: String,
    val addedAtMillis: Long
)

@Dao
interface CacheDao {
    @Query("SELECT * FROM cache_entries WHERE cacheKey = :key LIMIT 1")
    suspend fun get(key: String): CacheEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: CacheEntryEntity)

    @Query("DELETE FROM cache_entries WHERE cacheKey = :key")
    suspend fun delete(key: String)

    @Query("DELETE FROM cache_entries")
    suspend fun clearAll()
}

@Dao
interface FavoriteTeamDao {
    @Query("SELECT * FROM favorite_teams ORDER BY addedAtMillis DESC")
    fun observeAll(): Flow<List<FavoriteTeamEntity>>

    @Query("SELECT teamKey FROM favorite_teams")
    fun observeKeys(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FavoriteTeamEntity)

    @Query("DELETE FROM favorite_teams WHERE teamKey = :key")
    suspend fun delete(key: String)
}

@Database(
    entities = [CacheEntryEntity::class, FavoriteTeamEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ValopediaDatabase : RoomDatabase() {
    abstract fun cacheDao(): CacheDao
    abstract fun favoriteTeamDao(): FavoriteTeamDao

    companion object {
        @Volatile
        private var instance: ValopediaDatabase? = null

        fun getInstance(context: Context): ValopediaDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ValopediaDatabase::class.java,
                    "valopedia_v2.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { instance = it }
            }
    }
}
