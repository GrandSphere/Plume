package com.grandsphere.plume.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grandsphere.plume.data.DayLog
import com.grandsphere.plume.data.Entry
import com.grandsphere.plume.stats.Gender
import com.grandsphere.plume.stats.PeriodStats
import com.grandsphere.plume.stats.periodStats
import com.grandsphere.plume.stats.weekStartEpoch
import com.grandsphere.plume.ui.chrome.ScreenBar
import com.grandsphere.plume.ui.chrome.SelectActions
import com.grandsphere.plume.ui.chrome.SymbolIcon
import com.grandsphere.plume.ui.chrome.chipColors
import com.grandsphere.plume.ui.theme.CheatRed
import com.grandsphere.plume.ui.theme.ExerciseGreen
import java.time.LocalDate

enum class Grouping { DAY, WEEK, MONTH, YEAR }

data class CardSpec(
    val key: String,
    val title: String,
    val stats: PeriodStats,
    val epochDays: List<Long>,
    val openRoute: String,
    val showChange: Boolean,
    val showCounts: Boolean,
    val heightMissing: Boolean,
    val bodyFat: Double? = null,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LogScreen(
    title: String,
    isRoot: Boolean,
    rows: List<CardSpec>,
    entries: List<Entry>? = null,
    heightCm: Double? = null,
    gender: Gender? = null,
    day: DayLog? = null,
    grouping: Grouping? = null,
    onGrouping: (Grouping) -> Unit = {},
    onOpen: (String) -> Unit,
    onAdd: () -> Unit,
    onDeleteDays: (List<Long>) -> Unit,
    onDeleteEntries: (List<Long>) -> Unit = {},
    onEditDay: (() -> Unit)? = null,
    onMenu: () -> Unit = {},
    showTabs: Boolean = false,
    showBodyFat: Boolean = false,
    onBack: () -> Unit,
) {
    var managing by rememberSaveable { mutableStateOf(false) }
    var selecting by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf(setOf<String>()) }
    val entryRows = entries
    val keys = entryRows?.map { "e${it.id}" } ?: rows.map { it.key }

    BackHandler(enabled = selecting || managing || !isRoot) {
        when {
            selecting -> {
                selecting = false
                selected = emptySet()
            }
            managing -> managing = false
            else -> onBack()
        }
    }

    fun beginSelect(key: String) {
        managing = true
        if (!selecting) {
            selecting = true
            selected = setOf(key)
        } else {
            selected = if (key in selected) selected - key else selected + key
        }
    }

    Column(Modifier.fillMaxSize()) {
        ScreenBar(
            title = when {
                selecting -> "${selected.size} selected"
                managing -> "Edit"
                else -> title
            },
            onBack = if (isRoot && !managing && !selecting) null else {
                {
                    when {
                        selecting -> {
                            selecting = false
                            selected = emptySet()
                        }
                        managing -> managing = false
                        else -> onBack()
                    }
                }
            },
            onMenu = if (isRoot && !managing && !selecting) onMenu else null,
            actions = {
                if (managing || selecting) {
                    SelectActions(
                        allSelected = keys.isNotEmpty() && selected.size == keys.size,
                        hasSelection = selected.isNotEmpty(),
                        onSelectAllOrNone = {
                            if (!selecting || selected.size != keys.size) {
                                selecting = true
                                selected = keys.toSet()
                            } else {
                                selected = emptySet()
                            }
                        },
                        onDeleteSelected = {
                            if (entryRows != null) {
                                onDeleteEntries(entryRows.filter { "e${it.id}" in selected }.map { it.id })
                            } else {
                                onDeleteDays(rows.filter { it.key in selected }.flatMap { it.epochDays }.distinct())
                            }
                            selected = emptySet()
                            selecting = false
                        },
                    )
                } else {
                    if (onEditDay != null) {
                        IconButton(onClick = { managing = true }) {
                            SymbolIcon("checklist", contentDescription = "Select", tint = MaterialTheme.colorScheme.onBackground, size = 24.dp)
                        }
                    }
                }
            },
        )
        if (isRoot && showTabs && grouping != null && !managing) {
            Row(
                Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Grouping.entries.forEach { item ->
                    FilterChip(
                        selected = grouping == item,
                        onClick = { onGrouping(item) },
                        label = { Text(item.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        colors = chipColors(),
                    )
                }
            }
        }
        if ((entryRows != null && entryRows.isEmpty()) || (entryRows == null && rows.isEmpty())) {
            Text(
                "No entries yet",
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                fontSize = 16.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .semantics { contentDescription = "No entries yet" }
                    .padding(16.dp),
            )
        } else if (entryRows != null) {
            LazyColumn(Modifier.weight(1f)) {
                items(entryRows, key = { it.id }) { entry ->
                    EntryCard(
                        entry = entry,
                        day = day,
                        entries = entryRows,
                        heightCm = heightCm,
                        showBodyFat = showBodyFat,
                        gender = gender,
                        heightMissing = heightCm == null && entry.weightKg != null,
                        managing = managing,
                        selecting = selecting,
                        checked = "e${entry.id}" in selected,
                        onOpen = { onOpen("edit:${entry.id}:-1") },
                        onToggle = { beginSelect("e${entry.id}") },
                        onDelete = { onDeleteEntries(listOf(entry.id)) },
                        onLongPress = { if (managing) beginSelect("e${entry.id}") },
                    )
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f)) {
                items(rows, key = { it.key }) { row ->
                    PeriodCard(
                        spec = row,
                        managing = managing,
                        selecting = selecting,
                        checked = row.key in selected,
                        onOpen = { onOpen(row.openRoute) },
                        onToggle = { beginSelect(row.key) },
                        onDelete = { onDeleteDays(row.epochDays) },
                        onLongPress = { if (managing) beginSelect(row.key) },
                    )
                }
            }
        }
        if (!managing && !selecting) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onEditDay != null) {
                    IconButton(onClick = onEditDay) {
                        SymbolIcon("edit", contentDescription = "Edit day", tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f), size = 24.dp)
                    }
                } else {
                    IconButton(onClick = { managing = true }) {
                        SymbolIcon("edit", contentDescription = "Edit", tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f), size = 24.dp)
                    }
                }
                IconButton(onClick = onAdd) {
                    SymbolIcon("add", contentDescription = "Add entry", tint = MaterialTheme.colorScheme.onBackground, size = 24.dp)
                }
            }
        } else {
            androidx.compose.foundation.layout.Spacer(
                Modifier.windowInsetsPadding(WindowInsets.navigationBars),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PeriodCard(
    spec: CardSpec,
    managing: Boolean,
    selecting: Boolean,
    checked: Boolean,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onLongPress: () -> Unit,
) {
    val talk = cardTalk(spec.title, spec.stats, spec.heightMissing, spec.showChange, spec.showCounts)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (checked) 0.7f else 0.4f),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .combinedClickable(
                        onClick = { if (selecting) onToggle() else onOpen() },
                        onLongClick = onLongPress,
                    )
                    .semantics {
                        role = Role.Button
                        contentDescription = talk
                        customActions = listOf(CustomAccessibilityAction("Select") { onToggle(); true })
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        spec.title,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 16.sp,
                        modifier = Modifier
                            .weight(1f)
                            .clearAndSetSemantics {},
                    )
                    if (spec.stats.hasNote && !spec.showCounts) {
                        SymbolIcon(
                            "sticky_note_2",
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                            modifier = Modifier.clearAndSetSemantics {},
                        )
                    }
                }
                if (spec.stats.lowestWeightKg != null) {
                    WeightLine(
                        spec.stats.lowestWeightKg,
                        spec.stats.weightDayCheated,
                        spec.stats.weightDayExercised,
                        showMarks = !spec.showCounts,
                        bodyFat = spec.bodyFat,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                val detail = statLine(spec.stats, spec.heightMissing)
                if (detail.isNotEmpty()) {
                    Text(
                        detail,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                        fontSize = 12.sp,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .clearAndSetSemantics {},
                    )
                }
                val extra = extraLine(spec)
                if (extra.isNotEmpty()) {
                    Text(
                        extra,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .clearAndSetSemantics {},
                    )
                }
            }
            if (selecting) {
                IconButton(onClick = onToggle) {
                    SymbolIcon(
                        if (checked) "check_box" else "check_box_outline_blank",
                        contentDescription = if (checked) "Selected" else "Not selected",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
            } else if (managing) {
                IconButton(onClick = onDelete) {
                    SymbolIcon("close", contentDescription = "Delete", tint = MaterialTheme.colorScheme.onBackground)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EntryCard(
    entry: Entry,
    day: DayLog?,
    entries: List<Entry>?,
    heightCm: Double?,
    showBodyFat: Boolean,
    gender: Gender?,
    heightMissing: Boolean,
    managing: Boolean,
    selecting: Boolean,
    checked: Boolean,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onLongPress: () -> Unit,
) {
    val weigh = entry.toWeighIn()
    val stats = periodStats(setOf(entry.epochDay), listOf(weigh), listOfNotNull(day?.toNote()), heightCm)
    val shown = if (entry.weightKg == null) {
        stats
    } else {
        stats.copy(
            lowestWeightKg = entry.weightKg,
            weightDayCheated = day?.cheated == true,
            weightDayExercised = day?.exercised == true,
            hasNote = entry.note.isNotBlank(),
        )
    }
    val girths = girthBits(entry)
    val talk = buildString {
        append(formatClock(entry.minuteOfDay))
        if (entry.weightKg == null) append(". No weigh-in")
        else {
            append(". Weight ${formatNumber(entry.weightKg)} kilograms")
            if (heightMissing) append(". Set height in Profile")
            shown.bmi?.let { append(". BMI ${formatNumber(it)}") }
            shown.complexBmi?.let { append(". Complex BMI ${formatNumber(it)}") }
        }
        if (day?.cheated == true) append(". Cheated")
        if (day?.exercised == true) append(". Exercised")
        if (girths.isNotEmpty()) append(". $girths")
        if (entry.note.isNotBlank()) append(". Has a note")
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (checked) 0.7f else 0.4f),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .combinedClickable(
                        onClick = { if (selecting) onToggle() else onOpen() },
                        onLongClick = onLongPress,
                    )
                    .semantics {
                        role = Role.Button
                        contentDescription = talk
                        customActions = listOf(CustomAccessibilityAction("Select") { onToggle(); true })
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        formatClock(entry.minuteOfDay),
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 16.sp,
                        modifier = Modifier
                            .weight(1f)
                            .clearAndSetSemantics {},
                    )
                    if (entry.note.isNotBlank()) {
                        SymbolIcon(
                            "sticky_note_2",
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                            modifier = Modifier.clearAndSetSemantics {},
                        )
                    }
                }
                if (entry.weightKg != null) {
                    val fat = if (showBodyFat) {
                        dayBodyFatPercent(entries.orEmpty().map { it.toWeighIn() }, gender, heightCm)
                    } else {
                        null
                    }
                    WeightLine(
                        entry.weightKg,
                        day?.cheated == true,
                        day?.exercised == true,
                        showMarks = true,
                        bodyFat = fat,
                    )
                }
                val detail = when {
                    entry.weightKg == null -> ""
                    heightMissing -> "Set height in Profile"
                    else -> listOfNotNull(
                        shown.bmi?.let { "BMI ${formatNumber(it)}" },
                        shown.complexBmi?.let { "Complex BMI ${formatNumber(it)}" },
                    ).joinToString(" · ")
                }
                if (detail.isNotEmpty()) {
                    Text(
                        detail,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                        fontSize = 12.sp,
                        modifier = Modifier.clearAndSetSemantics {},
                    )
                }
                if (girths.isNotEmpty()) {
                    Text(
                        girths,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .clearAndSetSemantics {},
                    )
                }
            }
            if (selecting) {
                IconButton(onClick = onToggle) {
                    SymbolIcon(
                        if (checked) "check_box" else "check_box_outline_blank",
                        contentDescription = if (checked) "Selected" else "Not selected",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
            } else if (managing) {
                IconButton(onClick = onDelete) {
                    SymbolIcon("close", contentDescription = "Delete", tint = MaterialTheme.colorScheme.onBackground)
                }
            }
        }
    }
}

@Composable
private fun WeightLine(
    kg: Double,
    cheated: Boolean,
    exercised: Boolean,
    showMarks: Boolean,
    bodyFat: Double?,
    modifier: Modifier = Modifier,
) {
    val kilos = MaterialTheme.colorScheme.onBackground.let { normal ->
        when {
            showMarks && cheated -> CheatRed
            showMarks && exercised -> ExerciseGreen
            else -> normal
        }
    }
    Row(modifier.clearAndSetSemantics {}, verticalAlignment = Alignment.CenterVertically) {
        Text("${formatNumber(kg)} kg", color = kilos, fontSize = 16.sp)
        if (bodyFat != null) {
            Text(" (Body fat: ${formatNumber(bodyFat)}%)", color = kilos, fontSize = 16.sp)
        }
    }
}

private fun statLine(stats: PeriodStats, heightMissing: Boolean): String = when {
    stats.lowestWeightKg == null -> ""
    heightMissing -> "Set height in Profile"
    else -> listOfNotNull(
        stats.bmi?.let { "BMI ${formatNumber(it)}" },
        stats.complexBmi?.let { "Complex BMI ${formatNumber(it)}" },
    ).joinToString(" · ")
}

private fun extraLine(spec: CardSpec): String {
    val parts = mutableListOf<String>()
    if (spec.showChange && spec.stats.changeKg != null) parts += changePhrase(spec.stats.changeKg)
    if (spec.showCounts) {
        parts += "Cheated ${spec.stats.cheatedDayCount}"
        parts += "Exercised ${spec.stats.exercisedDayCount}"
        if (spec.stats.noteCount > 0) parts += "Notes ${spec.stats.noteCount}"
    }
    return parts.joinToString(" · ")
}

private fun girthBits(entry: Entry): String {
    val bits = listOf(
        "Waist" to entry.waistCm,
        "Hips" to entry.hipsCm,
        "Chest" to entry.chestCm,
        "Neck" to entry.neckCm,
        "Upper arm" to entry.armCm,
        "Thigh" to entry.thighCm,
        "Calf" to entry.calfCm,
    ).mapNotNull { (name, value) -> value?.let { "$name ${formatNumber(it)} cm" } }
    return bits.joinToString(" · ")
}

fun periodCards(
    groups: List<Pair<String, Set<Long>>>,
    titleFor: (Set<Long>, String) -> String,
    routeFor: (String) -> String,
    entries: List<Entry>,
    days: List<DayLog>,
    heightCm: Double?,
    showChange: Boolean,
    showCounts: Boolean,
    showBodyFat: Boolean = false,
    gender: Gender? = null,
): List<CardSpec> {
    val weighIns = entries.map { it.toWeighIn() }
    val notes = days.map { it.toNote() }
    return groups.map { (key, epochDays) ->
        val stats = periodStats(epochDays, weighIns, notes, heightCm)
        CardSpec(
            key = key,
            title = titleFor(epochDays, key),
            stats = stats,
            epochDays = epochDays.toList(),
            openRoute = routeFor(key),
            showChange = showChange,
            showCounts = showCounts,
            heightMissing = heightCm == null && stats.lowestWeightKg != null,
            bodyFat = if (!showCounts && showBodyFat) {
                dayBodyFatPercent(weighIns.filter { it.epochDay in epochDays }, gender, heightCm)
            } else {
                null
            },
        )
    }
}

fun presentDays(entries: List<Entry>, days: List<DayLog>): Set<Long> =
    entries.map { it.epochDay }.toSet() + days.map { it.epochDay }

fun rootGroups(grouping: Grouping, days: Set<Long>): List<Pair<String, Set<Long>>> {
    val sorted = days.sortedDescending()
    return when (grouping) {
        Grouping.DAY -> sorted.map { day -> "d$day" to setOf(day) }
        Grouping.WEEK -> sorted.groupBy { weekStartEpoch(it) }
            .entries.sortedByDescending { it.key }
            .map { (start, members) -> "w$start" to members.toSet() }
        Grouping.MONTH -> sorted.groupBy {
            val date = LocalDate.ofEpochDay(it)
            date.year * 100 + date.monthValue
        }.entries.sortedByDescending { it.key }.map { (key, members) -> "m$key" to members.toSet() }
        Grouping.YEAR -> sorted.groupBy { LocalDate.ofEpochDay(it).year }
            .entries.sortedByDescending { it.key }
            .map { (year, members) -> "y$year" to members.toSet() }
    }
}

fun rootTitle(grouping: Grouping, key: String): String = when (grouping) {
    Grouping.DAY -> formatDay(key.removePrefix("d").toLong(), true)
    Grouping.WEEK -> formatWeek(key.removePrefix("w").toLong())
    Grouping.MONTH -> {
        val raw = key.removePrefix("m").toInt()
        formatMonth(raw / 100, raw % 100, true)
    }
    Grouping.YEAR -> key.removePrefix("y")
}

fun rootRoute(grouping: Grouping, key: String): String = when (grouping) {
    Grouping.DAY -> "day:${key.removePrefix("d")}"
    Grouping.WEEK -> "week:${key.removePrefix("w")}"
    Grouping.MONTH -> {
        val raw = key.removePrefix("m").toInt()
        "month:${raw / 100}-${raw % 100}"
    }
    Grouping.YEAR -> "year:${key.removePrefix("y")}"
}
