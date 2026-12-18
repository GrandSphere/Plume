package com.grandsphere.plume.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grandsphere.plume.data.DayLog
import com.grandsphere.plume.data.Entry
import com.grandsphere.plume.stats.FieldParse
import com.grandsphere.plume.stats.bmi
import com.grandsphere.plume.stats.complexBmi
import com.grandsphere.plume.stats.isRealDate
import com.grandsphere.plume.stats.parseDayMonth
import com.grandsphere.plume.stats.parseDecimal
import com.grandsphere.plume.stats.parseTime
import com.grandsphere.plume.stats.parseYear
import com.grandsphere.plume.ui.chrome.CollapsibleSection
import com.grandsphere.plume.ui.chrome.PlumeAlertDialog
import com.grandsphere.plume.ui.chrome.ScreenBar
import com.grandsphere.plume.ui.chrome.SettingsSwitchRow
import com.grandsphere.plume.ui.chrome.SymbolIcon
import com.grandsphere.plume.ui.chrome.PlumeField
import com.grandsphere.plume.ui.chrome.PlumeValueField
import com.grandsphere.plume.ui.theme.CheatRed
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun EditorScreen(
    existing: Entry?,
    presetEpoch: Long?,
    heightCm: Double?,
    days: List<DayLog>,
    onSave: (Entry, DayLog) -> Unit,
    onBack: () -> Unit,
) {
    val initialDate = when {
        existing != null -> LocalDate.ofEpochDay(existing.epochDay)
        presetEpoch != null && presetEpoch >= 0 -> LocalDate.ofEpochDay(presetEpoch)
        else -> LocalDate.now()
    }
    val initialMinute = existing?.minuteOfDay ?: (LocalTime.now().hour * 60 + LocalTime.now().minute)
    var date by remember(existing?.id, presetEpoch) {
        mutableStateOf(TextFieldValue("%02d/%02d".format(initialDate.dayOfMonth, initialDate.monthValue)))
    }
    var year by remember(existing?.id, presetEpoch) {
        mutableStateOf(TextFieldValue(initialDate.year.toString()))
    }
    var time by remember(existing?.id, presetEpoch) {
        mutableStateOf(TextFieldValue(formatClock(initialMinute)))
    }
    var weight by remember(existing?.id) { mutableStateOf(numberField(existing?.weightKg)) }
    var waist by remember(existing?.id) { mutableStateOf(numberField(existing?.waistCm)) }
    var hips by remember(existing?.id) { mutableStateOf(numberField(existing?.hipsCm)) }
    var chest by remember(existing?.id) { mutableStateOf(numberField(existing?.chestCm)) }
    var neck by remember(existing?.id) { mutableStateOf(numberField(existing?.neckCm)) }
    var arm by remember(existing?.id) { mutableStateOf(numberField(existing?.armCm)) }
    var thigh by remember(existing?.id) { mutableStateOf(numberField(existing?.thighCm)) }
    var calf by remember(existing?.id) { mutableStateOf(numberField(existing?.calfCm)) }
    val opening = days.find { it.epochDay == initialDate.toEpochDay() }
    var cheated by remember(existing?.id, presetEpoch) { mutableStateOf(opening?.cheated == true) }
    var exercised by remember(existing?.id, presetEpoch) { mutableStateOf(opening?.exercised == true) }
    var dayNote by remember(existing?.id, presetEpoch) { mutableStateOf(opening?.note.orEmpty()) }
    var entryNote by remember(existing?.id) { mutableStateOf(existing?.note.orEmpty()) }
    var boundEpoch by remember(existing?.id, presetEpoch) { mutableLongStateOf(initialDate.toEpochDay()) }
    val typedEpoch = typedEpoch(date.text, year.text)
    LaunchedEffect(typedEpoch) {
        val next = typedEpoch ?: return@LaunchedEffect
        if (next == boundEpoch) return@LaunchedEffect
        val dest = days.find { it.epochDay == next }
        cheated = dest?.cheated == true
        exercised = dest?.exercised == true
        dayNote = dest?.note.orEmpty()
        boundEpoch = next
    }
    var error by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    BackHandler(onBack = onBack)

    fun save() {
        if (saving) return
        val dayMonth = parseDayMonth(date.text)
        val yearValue = parseYear(year.text)
        val minute = parseTime(time.text)
        if (dayMonth !is FieldParse.Ok || yearValue !is FieldParse.Ok ||
            !isRealDate(yearValue.value, dayMonth.value.month, dayMonth.value.day)
        ) {
            error = "Enter a real date"
            return
        }
        if (minute !is FieldParse.Ok) {
            error = "Enter a time"
            return
        }
        val numbers = listOf(
            "Weight" to weight,
            "Waist" to waist,
            "Hips" to hips,
            "Chest" to chest,
            "Neck" to neck,
            "Upper arm" to arm,
            "Thigh" to thigh,
            "Calf" to calf,
        ).map { (label, text) ->
            when (val parsed = parseDecimal(text)) {
                is FieldParse.Empty -> Triple(label, null as Double?, null as String?)
                is FieldParse.Ok -> Triple(label, parsed.value, null)
                else -> Triple(label, null, "Finish the $label number")
            }
        }
        val problem = numbers.firstOrNull { it.third != null }?.third
        if (problem != null) {
            error = problem
            return
        }
        val values = numbers.associate { it.first to it.second }
        val weightKg = values.getValue("Weight")
        if (weightKg == null && values.values.all { it == null }) {
            error = "Enter a weight or a measurement"
            return
        }
        weightKg?.let {
            if (it !in 20.0..400.0) {
                error = "Weight must be from 20 to 400 kg"
                return
            }
        }
        listOf("Waist", "Hips", "Chest", "Neck", "Upper arm", "Thigh", "Calf").forEach { label ->
            val value = values[label] ?: return@forEach
            if (value !in 10.0..300.0) {
                error = "$label must be from 10 to 300 cm"
                return
            }
        }
        val epoch = LocalDate.of(yearValue.value, dayMonth.value.month, dayMonth.value.day).toEpochDay()
        saving = true
        error = ""
        onSave(
            Entry(
                id = existing?.id ?: 0,
                epochDay = epoch,
                minuteOfDay = minute.value,
                weightKg = weightKg,
                waistCm = values["Waist"],
                hipsCm = values["Hips"],
                chestCm = values["Chest"],
                neckCm = values["Neck"],
                armCm = values["Upper arm"],
                thighCm = values["Thigh"],
                calfCm = values["Calf"],
                note = entryNote.trim(),
            ),
            DayLog(epochDay = epoch, cheated = cheated, exercised = exercised, note = dayNote.trim()),
        )
    }

    Column(Modifier.fillMaxSize()) {
        ScreenBar(
            title = if (existing == null) "Add entry" else "Edit entry",
            onBack = onBack,
            actions = {
                IconButton(onClick = { save() }) {
                    SymbolIcon("save", contentDescription = "Save", tint = MaterialTheme.colorScheme.onBackground)
                }
            },
        )
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                .padding(16.dp),
        ) {
            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                SelectAllField(
                    value = date,
                    onValueChange = { date = liveDate(it) },
                    label = "Date",
                    modifier = Modifier.weight(1.3f),
                    onBlur = { committedDate(it) },
                )
                SelectAllField(
                    value = year,
                    onValueChange = {
                        val digits = it.text.filter { ch -> ch.isDigit() }.take(4)
                        year = if (digits == it.text) it else TextFieldValue(digits, TextRange(digits.length))
                    },
                    label = "Year",
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                dateReading(date.text, year.text),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
            )
            SelectAllField(
                value = time,
                onValueChange = { time = liveTime(it) },
                label = "Time",
                modifier = Modifier.fillMaxWidth(),
                onBlur = { committedTime(it) },
            )
            Text(
                timeReading(time.text),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
            )
            DecimalField(weight, { weight = it }, "Weight (kg)", Modifier.fillMaxWidth())
            val anyGirth = listOf(waist, hips, chest, neck, arm, thigh, calf).any { it.isNotBlank() }
            androidx.compose.foundation.layout.Spacer(Modifier.padding(top = 12.dp))
            CollapsibleSection(
                title = "Dimensions",
                hint = "Optional circumferences in centimetres.",
                startExpanded = anyGirth,
            ) {
                DecimalField(waist, { waist = it }, "Waist (cm)", Modifier.fillMaxWidth())
                DecimalField(hips, { hips = it }, "Hips (cm)", Modifier.fillMaxWidth())
                DecimalField(chest, { chest = it }, "Chest (cm)", Modifier.fillMaxWidth())
                DecimalField(neck, { neck = it }, "Neck (cm)", Modifier.fillMaxWidth())
                DecimalField(arm, { arm = it }, "Upper arm (cm)", Modifier.fillMaxWidth())
                DecimalField(thigh, { thigh = it }, "Thigh (cm)", Modifier.fillMaxWidth())
                DecimalField(calf, { calf = it }, "Calf (cm)", Modifier.fillMaxWidth())
            }
            val live = liveIndex(weight, waist, heightCm)
            if (live.isNotEmpty()) {
                Text(
                    live,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            SettingsSwitchRow("Cheated", cheated, onChecked = { cheated = it })
            SettingsSwitchRow("Exercised", exercised, onChecked = { exercised = it })
            PlumeField(
                value = entryNote,
                onValueChange = { entryNote = it },
                label = "Entry note",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                singleLine = false,
                minLines = 2,
            )
            if (error.isNotEmpty()) {
                Text(error, color = CheatRed, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}

@Composable
fun DayDialog(day: DayLog, onDismiss: () -> Unit, onSave: (DayLog) -> Unit) {
    var cheated by remember(day.epochDay) { mutableStateOf(day.cheated) }
    var exercised by remember(day.epochDay) { mutableStateOf(day.exercised) }
    var note by remember(day.epochDay) { mutableStateOf(day.note) }
    PlumeAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(formatDay(day.epochDay, true)) },
        text = {
            Column {
                SettingsSwitchRow("Cheated", cheated, onChecked = { cheated = it })
                SettingsSwitchRow("Exercised", exercised, onChecked = { exercised = it })
                PlumeField(
                    value = note,
                    onValueChange = { note = it },
                    label = "Day note",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    singleLine = false,
                    minLines = 3,
                )
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = {
                onSave(day.copy(cheated = cheated, exercised = exercised, note = note.trim()))
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun SelectAllField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    label: String,
    modifier: Modifier,
    onBlur: ((String) -> String)? = null,
) {
    PlumeValueField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier.onFocusChanged { state ->
            if (state.isFocused && value.text.isNotEmpty()) {
                val all = TextRange(0, value.text.length)
                if (value.selection != all) onValueChange(value.copy(selection = all))
            }
            if (!state.isFocused && onBlur != null) {
                val formatted = onBlur(value.text)
                if (formatted != value.text) onValueChange(TextFieldValue(formatted, TextRange(formatted.length)))
            }
        },
    )
}

@Composable
private fun DecimalField(value: String, onValue: (String) -> Unit, label: String, modifier: Modifier) {
    PlumeField(
        value = value,
        onValueChange = { onValue(sanitizeDecimal(it)) },
        label = label,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}

private fun numberField(value: Double?): String = value?.let { formatNumber(it) } ?: ""

private fun sanitizeDecimal(raw: String): String {
    val cleaned = raw.replace(',', '.')
    val out = StringBuilder()
    var dot = false
    for (ch in cleaned) {
        if (ch.isDigit()) out.append(ch)
        else if (ch == '.' && !dot) {
            dot = true
            out.append(ch)
        }
    }
    return out.toString()
}

private fun typedEpoch(dateText: String, yearText: String): Long? {
    val day = parseDayMonth(dateText)
    val year = parseYear(yearText)
    if (day !is FieldParse.Ok || year !is FieldParse.Ok) return null
    if (!isRealDate(year.value, day.value.month, day.value.day)) return null
    return LocalDate.of(year.value, day.value.month, day.value.day).toEpochDay()
}

private fun liveDate(value: TextFieldValue): TextFieldValue {
    val raw = value.text
    val digits = raw.filter { it.isDigit() }
    val separated = raw.any { it == '/' || it == '-' || it == '.' || it == ' ' }
    if (!separated && digits.length == 4 && raw.length == 4) {
        val parsed = parseDayMonth(digits)
        if (parsed is FieldParse.Ok) {
            val shown = "%02d/%02d".format(parsed.value.day, parsed.value.month)
            return TextFieldValue(shown, TextRange(shown.length))
        }
    }
    return value
}

private fun committedDate(raw: String): String {
    val parsed = parseDayMonth(raw.trim())
    return if (parsed is FieldParse.Ok) "%02d/%02d".format(parsed.value.day, parsed.value.month) else raw
}

private fun liveTime(value: TextFieldValue): TextFieldValue {
    val raw = value.text
    val separated = raw.any { it == ':' || it == '/' || it == '-' }
    if (!separated && raw.length == 4 && raw.all { it.isDigit() }) {
        val parsed = parseTime(raw)
        if (parsed is FieldParse.Ok) {
            val shown = formatClock(parsed.value)
            return TextFieldValue(shown, TextRange(shown.length))
        }
    }
    return value
}

private fun committedTime(raw: String): String {
    val parsed = parseTime(raw.trim())
    return if (parsed is FieldParse.Ok) formatClock(parsed.value) else raw
}

private fun dateReading(dateText: String, yearText: String): String {
    val day = parseDayMonth(dateText)
    val year = parseYear(yearText)
    if (dateText.isBlank()) return ""
    if (day is FieldParse.Invalid || year is FieldParse.Invalid) return "Not a date"
    if (day !is FieldParse.Ok) return ""
    val month = java.time.Month.of(day.value.month).getDisplayName(TextStyle.FULL, Locale.ENGLISH)
    if (year !is FieldParse.Ok) return "${day.value.day} $month"
    if (!isRealDate(year.value, day.value.month, day.value.day)) return "Not a date"
    return "${day.value.day} $month ${year.value}"
}

private fun timeReading(text: String): String = when (val parsed = parseTime(text)) {
    is FieldParse.Ok -> formatClock(parsed.value)
    is FieldParse.Invalid -> "Not a time"
    else -> ""
}

private fun liveIndex(weightText: String, waistText: String, heightCm: Double?): String {
    val weight = (parseDecimal(weightText) as? FieldParse.Ok)?.value ?: return ""
    if (heightCm == null) return "Set height in Profile to see BMI"
    val index = bmi(weight, heightCm) ?: return ""
    val waist = (parseDecimal(waistText) as? FieldParse.Ok)?.value
    val complex = if (waist != null) complexBmi(weight, heightCm, waist) else null
    return if (complex != null) {
        "BMI ${formatNumber(index)} · Complex BMI ${formatNumber(complex)}"
    } else {
        "BMI ${formatNumber(index)}"
    }
}
