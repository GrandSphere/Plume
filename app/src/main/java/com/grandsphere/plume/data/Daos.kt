package com.grandsphere.plume.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WeightDao {
    @Query("SELECT * FROM entries ORDER BY epochDay ASC, minuteOfDay ASC, id ASC")
    fun observeEntries(): Flow<List<Entry>>

    @Query("SELECT * FROM days ORDER BY epochDay ASC")
    fun observeDays(): Flow<List<DayLog>>

    @Query("SELECT * FROM profile WHERE id = 1")
    fun observeProfile(): Flow<Profile?>

    @Query("SELECT * FROM settings WHERE id = 1")
    fun observeSettings(): Flow<AppSettings?>

    @Query("SELECT * FROM profile WHERE id = 1")
    suspend fun getProfile(): Profile?

    @Query("SELECT * FROM settings WHERE id = 1")
    suspend fun getSettings(): AppSettings?

    @Query("SELECT * FROM entries WHERE id = :id")
    suspend fun getEntry(id: Long): Entry?

    @Query("SELECT * FROM days WHERE epochDay = :epochDay")
    suspend fun getDay(epochDay: Long): DayLog?

    @Query("SELECT COUNT(*) FROM entries WHERE epochDay = :epochDay")
    suspend fun countEntries(epochDay: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: Entry): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntries(entries: List<Entry>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDay(day: DayLog)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDays(days: List<DayLog>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: Profile)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: AppSettings)

    @Query("DELETE FROM entries WHERE id IN (:ids)")
    suspend fun deleteEntries(ids: List<Long>)

    @Query("DELETE FROM entries WHERE epochDay IN (:epochDays)")
    suspend fun deleteEntriesOnDays(epochDays: List<Long>)

    @Query("DELETE FROM days WHERE epochDay = :epochDay")
    suspend fun deleteDay(epochDay: Long)

    @Query("DELETE FROM days WHERE epochDay IN (:epochDays)")
    suspend fun deleteDays(epochDays: List<Long>)

    @Query("DELETE FROM entries")
    suspend fun deleteAllEntries()

    @Query("DELETE FROM days")
    suspend fun deleteAllDays()
}
