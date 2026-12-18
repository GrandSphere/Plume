package com.grandsphere.plume.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.grandsphere.plume.PlumeApp
import com.grandsphere.plume.data.AppSettings
import com.grandsphere.plume.data.BackupJson
import com.grandsphere.plume.data.DayLog
import com.grandsphere.plume.data.Entry
import com.grandsphere.plume.data.Profile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class Snapshot(
    val ready: Boolean = false,
    val entries: List<Entry> = emptyList(),
    val days: List<DayLog> = emptyList(),
    val profile: Profile = Profile(),
    val settings: AppSettings = AppSettings(),
)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as PlumeApp).repository
    private val ready = MutableStateFlow(false)
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    val snapshot: StateFlow<Snapshot> = combine(
        ready,
        repo.observeEntries(),
        repo.observeDays(),
        repo.observeProfile(),
        repo.observeSettings(),
    ) { isReady, entries, days, profile, settings ->
        Snapshot(isReady, entries, days, profile, settings)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Snapshot())

    init {
        viewModelScope.launch {
            repo.ensureRows()
            ready.value = true
        }
    }

    fun exportJson(): String {
        val snap = snapshot.value
        return BackupJson.export(snap.profile, snap.days, snap.entries, snap.settings)
    }

    fun saveSettings(settings: AppSettings) {
        viewModelScope.launch {
            repo.saveSettings(settings)
            _messages.emit("Settings saved")
        }
    }

    fun clearData() {
        viewModelScope.launch {
            repo.clearLog()
            _messages.emit("Cleared")
        }
    }

    fun importDatabase(bytes: ByteArray, onRestart: () -> Unit) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.replaceDatabaseFile(bytes) }
            onRestart()
        }
    }

    fun updateSettings(block: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            repo.saveSettings(block(repo.getSettings()))
        }
    }

    fun saveProfile(profile: Profile) {
        viewModelScope.launch { repo.saveProfile(profile) }
    }

    fun saveEntry(entry: Entry, day: DayLog, onDone: () -> Unit) {
        viewModelScope.launch {
            repo.saveEntry(entry, day)
            onDone()
        }
    }

    fun saveDay(day: DayLog) {
        viewModelScope.launch { repo.saveDay(day) }
    }

    fun deleteEntries(ids: List<Long>) {
        viewModelScope.launch { repo.deleteEntries(ids) }
    }

    fun deleteEpochDays(epochDays: List<Long>) {
        viewModelScope.launch { repo.deleteEpochDays(epochDays) }
    }

    fun writeText(uri: Uri, text: String, success: String = "Exported") {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val app = getApplication<Application>()
                    app.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }
                        ?: error("no stream")
                }.isSuccess
            }
            _messages.emit(if (ok) success else "Export failed")
        }
    }

    fun importText(text: String, onDone: () -> Unit) {
        viewModelScope.launch {
            val message = runCatching {
                repo.replaceAll(BackupJson.parse(text))
                "Imported"
            }.getOrElse { if (it.message == "FORMAT") "Not a Plume file" else "Import failed" }
            _messages.emit(message)
            if (message == "Imported") onDone()
        }
    }

    suspend fun databaseFile(): File {
        val file = File(getApplication<Application>().cacheDir, "export/Plume.db")
        repo.copyDatabase(file)
        return file
    }

    fun writeDatabase(uri: Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val file = databaseFile()
                    val app = getApplication<Application>()
                    app.contentResolver.openOutputStream(uri)?.use { out ->
                        file.inputStream().use { it.copyTo(out) }
                    } ?: error("no stream")
                }.isSuccess
            }
            _messages.emit(if (ok) "Exported" else "Export failed")
        }
    }
}
