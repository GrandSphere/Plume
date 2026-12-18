package com.grandsphere.plume.ui

import android.graphics.Color as AndroidColor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grandsphere.plume.data.AppSettings
import com.grandsphere.plume.ui.chrome.CollapsibleSection
import com.grandsphere.plume.ui.chrome.ColourSettingRow
import com.grandsphere.plume.ui.chrome.PlumeAlertDialog
import com.grandsphere.plume.ui.chrome.ScreenBar
import com.grandsphere.plume.ui.chrome.SettingsSwitchRow
import com.grandsphere.plume.ui.chrome.SettingsTapRow
import com.grandsphere.plume.ui.chrome.SymbolIcon
import com.grandsphere.plume.ui.chrome.chipColors
import com.grandsphere.plume.ui.chrome.PlumeField
import com.grandsphere.plume.ui.chrome.fieldColors
import kotlin.math.abs

@Composable
fun SettingsScreen(
    draft: AppSettings,
    onDraft: (AppSettings) -> Unit,
    onSave: () -> Unit,
    onExportJson: () -> Unit,
    onShareJson: () -> Unit,
    onImport: () -> Unit,
    onCreateTemplate: () -> Unit,
    onExportDatabase: () -> Unit,
    onShareDatabase: () -> Unit,
    onClearData: () -> Unit,
    onBack: () -> Unit,
) {
    var colourPicker by remember { mutableStateOf<String?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize()) {
        ScreenBar(
            title = "Settings",
            onBack = onBack,
            actions = {
                IconButton(onClick = onSave) {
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
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
        ) {
            CollapsibleSection(
                title = "Appearance",
                hint = "Background, font, and the action colour. Long-press a colour to reset it. Font size scales on top of the system font size.",
            ) {
                ColourSettingRow(
                    label = "Background",
                    argb = draft.bgColor,
                    onClick = { colourPicker = "bg" },
                    onReset = { onDraft(draft.copy(bgColor = AppSettings.DEFAULT_BG)) },
                )
                ColourSettingRow(
                    label = "Font",
                    argb = draft.appFontColor,
                    onClick = { colourPicker = "font" },
                    onReset = { onDraft(draft.copy(appFontColor = AppSettings.DEFAULT_FONT)) },
                )
                ColourSettingRow(
                    label = "Action",
                    argb = draft.actionColor,
                    onClick = { colourPicker = "action" },
                    onReset = { onDraft(draft.copy(actionColor = AppSettings.DEFAULT_ACTION)) },
                )
                Text("Font size", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    listOf(0.75f to "Tiny", 0.85f to "Smaller", 1f to "Default", 1.15f to "Larger").forEach { (scale, label) ->
                        FilterChip(
                            selected = abs(draft.fontScale - scale) < 0.01f,
                            onClick = { onDraft(draft.copy(fontScale = scale)) },
                            label = { Text(label) },
                            colors = chipColors(),
                        )
                    }
                }
            }
            CollapsibleSection(
                title = "Features",
                hint = "Show body fat beside the weight on a day preview, and show the Day, Week, Month, and Year tabs on the log. Both start off.",
            ) {
                SettingsSwitchRow(
                    label = "Show body fat on day previews",
                    checked = draft.showBodyFat,
                    onChecked = { on -> onDraft(draft.copy(showBodyFat = on)) },
                )
                SettingsSwitchRow(
                    label = "Show tabs on the log",
                    checked = draft.showLogTabs,
                    onChecked = { on -> onDraft(draft.copy(showLogTabs = on)) },
                )
            }
            CollapsibleSection(
                title = "Manage",
                hint = "Clear data deletes every weigh-in and day note. Profile and settings stay.",
            ) {
                SettingsTapRow("Clear data", onClick = { confirmClear = true })
            }
            CollapsibleSection(
                title = "Export",
                hint = "Create import template writes a sample JSON file. Save writes a file you choose. Share sends it to another app. Import replaces everything in Plume. The database export is the full Room file.",
            ) {
                SettingsTapRow("Create import template", onClick = onCreateTemplate)
                SettingsTapRow("Export data", onClick = onExportJson, onShare = onShareJson)
                SettingsTapRow("Import data", onClick = onImport)
                SettingsTapRow("Export database", onClick = onExportDatabase, onShare = onShareDatabase)
            }
        }
    }
    if (confirmClear) {
        PlumeAlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear data") },
            text = { Text("Delete every weigh-in and day note?") },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    onClearData()
                }) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            },
        )
    }
    val which = colourPicker
    if (which != null) {
        val initial = when (which) {
            "bg" -> draft.bgColor
            "action" -> draft.actionColor
            else -> draft.appFontColor
        }
        val title = when (which) {
            "bg" -> "Background"
            "action" -> "Action"
            else -> "Font"
        }
        ColorPickerDialog(
            title = title,
            initialArgb = initial,
            onConfirm = { argb ->
                onDraft(
                    when (which) {
                        "bg" -> draft.copy(bgColor = argb)
                        "action" -> draft.copy(actionColor = argb)
                        else -> draft.copy(appFontColor = argb)
                    },
                )
                colourPicker = null
            },
            onDismiss = { colourPicker = null },
        )
    }
}

