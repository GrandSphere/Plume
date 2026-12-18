package com.grandsphere.plume.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grandsphere.plume.data.Profile
import com.grandsphere.plume.stats.FieldParse
import com.grandsphere.plume.stats.Gender
import com.grandsphere.plume.stats.parseDecimal
import com.grandsphere.plume.stats.parseWhole
import com.grandsphere.plume.ui.chrome.ScreenBar
import com.grandsphere.plume.ui.chrome.SymbolIcon
import com.grandsphere.plume.ui.chrome.chipColors
import com.grandsphere.plume.ui.chrome.PlumeField
import com.grandsphere.plume.ui.theme.CheatRed

@Composable
fun ProfileScreen(profile: Profile, onSave: (Profile) -> Unit, onBack: () -> Unit) {
    var age by remember(profile) { mutableStateOf(profile.ageYears?.toString().orEmpty()) }
    var gender by remember(profile) { mutableStateOf(profile.gender) }
    var height by remember(profile) { mutableStateOf(profile.heightCm?.let { formatNumber(it) }.orEmpty()) }
    var desired by remember(profile) { mutableStateOf(profile.desiredWeightKg?.let { formatNumber(it) }.orEmpty()) }
    var targetBmi by remember(profile) { mutableStateOf(profile.targetBmi?.let { formatNumber(it) }.orEmpty()) }
    var exercise by remember(profile) { mutableStateOf(profile.exercisePerWeek?.let { formatNumber(it) }.orEmpty()) }
    var cheats by remember(profile) { mutableStateOf(profile.cheatsPerWeek?.let { formatNumber(it) }.orEmpty()) }
    var error by remember { mutableStateOf("") }
    BackHandler(onBack = onBack)

    fun save() {
        val ageValue = when (val parsed = parseWhole(age)) {
            is FieldParse.Empty -> null
            is FieldParse.Ok -> parsed.value
            else -> {
                error = "Enter age as a whole number"
                return
            }
        }
        if (ageValue != null && ageValue !in 10..120) {
            error = "Age must be from 10 to 120"
            return
        }
        val heightValue = when (val parsed = parseDecimal(height)) {
            is FieldParse.Empty -> null
            is FieldParse.Ok -> parsed.value
            else -> {
                error = "Finish the height number"
                return
            }
        }
        if (heightValue != null && heightValue !in 50.0..250.0) {
            error = "Height must be from 50 to 250 cm"
            return
        }
        val desiredValue = when (val parsed = parseDecimal(desired)) {
            is FieldParse.Empty -> null
            is FieldParse.Ok -> parsed.value
            else -> {
                error = "Finish the desired weight"
                return
            }
        }
        if (desiredValue != null && desiredValue !in 20.0..400.0) {
            error = "Desired weight must be from 20 to 400 kg"
            return
        }
        fun optionalDecimal(text: String, label: String): Double? {
            return when (val parsed = parseDecimal(text)) {
                is FieldParse.Empty -> null
                is FieldParse.Ok -> parsed.value
                else -> {
                    error = "Finish the $label"
                    Double.NaN
                }
            }
        }
        val bmiValue = optionalDecimal(targetBmi, "target BMI")
        if (bmiValue != null && bmiValue.isNaN()) return
        if (bmiValue != null && bmiValue !in 10.0..60.0) {
            error = "Target BMI must be from 10 to 60"
            return
        }
        val exerciseValue = optionalDecimal(exercise, "exercises per week")
        if (exerciseValue != null && exerciseValue.isNaN()) return
        if (exerciseValue != null && exerciseValue !in 0.0..14.0) {
            error = "Exercises per week must be from 0 to 14"
            return
        }
        val cheatValue = optionalDecimal(cheats, "cheats per week")
        if (cheatValue != null && cheatValue.isNaN()) return
        if (cheatValue != null && cheatValue !in 0.0..14.0) {
            error = "Cheats per week must be from 0 to 14"
            return
        }
        error = ""
        onSave(
            profile.copy(
                ageYears = ageValue,
                gender = gender,
                heightCm = heightValue,
                desiredWeightKg = desiredValue,
                targetBmi = bmiValue,
                exercisePerWeek = exerciseValue,
                cheatsPerWeek = cheatValue,
            ),
        )
    }

    Column(Modifier.fillMaxSize()) {
        ScreenBar(
            title = "Profile",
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
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PlumeField(
                value = age,
                onValueChange = { age = it.filter { ch -> ch.isDigit() }.take(3) },
                label = "Age",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Gender", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f), fontSize = 16.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = gender == Gender.MALE.name,
                    onClick = { gender = if (gender == Gender.MALE.name) null else Gender.MALE.name },
                    label = { Text("Male") },
                    colors = chipColors(),
                )
                FilterChip(
                    selected = gender == Gender.FEMALE.name,
                    onClick = { gender = if (gender == Gender.FEMALE.name) null else Gender.FEMALE.name },
                    label = { Text("Female") },
                    colors = chipColors(),
                )
            }
            PlumeField(
                value = height,
                onValueChange = { height = keepDecimal(it) },
                label = "Height (cm)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            PlumeField(
                value = desired,
                onValueChange = { desired = keepDecimal(it) },
                label = "Desired weight (kg)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            PlumeField(
                value = targetBmi,
                onValueChange = { targetBmi = keepDecimal(it) },
                label = "Target BMI",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            PlumeField(
                value = exercise,
                onValueChange = { exercise = keepDecimal(it) },
                label = "Exercises per week",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            PlumeField(
                value = cheats,
                onValueChange = { cheats = keepDecimal(it) },
                label = "Cheats per week",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            if (error.isNotEmpty()) Text(error, color = CheatRed, fontSize = 14.sp)
        }
    }
}

private fun keepDecimal(raw: String): String {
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
