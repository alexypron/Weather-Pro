package com.example.data.local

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

@Entity(tableName = "saved_locations")
data class SavedLocationEntity(
  @PrimaryKey val locationKey: String,
  val name: String,
  val region: String,
  val country: String,
  val latitude: Double,
  val longitude: Double,
  val timezone: String,
  val isCurrentGps: Boolean = false,
  val addedAtEpochMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "weather_cache")
data class WeatherCacheEntity(
  @PrimaryKey val locationKey: String,
  val payloadJson: String,
  val cachedTempC: Double,
  val cachedWeatherCode: Int,
  val cachedIsDay: Boolean,
  val cachedCondition: String,
  val updatedAtEpochMs: Long,
)

@Dao
interface WeatherDao {
  @Query("SELECT * FROM saved_locations ORDER BY isCurrentGps DESC, addedAtEpochMs ASC")
  fun observeSavedLocations(): Flow<List<SavedLocationEntity>>

  @Query("SELECT * FROM saved_locations WHERE locationKey = :key LIMIT 1")
  suspend fun getSavedLocation(key: String): SavedLocationEntity?

  @Query("SELECT * FROM saved_locations ORDER BY isCurrentGps DESC, addedAtEpochMs ASC")
  suspend fun getAllSavedLocations(): List<SavedLocationEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertLocation(location: SavedLocationEntity)

  @Query("DELETE FROM saved_locations WHERE isCurrentGps = 1")
  suspend fun clearGpsLocations()

  @Query("DELETE FROM saved_locations WHERE locationKey = :key")
  suspend fun deleteLocation(key: String)

  @Query("SELECT * FROM weather_cache")
  fun observeAllCaches(): Flow<List<WeatherCacheEntity>>

  @Query("SELECT * FROM weather_cache WHERE locationKey = :key LIMIT 1")
  suspend fun getWeatherCache(key: String): WeatherCacheEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertWeatherCache(cache: WeatherCacheEntity)

  @Query("DELETE FROM weather_cache WHERE locationKey = :key")
  suspend fun deleteWeatherCache(key: String)
}

@Database(
  entities = [SavedLocationEntity::class, WeatherCacheEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class WeatherDatabase : RoomDatabase() {
  abstract fun weatherDao(): WeatherDao

  companion object {
    @Volatile private var instance: WeatherDatabase? = null

    fun getInstance(context: Context): WeatherDatabase =
      instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                WeatherDatabase::class.java,
                "weather_pro_db",
              )
              .build()
              .also { instance = it }
        }
  }
}
