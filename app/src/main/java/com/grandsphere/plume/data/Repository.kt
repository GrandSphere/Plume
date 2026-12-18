package com.grandsphere.plume.data

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

class Repository(private val context: Context) {
    private val db = AppDatabase.create(context)
    private val dao = db.weightDao()

    fun observeEntries(): Flow<List<Entry>> = dao.observeEntries()
    fun observeDays(): Flow<List<DayLog>> = dao.observeDays()
    fun observeProfile(): Flow<Profile> = dao.observeProfile().map { it ?: Profile() }
    fun observeSettings(): Flow<AppSettings> = dao.observeSettings().map { it ?: AppSettings() }

    suspend fun ensureRows() {
        if (dao.getProfile() == null) dao.upsertProfile(Profile())
        if (dao.getSettings() == null) dao.upsertSettings(AppSettings())
    }

    suspend fun getSettings(): AppSettings = dao.getSettings() ?: AppSettings()

    suspend fun saveSettings(settings: AppSettings) {
        dao.upsertSettings(settings.copy(id = 1))
    }

    suspend fun saveProfile(profile: Profile) {
        dao.upsertProfile(profile.copy(id = 1))
    }

    suspend fun saveEntry(entry: Entry, day: DayLog) {
        db.withTransaction {
            val previous = if (entry.id != 0L) dao.getEntry(entry.id) else null
            dao.upsertEntry(entry)
            dao.upsertDay(day.copy(epochDay = entry.epochDay))
            if (previous != null && previous.epochDay != entry.epochDay) prune(previous.epochDay)
        }
    }

    suspend fun saveDay(day: DayLog) {
        db.withTransaction {
            dao.upsertDay(day)
            prune(day.epochDay)
        }
    }

    suspend fun deleteEntries(ids: List<Long>) {
        if (ids.isEmpty()) return
        db.withTransaction {
            val days = ids.mapNotNull { dao.getEntry(it)?.epochDay }.toSet()
            dao.deleteEntries(ids)
            days.forEach { prune(it) }
        }
    }

    suspend fun deleteEpochDays(epochDays: List<Long>) {
        if (epochDays.isEmpty()) return
        db.withTransaction {
            dao.deleteEntriesOnDays(epochDays)
            dao.deleteDays(epochDays)
        }
    }

    private suspend fun prune(epochDay: Long) {
        val day = dao.getDay(epochDay) ?: return
        if (dao.countEntries(epochDay) == 0 && day.note.isBlank() && !day.cheated && !day.exercised) {
            dao.deleteDay(epochDay)
        }
    }

    suspend fun clearLog() {
        db.withTransaction {
            dao.deleteAllEntries()
            dao.deleteAllDays()
        }
    }

    suspend fun replaceAll(parsed: BackupJson.Parsed) {
        db.withTransaction {
            dao.deleteAllEntries()
            dao.deleteAllDays()
            dao.upsertProfile(parsed.profile.copy(id = 1))
            dao.upsertSettings(parsed.settings.copy(id = 1))
            if (parsed.days.isNotEmpty()) dao.upsertDays(parsed.days)
            if (parsed.entries.isNotEmpty()) dao.upsertEntries(parsed.entries)
        }
    }

    suspend fun copyDatabase(dest: File) {
        withContext(Dispatchers.IO) {
            val database = db.openHelper.writableDatabase
            database.query("PRAGMA wal_checkpoint(FULL)").use { cursor ->
                cursor.moveToFirst()
            }
            val source = context.getDatabasePath("Plume.db")
            dest.parentFile?.mkdirs()
            source.copyTo(dest, overwrite = true)
        }
    }

    fun replaceDatabaseFile(bytes: ByteArray) {
        db.close()
        val dest = context.getDatabasePath("Plume.db")
        dest.parentFile?.mkdirs()
        dest.writeBytes(bytes)
        File(dest.path + "-wal").delete()
        File(dest.path + "-shm").delete()
    }
}
