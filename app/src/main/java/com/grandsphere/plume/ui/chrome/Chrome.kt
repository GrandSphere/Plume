package com.grandsphere.plume.ui.chrome

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.IconButton
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.editableText
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.grandsphere.plume.R

fun symbolLiga(name: String): String = when (name) {
    "save" -> "check"
    "edit" -> "edit_note"
    "expand_less" -> "keyboard_arrow_up"
    "expand_more" -> "keyboard_arrow_down"
    else -> name
}

@OptIn(ExperimentalTextApi::class)
@Composable
fun SymbolIcon(
    name: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    size: Dp = 24.dp,
) {
    val family = remember {
        FontFamily(
            Font(
                R.font.material_symbols_outlined,
                weight = FontWeight.W300,
                variationSettings = FontVariation.Settings(
                    FontVariation.weight(300),
                    FontVariation.Setting("FILL", 0f),
                    FontVariation.Setting("GRAD", 0f),
                    FontVariation.Setting("opsz", 24f),
                ),
            ),
        )
    }
    val described = if (contentDescription != null) {
        modifier.semantics {
            this.contentDescription = contentDescription
            this.role = Role.Image
        }
    } else {
        modifier
    }
    Box(described.size(size).clipToBounds(), contentAlignment = Alignment.Center) {
        Text(
            text = symbolLiga(name),
            color = tint,
            fontSize = with(LocalDensity.current) { size.toSp() * 0.92f },
            fontFamily = family,
            fontWeight = FontWeight.W300,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            lineHeight = size.value.sp,
            style = TextStyle(fontFeatureSettings = "liga, rlig"),
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

@Composable
fun Modifier.spokenField(label: String, value: String): Modifier = semantics {
    val spoken = AnnotatedString(if (value.isBlank()) label else "$label, $value")
    contentDescription = spoken.text
    editableText = spoken
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlumeField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    val interaction = remember { MutableInteractionSource() }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.spokenField(label, value),
        singleLine = singleLine,
        minLines = minLines,
        keyboardOptions = keyboardOptions,
        textStyle = TextStyle(color = MaterialTheme.colorScheme.onBackground, fontSize = 16.sp),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.onBackground),
        interactionSource = interaction,
        decorationBox = { inner ->
            OutlinedDecoration(value, inner, label, singleLine, interaction)
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlumeValueField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    val interaction = remember { MutableInteractionSource() }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.spokenField(label, value.text),
        singleLine = true,
        keyboardOptions = keyboardOptions,
        textStyle = TextStyle(color = MaterialTheme.colorScheme.onBackground, fontSize = 16.sp),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.onBackground),
        interactionSource = interaction,
        decorationBox = { inner ->
            OutlinedDecoration(value.text, inner, label, true, interaction)
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OutlinedDecoration(
    value: String,
    inner: @Composable () -> Unit,
    label: String,
    singleLine: Boolean,
    interaction: MutableInteractionSource,
) {
    val colors = fieldColors()
    OutlinedTextFieldDefaults.DecorationBox(
        value = value,
        innerTextField = inner,
        enabled = true,
        singleLine = singleLine,
        visualTransformation = VisualTransformation.None,
        interactionSource = interaction,
        label = { Text(label) },
        colors = colors,
        contentPadding = OutlinedTextFieldDefaults.contentPadding(),
        container = {
            OutlinedTextFieldDefaults.Container(
                enabled = true,
                isError = false,
                interactionSource = interaction,
                colors = colors,
            )
        },
    )
}

@Composable
fun ScreenBar(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    onMenu: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val on = MaterialTheme.colorScheme.onBackground
    Row(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            onBack != null -> IconButton(onClick = onBack) {
                SymbolIcon("arrow_back", contentDescription = "Back", tint = on, size = 24.dp)
            }
            onMenu != null -> IconButton(onClick = onMenu) {
                SymbolIcon("menu", contentDescription = "Menu", tint = on, size = 24.dp)
            }
            else -> Spacer(Modifier.size(12.dp))
        }
        Text(
            title,
            color = on,
            fontSize = 16.sp,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        actions()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlumeAlertDialog(
    onDismissRequest: () -> Unit,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)? = null,
) {
    val glow = MaterialTheme.colorScheme.onBackground
    val scaledDensity = LocalDensity.current
    BasicAlertDialog(onDismissRequest = onDismissRequest) {
        CompositionLocalProvider(LocalDensity provides scaledDensity) {
            Box(
                Modifier
                    .padding(8.dp)
                    .drawBehind {
                        val extra = 1.5.dp.toPx()
                        drawRoundRect(
                            color = glow.copy(alpha = 0.005f),
                            topLeft = Offset(-extra, -extra),
                            size = Size(size.width + extra * 2f, size.height + extra * 2f),
                            cornerRadius = CornerRadius(12.dp.toPx() + extra * 0.3f),
                        )
                    }
                    .shadow(elevation = 6.dp, shape = RoundedCornerShape(12.dp), clip = false)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.background),
            ) {
                Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 10.dp)) {
                    if (title != null) {
                        CompositionLocalProvider(LocalContentColor provides glow) {
                            ProvideTextStyle(TextStyle(fontSize = 16.sp, color = glow), title)
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    if (text != null) {
                        CompositionLocalProvider(LocalContentColor provides glow.copy(alpha = 0.7f)) {
                            ProvideTextStyle(
                                TextStyle(fontSize = 16.sp, color = glow.copy(alpha = 0.7f)),
                                text,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        dismissButton?.invoke()
                        confirmButton()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CollapsibleSection(
    title: String,
    hint: String,
    startExpanded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    var expanded by rememberSaveable(title) { mutableStateOf(startExpanded) }
    var showHint by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .semantics {
                        stateDescription = if (expanded) "Expanded" else "Collapsed"
                        customActions = listOf(
                            CustomAccessibilityAction("Hint") {
                                showHint = true
                                true
                            },
                        )
                    }
                    .combinedClickable(
                        onClick = { expanded = !expanded },
                        onLongClick = { showHint = true },
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                SymbolIcon(
                    if (expanded) "expand_less" else "expand_more",
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            AnimatedVisibility(expanded) {
                Column(
                    Modifier.padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    content = content,
                )
            }
        }
    }
    if (showHint) {
        PlumeAlertDialog(
            onDismissRequest = { showHint = false },
            title = { Text(title) },
            text = { Text(hint) },
            confirmButton = { TextButton(onClick = { showHint = false }) { Text("OK") } },
        )
    }
}

@Composable
fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onChecked: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val on = MaterialTheme.colorScheme.onBackground
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) {}
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChecked),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = on.copy(alpha = if (enabled) 0.7f else 0.35f),
            fontSize = 16.sp,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            modifier = Modifier.clearAndSetSemantics {},
            colors = switchColors(),
        )
    }
}

@Composable
fun switchColors() = SwitchDefaults.colors(
    checkedTrackColor = MaterialTheme.colorScheme.secondaryContainer,
    checkedThumbColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
        .compositeOver(MaterialTheme.colorScheme.background),
    checkedBorderColor = Color.Transparent,
    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
    uncheckedThumbColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
        .compositeOver(MaterialTheme.colorScheme.background),
    uncheckedBorderColor = MaterialTheme.colorScheme.outline,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ColourSettingRow(label: String, argb: Int, onClick: () -> Unit, onReset: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = label
                customActions = listOf(CustomAccessibilityAction("Reset") { onReset(); true })
            }
            .combinedClickable(onClick = onClick, onLongClick = onReset),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color(argb))
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                .clearAndSetSemantics {},
        )
        Text(
            label,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            fontSize = 16.sp,
            modifier = Modifier
                .padding(start = 12.dp)
                .clearAndSetSemantics {},
        )
    }
}

@Composable
fun SettingsTapRow(label: String, onClick: () -> Unit, onShare: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            fontSize = 16.sp,
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onClick, role = Role.Button),
        )
        if (onShare != null) {
            IconButton(onClick = onShare) {
                SymbolIcon(
                    "share",
                    contentDescription = "Share $label",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
    }
}

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = MaterialTheme.colorScheme.onBackground,
    unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
    focusedBorderColor = MaterialTheme.colorScheme.onBackground,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    cursorColor = MaterialTheme.colorScheme.onBackground,
    focusedLabelColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
    unfocusedLabelColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
)

@Composable
fun chipColors(): SelectableChipColors = FilterChipDefaults.filterChipColors(
    labelColor = MaterialTheme.colorScheme.onBackground,
    selectedLabelColor = MaterialTheme.colorScheme.onBackground,
    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
    disabledLabelColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f),
)

@Composable
fun SelectActions(
    allSelected: Boolean,
    hasSelection: Boolean,
    onSelectAllOrNone: () -> Unit,
    onDeleteSelected: () -> Unit,
) {
    val tint = MaterialTheme.colorScheme.onBackground
    IconButton(onClick = onSelectAllOrNone) {
        SymbolIcon(
            if (allSelected) "check_box_outline_blank" else "select_all",
            contentDescription = if (allSelected) "Select none" else "Select all",
            tint = tint,
        )
    }
    IconButton(onClick = onDeleteSelected, enabled = hasSelection) {
        SymbolIcon(
            "delete",
            contentDescription = "Delete",
            tint = tint.copy(alpha = if (hasSelection) 1f else 0.35f),
        )
    }
}