@Composable
private fun ColorPickerDialog(
    title: String,
    initialArgb: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val hsv = remember(initialArgb) {
        val out = FloatArray(3)
        AndroidColor.colorToHSV(initialArgb, out)
        out
    }
    var hue by remember { mutableFloatStateOf(hsv[0]) }
    var sat by remember { mutableFloatStateOf(hsv[1]) }
    var value by remember { mutableFloatStateOf(hsv[2]) }
    var hexText by remember { mutableStateOf(formatHex(initialArgb)) }
    val current = Color(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value)))
    fun apply(h: Float, s: Float, v: Float) {
        hue = h
        sat = s
        value = v
        hexText = formatHex(AndroidColor.HSVToColor(floatArrayOf(h, s, v)))
    }
    PlumeAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(current)
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                )
                Spacer(Modifier.height(12.dp))
                SvSquare(hue, sat, value) { s, v -> apply(hue, s, v) }
                Spacer(Modifier.height(12.dp))
                HueBar(hue) { apply(it, sat, value) }
                Spacer(Modifier.height(12.dp))
                PlumeField(
                    value = hexText,
                    onValueChange = { raw ->
                        hexText = raw
                        val parsed = parseHex(raw) ?: return@PlumeField
                        val out = FloatArray(3)
                        AndroidColor.colorToHSV(parsed, out)
                        hue = out[0]
                        sat = out[1]
                        value = out[2]
                    },
                    label = "Hex",
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                )
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(current.toArgb()) }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private fun formatHex(argb: Int): String = "#%06X".format(argb and 0xFFFFFF)

private fun parseHex(raw: String): Int? {
    val s = raw.trim().removePrefix("#").removePrefix("0x").removePrefix("0X")
    if (s.length != 6 && s.length != 8) return null
    if (s.any { it !in '0'..'9' && it !in 'a'..'f' && it !in 'A'..'F' }) return null
    return runCatching { AndroidColor.parseColor("#$s") }.getOrNull()
}

@Composable
private fun SvSquare(hue: Float, saturation: Float, value: Float, onChange: (Float, Float) -> Unit) {
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(160.dp)
            .pointerInput(hue) {
                fun at(pos: Offset) {
                    onChange(
                        (pos.x / size.width).coerceIn(0f, 1f),
                        1f - (pos.y / size.height).coerceIn(0f, 1f),
                    )
                }
                detectTapGestures { at(it) }
            }
            .pointerInput(hue) {
                detectDragGestures { change, _ ->
                    val pos = change.position
                    onChange(
                        (pos.x / size.width).coerceIn(0f, 1f),
                        1f - (pos.y / size.height).coerceIn(0f, 1f),
                    )
                }
            },
    ) {
        val hueColor = Color(AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f)))
        drawRect(Brush.horizontalGradient(listOf(Color.White, hueColor)))
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
        drawCircle(Color.White, 8.dp.toPx(), Offset(saturation * size.width, (1f - value) * size.height))
        drawCircle(
            Color.Black,
            8.dp.toPx(),
            Offset(saturation * size.width, (1f - value) * size.height),
            style = Stroke(2.dp.toPx()),
        )
    }
}

@Composable
private fun HueBar(hue: Float, onHue: (Float) -> Unit) {
    val hues = listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(28.dp)
            .pointerInput(Unit) {
                detectTapGestures { onHue((it.x / size.width).coerceIn(0f, 1f) * 360f) }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    onHue((change.position.x / size.width).coerceIn(0f, 1f) * 360f)
                }
            },
    ) {
        drawRect(Brush.horizontalGradient(hues))
        val x = (hue / 360f) * size.width
        drawCircle(Color.White, 10.dp.toPx(), Offset(x, size.height / 2f))
        drawCircle(Color.Black, 10.dp.toPx(), Offset(x, size.height / 2f), style = Stroke(2.dp.toPx()))
    }
}
