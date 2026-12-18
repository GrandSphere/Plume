package com.grandsphere.plume.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grandsphere.plume.stats.OverviewModel
import com.grandsphere.plume.ui.chrome.ScreenBar
import com.grandsphere.plume.ui.chrome.SymbolIcon

@Composable
fun OverviewScreen(model: OverviewModel, onGraph: () -> Unit, onGirth: (String) -> Unit, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val girthLines = if (model.girths.isEmpty()) {
        listOf(OverviewLine("Measurements", "No measurements yet"))
    } else {
        model.girths.map { girth ->
            OverviewLine(
                label = girth.label,
                value = "${formatNumber(girth.cm)} cm",
                talk = "${girth.label}, ${formatNumber(girth.cm)} centimetres",
                onClick = { onGirth(girth.label) },
            )
        }
    }
    Column(Modifier.fillMaxSize()) {
        ScreenBar(
            title = "Overview",
            onBack = onBack,
            actions = {
                IconButton(onClick = onGraph) {
                    SymbolIcon("show_chart", contentDescription = "Graph", tint = MaterialTheme.colorScheme.onBackground, size = 24.dp)
                }
            },
        )
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            OverviewBox(
                listOf(OverviewLine("Weight", weightValue(model), weightTalk(model))) + girthLines,
            )
            OverviewBox(
                listOf(
                    changeRow(model),
                    OverviewLine("BMI", bmiValue(model), "BMI, ${bmiValue(model)}"),
                    OverviewLine("Complex BMI", complexValue(model), "Complex BMI, ${complexValue(model)}"),
                ) + listOfNotNull(bodyFatLine(model)),
            )
            OverviewBox(
                listOf(
                    OverviewLine("Goal", goalValue(model), "Goal, ${goalValue(model)}"),
                    OverviewLine("Weight goal", weightGoalValue(model), weightGoalLine(model)),
                    OverviewLine("Projection", projectionValue(model), projectionSentence(model)),
                    OverviewLine("BMI goal", bmiGoalValue(model), bmiGoalLine(model)),
                ),
            )
            OverviewBox(
                listOf(
                    OverviewLine("Best month", bestValue(model), bestMonthLine(model.bestMonth)),
                    OverviewLine("Worst month", worstValue(model), worstMonthLine(model.worstMonth)),
                    OverviewLine("Best time", bestTimeValue(model), bestTimeLine(model.lowestPeriod)),
                ),
            )
            OverviewBox(
                listOf(
                    OverviewLine("Exercise streak", streakValue(model.exerciseStreak), exerciseStreakLine(model.exerciseStreak)),
                    OverviewLine("No cheat streak", streakValue(model.noCheatStreak), noCheatStreakLine(model.noCheatStreak)),
                ),
            )
        }
    }
}

private data class OverviewLine(
    val label: String,
    val value: String,
    val talk: String = "$label, $value",
    val onClick: (() -> Unit)? = null,
)

@Composable
private fun OverviewBox(lines: List<OverviewLine>) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            lines.forEachIndexed { index, line ->
                if (index > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                }
                OverviewRow(line)
            }
        }
    }
}

@Composable
private fun OverviewRow(line: OverviewLine) {
    val action = line.onClick
    val row = Modifier
        .fillMaxWidth()
        .then(if (action != null) Modifier.clickable(onClick = action) else Modifier)
        .semantics { contentDescription = line.talk }
        .padding(vertical = 6.dp)
    Row(row) {
        Text(
            line.label,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            fontSize = 14.sp,
            modifier = Modifier
                .weight(0.9f)
                .clearAndSetSemantics {},
        )
        Text(
            line.value,
            color = if (line.onClick != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
            fontSize = 14.sp,
            modifier = Modifier
                .weight(1.1f)
                .clearAndSetSemantics {},
        )
    }
}

private fun weightValue(model: OverviewModel): String =
    if (model.currentWeightKg == null) "No weigh-in yet" else "${formatNumber(model.currentWeightKg)} kg"

private fun weightTalk(model: OverviewModel): String =
    if (model.currentWeightKg == null) "Weight, no weigh-in yet" else "Weight, ${formatNumber(model.currentWeightKg)} kilograms"

private fun changeRow(model: OverviewModel): OverviewLine {
    val line = changeLine(model)
    val talk = line.replace(" kg", " kilograms")
    val (label, value) = when {
        line.startsWith("Lost:") -> "Lost" to line.substringAfter(": ")
        line.startsWith("Lost ") -> "Lost" to line.removePrefix("Lost ")
        line.startsWith("Gained ") -> "Gained" to line.removePrefix("Gained ")
        else -> "Change" to line
    }
    return OverviewLine(label, value, talk)
}

private fun bmiValue(model: OverviewModel): String = bmiText(model).substringAfter(": ")

private fun complexValue(model: OverviewModel): String = complexText(model).substringAfter(": ")

private fun bodyFatLine(model: OverviewModel): OverviewLine? {
    val text = bodyFatText(model) ?: return null
    return OverviewLine("Body fat", text.substringAfter(": "), text)
}

private fun goalValue(model: OverviewModel): String = goalHeading(model).substringAfter(": ")

private fun weightGoalValue(model: OverviewModel): String = weightGoalLine(model).substringAfter(": ")

private fun projectionValue(model: OverviewModel): String = projectionSentence(model)

private fun bmiGoalValue(model: OverviewModel): String = bmiGoalLine(model).substringAfter(": ")

private fun bestValue(model: OverviewModel): String = bestMonthLine(model.bestMonth).substringAfter(": ")

private fun worstValue(model: OverviewModel): String = worstMonthLine(model.worstMonth).substringAfter(": ")

private fun bestTimeValue(model: OverviewModel): String = bestTimeLine(model.lowestPeriod).substringAfter(": ")

private fun streakValue(days: Int?): String =
    if (days == null) "Set a weekly target" else "$days days"

private fun bmiText(model: OverviewModel): String = when {
    model.currentWeightKg == null -> "BMI: add a weigh-in"
    model.currentBmi == null -> "BMI: set height in Profile"
    else -> "BMI: ${formatNumber(model.currentBmi)}"
}

private fun complexText(model: OverviewModel): String = when {
    model.currentComplexBmi != null -> "Complex BMI: ${formatNumber(model.currentComplexBmi)}"
    else -> "Complex BMI: needs height, weight, and a waist"
}

private fun bodyFatText(model: OverviewModel): String? = when {
    model.bodyFatPercent != null -> "Body fat: ${formatNumber(model.bodyFatPercent)}%"
    model.bodyFatNeedsSex -> "Body fat: set gender in Profile"
    else -> null
}
