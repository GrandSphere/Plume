package com.grandsphere.plume.ui

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import kotlinx.coroutines.flow.MutableSharedFlow
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.grandsphere.plume.data.AppSettings
import com.grandsphere.plume.data.DayLog
import com.grandsphere.plume.data.Entry
import com.grandsphere.plume.stats.buildOverview
import com.grandsphere.plume.ui.chrome.PlumeAlertDialog
import com.grandsphere.plume.ui.theme.PlumeTheme
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    private val shares = MutableSharedFlow<Intent>(extraBufferCapacity = 1)

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        intent?.let { incoming ->
            if (incoming.action == Intent.ACTION_SEND || incoming.action == Intent.ACTION_VIEW) {
                shares.tryEmit(incoming)
            }
        }
        setContent {
            val vm: AppViewModel = viewModel()
            val snap by vm.snapshot.collectAsStateWithLifecycle()
            val context = LocalContext.current
            LaunchedEffect(Unit) {
                vm.messages.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
            }
            var stack by rememberSaveable { mutableStateOf("log") }
            var settingsDraft by remember { mutableStateOf<AppSettings?>(null) }
            var pendingImport by remember { mutableStateOf<String?>(null) }
            var dayEditor by rememberSaveable { mutableStateOf(false) }
            var menuOpen by rememberSaveable { mutableStateOf(false) }
            var groupOpen by rememberSaveable { mutableStateOf(false) }
            val route = stack.substringAfterLast("|")
            val scope = rememberCoroutineScope()
            val createJson = androidx.activity.compose.rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json"),
            ) { uri -> if (uri != null) vm.writeText(uri, vm.exportJson()) }
            val createDb = androidx.activity.compose.rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/octet-stream"),
            ) { uri -> if (uri != null) vm.writeDatabase(uri) }
            val openImport = androidx.activity.compose.rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument(),
            ) { uri ->
                if (uri == null) return@rememberLauncherForActivityResult
                val text = context.contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() }
                if (text != null) pendingImport = text
            }
            val createTemplate = androidx.activity.compose.rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json"),
            ) { uri ->
                if (uri != null) vm.writeText(uri, com.grandsphere.plume.data.BackupJson.importTemplate(), "Saved")
            }
            var pendingDatabase by remember { mutableStateOf<ByteArray?>(null) }
            LaunchedEffect(Unit) {
                shares.collect { incoming ->
                    val payload = readShared(context, incoming) ?: return@collect
                    when {
                        isSqlite(payload.bytes) || payload.name.endsWith(".db", ignoreCase = true) ->
                            pendingDatabase = payload.bytes
                        payload.text.trimStart().startsWith("{") -> pendingImport = payload.text
                        else -> Toast.makeText(context, "Not a Plume file", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            LaunchedEffect(route, snap.ready) {
                if (!snap.ready) return@LaunchedEffect
                if (route == "settings") {
                    if (settingsDraft == null) settingsDraft = snap.settings
                } else {
                    settingsDraft = null
                }
                if (!route.startsWith("day:")) dayEditor = false
            }
            fun push(next: String) {
                stack = "$stack|$next"
            }
            fun pop() {
                if (stack.contains("|")) stack = stack.substringBeforeLast("|")
            }
            val themed = settingsDraft ?: snap.settings
            PlumeTheme(
                fontScale = themed.fontScale,
                appFontColor = themed.appFontColor,
                backgroundColor = themed.bgColor,
                actionColor = themed.actionColor,
            ) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    if (snap.ready) {
                        SideMenu(
                            open = menuOpen,
                            onOpen = { menuOpen = true },
                            onClose = { menuOpen = false },
                            onGroup = { menuOpen = false; groupOpen = true },
                            onOverview = { menuOpen = false; push("overview") },
                            onProfile = { menuOpen = false; push("profile") },
                            onNotes = { menuOpen = false; push("notes") },
                            onAbout = { menuOpen = false; push("about") },
                            onSettings = { menuOpen = false; push("settings") },
                        ) {
                        AppBody(
                            snap = snap,
                            route = route,
                            dayEditor = dayEditor,
                            settingsDraft = settingsDraft,
                            onDayEditor = { dayEditor = it },
                            onDraft = { settingsDraft = it },
                            onPush = { push(it) },
                            onPop = { pop() },
                            vm = vm,
                            onExportJson = { createJson.launch("Plume.json") },
                            onShareJson = {
                                val file = File(context.cacheDir, "export/Plume.json")
                                file.parentFile?.mkdirs()
                                file.writeText(vm.exportJson())
                                shareFile(context, file, "application/json")
                            },
                            onImport = { openImport.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            onCreateTemplate = { createTemplate.launch("plume-import-template.json") },
                            onClearData = { vm.clearData() },
                            onExportDb = { createDb.launch("Plume.db") },
                            onShareDb = {
                                scope.launch {
                                    runCatching { shareFile(context, vm.databaseFile(), "application/octet-stream") }
                                        .onFailure { Toast.makeText(context, "Export failed", Toast.LENGTH_SHORT).show() }
                                }
                            },
                            onMenu = { menuOpen = true },
                        )
                        }
                        if (groupOpen) {
                            PlumeAlertDialog(
                                onDismissRequest = { groupOpen = false },
                                title = { Text("Group") },
                                text = {
                                    androidx.compose.foundation.layout.Column {
                                        Grouping.entries.forEach { item ->
                                            TextButton(
                                                onClick = {
                                                    vm.updateSettings { it.copy(listGrouping = item.name) }
                                                    groupOpen = false
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                            ) {
                                                Text(
                                                    item.name.lowercase().replaceFirstChar { it.uppercase() },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    textAlign = TextAlign.Start,
                                                )
                                            }
                                        }
                                    }
                                },
                                confirmButton = {
                                    TextButton(onClick = { groupOpen = false }) { Text("Close") }
                                },
                            )
                        }
                    }
                }
                val importing = pendingImport
                if (importing != null) {
                    PlumeAlertDialog(
                        onDismissRequest = { pendingImport = null },
                        title = { Text("Import") },
                        text = { Text("Replace all data with this file?") },
                        confirmButton = {
                            TextButton(onClick = {
                                pendingImport = null
                                vm.importText(importing) { stack = "log" }
                            }) { Text("Replace") }
                        },
                        dismissButton = {
                            TextButton(onClick = { pendingImport = null }) { Text("Cancel") }
                        },
                    )
                }
                val database = pendingDatabase
                if (database != null) {
                    PlumeAlertDialog(
                        onDismissRequest = { pendingDatabase = null },
                        title = { Text("Import") },
                        text = { Text("Replace all data with this database?") },
                        confirmButton = {
                            TextButton(onClick = {
                                pendingDatabase = null
                                vm.importDatabase(database) { restartApp() }
                            }) { Text("Replace") }
                        },
                        dismissButton = {
                            TextButton(onClick = { pendingDatabase = null }) { Text("Cancel") }
                        },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == Intent.ACTION_SEND || intent.action == Intent.ACTION_VIEW) {
            shares.tryEmit(intent)
        }
    }

    private fun restartApp() {
        val launch = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        if (launch != null) startActivity(launch)
        finishAffinity()
        Runtime.getRuntime().exit(0)
    }
}

@Composable
private fun AppBody(
    snap: Snapshot,
    route: String,
    dayEditor: Boolean,
    settingsDraft: AppSettings?,
    onDayEditor: (Boolean) -> Unit,
    onDraft: (AppSettings) -> Unit,
    onPush: (String) -> Unit,
    onPop: () -> Unit,
    vm: AppViewModel,
    onExportJson: () -> Unit,
    onShareJson: () -> Unit,
    onImport: () -> Unit,
    onCreateTemplate: () -> Unit,
    onClearData: () -> Unit,
    onExportDb: () -> Unit,
    onShareDb: () -> Unit,
    onMenu: () -> Unit,
) {
    val height = snap.profile.heightCm
    val weighIns = snap.entries
    val days = snap.days
    val present = presentDays(weighIns, days)
    val gender = snap.profile.genderEnum()
    fun cards(
        groups: List<Pair<String, Set<Long>>>,
        titleFor: (Set<Long>, String) -> String,
        routeFor: (String) -> String,
        showChange: Boolean,
        showCounts: Boolean,
    ) = periodCards(
        groups, titleFor, routeFor, weighIns, days, height, showChange, showCounts,
        snap.settings.showBodyFat, gender,
    )
    when {
        route == "log" -> {
            val grouping = Grouping.entries.find { it.name == snap.settings.listGrouping } ?: Grouping.MONTH
            val groups = rootGroups(grouping, present)
            LogScreen(
                title = "Plume",
                isRoot = true,
                rows = cards(
                    groups = groups,
                    titleFor = { _, key -> rootTitle(grouping, key) },
                    routeFor = { key -> rootRoute(grouping, key) },
                    showChange = grouping != Grouping.DAY,
                    showCounts = grouping != Grouping.DAY,
                ),
                grouping = grouping,
                onGrouping = { chosen -> vm.updateSettings { it.copy(listGrouping = chosen.name) } },
                onOpen = onPush,
                onAdd = { onPush("edit:0:-1") },
                onDeleteDays = vm::deleteEpochDays,
                showTabs = snap.settings.showLogTabs,
                showBodyFat = snap.settings.showBodyFat,
                gender = gender,
                onMenu = onMenu,
                onBack = onPop,
            )
        }
        route.startsWith("year:") -> {
            val year = route.removePrefix("year:").toInt()
            val groups = present.filter { LocalDate.ofEpochDay(it).year == year }
                .groupBy { LocalDate.ofEpochDay(it).monthValue }
                .entries.sortedByDescending { it.key }
                .map { (month, members) -> "m${year * 100 + month}" to members.toSet() }
            LogScreen(
                title = year.toString(),
                isRoot = false,
                rows = cards(
                    groups = groups,
                    titleFor = { _, key ->
                        val raw = key.removePrefix("m").toInt()
                        formatMonth(raw / 100, raw % 100, false)
                    },
                    routeFor = { key ->
                        val raw = key.removePrefix("m").toInt()
                        "month:${raw / 100}-${raw % 100}"
                    },
                    showChange = true,
                    showCounts = true,
                ),
                onMenu = onMenu,
                onOpen = onPush,
                onAdd = { onPush("edit:0:-1") },
                onDeleteDays = vm::deleteEpochDays,
                onBack = onPop,
            )
        }
        route.startsWith("month:") -> {
            val bits = route.removePrefix("month:").split("-")
            val year = bits[0].toInt()
            val month = bits[1].toInt()
            val groups = present.filter {
                val date = LocalDate.ofEpochDay(it)
                date.year == year && date.monthValue == month
            }.sortedDescending().map { "d$it" to setOf(it) }
            LogScreen(
                title = formatMonth(year, month, true),
                isRoot = false,
                rows = cards(
                    groups = groups,
                    titleFor = { _, key -> formatDay(key.removePrefix("d").toLong(), false) },
                    routeFor = { key -> "day:${key.removePrefix("d")}" },
                    showChange = false,
                    showCounts = false,
                ),
                showBodyFat = snap.settings.showBodyFat,
                gender = gender,
                onMenu = onMenu,
                onOpen = onPush,
                onAdd = { onPush("edit:0:-1") },
                onDeleteDays = vm::deleteEpochDays,
                onBack = onPop,
            )
        }
        route.startsWith("week:") -> {
            val start = route.removePrefix("week:").toLong()
            val end = start + 6
            val crosses = LocalDate.ofEpochDay(start).year != LocalDate.ofEpochDay(end).year
            val groups = present.filter { it in start..end }.sortedDescending().map { "d$it" to setOf(it) }
            LogScreen(
                title = formatWeek(start),
                isRoot = false,
                rows = cards(
                    groups = groups,
                    titleFor = { _, key -> formatDay(key.removePrefix("d").toLong(), crosses) },
                    routeFor = { key -> "day:${key.removePrefix("d")}" },
                    showChange = false,
                    showCounts = false,
                ),
                showBodyFat = snap.settings.showBodyFat,
                gender = gender,
                onMenu = onMenu,
                onOpen = onPush,
                onAdd = { onPush("edit:0:-1") },
                onDeleteDays = vm::deleteEpochDays,
                onBack = onPop,
            )
        }
        route.startsWith("day:") -> {
            val epoch = route.removePrefix("day:").toLong()
            val dayEntries = weighIns.filter { it.epochDay == epoch }
                .sortedWith(compareBy({ it.minuteOfDay }, { it.id }))
            val dayLog = days.find { it.epochDay == epoch }
            val keep = dayEntries.isNotEmpty() ||
                dayLog?.note?.isNotBlank() == true ||
                dayLog?.cheated == true ||
                dayLog?.exercised == true
            LaunchedEffect(keep) {
                if (!keep) onPop()
            }
            LogScreen(
                title = formatDay(epoch, true),
                isRoot = false,
                rows = emptyList(),
                entries = dayEntries,
                heightCm = height,
                gender = gender,
                showBodyFat = snap.settings.showBodyFat,
                day = dayLog,
                onMenu = onMenu,
                onOpen = onPush,
                onAdd = { onPush("edit:0:$epoch") },
                onDeleteDays = vm::deleteEpochDays,
                onDeleteEntries = vm::deleteEntries,
                onEditDay = { onDayEditor(true) },
                onBack = onPop,
            )
            if (dayEditor) {
                DayDialog(
                    day = dayLog ?: DayLog(epoch),
                    onDismiss = { onDayEditor(false) },
                    onSave = vm::saveDay,
                )
            }
        }
        route == "overview" -> OverviewScreen(
            model = buildOverview(
                weighIns.map { it.toWeighIn() },
                days.map { it.toNote() },
                gender,
                height,
                snap.profile.desiredWeightKg,
                snap.profile.targetBmi,
                snap.profile.exercisePerWeek,
                snap.profile.cheatsPerWeek,
            ),
            onGraph = { onPush("graph") },
            onGirth = { onPush("graph:$it") },
            onBack = onPop,
        )
        route == "notes" -> NotesScreen(
            entries = weighIns,
            days = days,
            onOpenDay = { onPush("day:$it") },
            onBack = onPop,
        )
        route == "about" -> AboutScreen(onBack = onPop)
        route == "graph" || route.startsWith("graph:") -> GraphScreen(
            entries = weighIns,
            days = days,
            settings = snap.settings,
            onSettings = vm::updateSettings,
            girth = route.removePrefix("graph:").takeIf { route.startsWith("graph:") },
            onBack = onPop,
        )
        route == "profile" -> ProfileScreen(
            profile = snap.profile,
            onSave = vm::saveProfile,
            onBack = onPop,
        )
        route == "settings" -> SettingsScreen(
            draft = settingsDraft ?: snap.settings,
            onDraft = onDraft,
            onSave = { vm.saveSettings(settingsDraft ?: snap.settings) },
            onExportJson = onExportJson,
            onShareJson = onShareJson,
            onImport = onImport,
            onCreateTemplate = onCreateTemplate,
            onExportDatabase = onExportDb,
            onShareDatabase = onShareDb,
            onClearData = onClearData,
            onBack = onPop,
        )
        route.startsWith("edit:") -> {
            val bits = route.split(":")
            val id = bits.getOrNull(1)?.toLongOrNull() ?: 0L
            val preset = bits.getOrNull(2)?.toLongOrNull()
            val existing = weighIns.find { it.id == id }
            if (id != 0L && existing == null) {
                LaunchedEffect(route) { onPop() }
            } else {
                EditorScreen(
                    existing = existing,
                    presetEpoch = preset,
                    heightCm = height,
                    days = days,
                    onSave = { entry, day -> vm.saveEntry(entry, day) { onPop() } },
                    onBack = onPop,
                )
            }
        }
    }
}

private data class SharedPayload(val name: String, val bytes: ByteArray) {
    val text: String get() = bytes.toString(Charsets.UTF_8)
}

private fun readShared(context: android.content.Context, intent: Intent): SharedPayload? {
    val uri: Uri = when (intent.action) {
        Intent.ACTION_SEND -> {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
        }
        Intent.ACTION_VIEW -> intent.data
        else -> null
    } ?: return null
    val name = uri.lastPathSegment.orEmpty()
    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
    return SharedPayload(name, bytes)
}

private fun isSqlite(bytes: ByteArray): Boolean {
    val header = "SQLite format 3"
    return bytes.size >= header.length && bytes.decodeToString(0, header.length) == header
}

private fun shareFile(context: android.content.Context, file: File, mime: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = mime
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        clipData = ClipData.newRawUri(file.name, uri)
    }
    context.startActivity(Intent.createChooser(send, "Share"))
}
