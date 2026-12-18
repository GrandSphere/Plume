package com.grandsphere.plume.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grandsphere.plume.data.AppSettings
import com.grandsphere.plume.data.DayLog
import com.grandsphere.plume.data.Entry
import com.grandsphere.plume.stats.PartOfDay
import com.grandsphere.plume.stats.WeighIn
import com.grandsphere.plume.stats.dailySeries
import com.grandsphere.plume.stats.girthSeries
import com.grandsphere.plume.stats.periodSeries
import com.grandsphere.plume.ui.chrome.ScreenBar
import com.grandsphere.plume.ui.chrome.SettingsSwitchRow
import com.grandsphere.plume.ui.chrome.SymbolIcon
import com.grandsphere.plume.ui.chrome.chipColors
import com.grandsphere.plume.ui.theme.AfternoonAmber
import com.grandsphere.plume.ui.theme.CheatRed
import com.grandsphere.plume.ui.theme.MorningBlue
import com.grandsphere.plume.ui.theme.NightPurple
import java.time.LocalDate

enum class GraphRange { MONTH, YEAR, ALL }

@Composable
fun GraphScreen(
    entries: List<Entry>,
    days: List<DayLog>,
    settings: AppSettings,
    onSettings: ((AppSettings) -> AppSettings) -> Unit,
    girth: String? = null,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val range = GraphRange.entries.find { it.name == settings.graphRange } ?: GraphRange.MONTH
    val today = LocalDate.now()
    val anchorDate = if (settings.graphAnchor == 0L) today else LocalDate.ofEpochDay(settings.graphAnchor)
    val start: LocalDate
    val end: LocalDate
    val title: String
    when (range) {
        GraphRange.MONTH -> {
            start = anchorDate.withDayOfMonth(1)
            end = start.withDayOfMonth(start.lengthOfMonth())
            title = formatMonth(start.year, start.monthValue, true)
        }
        GraphRange.YEAR -> {
            start = LocalDate.of(anchorDate.year, 1, 1)
            end = LocalDate.of(anchorDate.year, 12, 31)
            title = anchorDate.year.toString()
        }
        GraphRange.ALL -> {
            val present = entries.map { it.epochDay }
            if (present.isEmpty()) {
                start = today
                end = today
            } else {
                start = LocalDate.ofEpochDay(present.min())
                end = LocalDate.ofEpochDay(present.max())
            }
            title = "All time"
        }
    }
    val startDay = start.toEpochDay()
    val endDay = end.toEpochDay()
    val weighIns = entries.map { it.toWeighIn() }.filter { it.epochDay in startDay..endDay }
    val single = dailySeries(weighIns)
    val morning = periodSeries(weighIns, PartOfDay.MORNING)
    val afternoon = periodSeries(weighIns, PartOfDay.AFTERNOON)
    val night = periodSeries(weighIns, PartOfDay.NIGHT)
    val cheated = days.filter { it.cheated && it.epochDay in startDay..endDay }.map { it.epochDay }.toSet()
    val plotted = if (settings.graphSplit) morning + afternoon + night else single
    val cheatedOnChart = plotted.map { it.first }.distinct().count { it in cheated }
    val summary = graphSummary(
        title,
        if (settings.graphSplit) plotted else single,
        cheatedOnChart,
        startDay,
        endDay,
    )
    val action = Color(settings.actionColor)
    val dimension = girth != null
    var selectedParts by remember(girth) { mutableStateOf(setOfNotNull(girth)) }
    val partSeries = if (!dimension) emptyList() else {
        girthPickers.mapNotNull { (label, color, pick) ->
            if (label !in selectedParts) return@mapNotNull null
            val series = girthSeries(weighIns, pick)
            if (series.isEmpty()) null else Triple(label, color, series)
        }
    }

    Column(Modifier.fillMaxSize()) {
        ScreenBar(title = if (dimension) "Dimensions" else "Graph", onBack = onBack)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(GraphRange.MONTH to "Month", GraphRange.YEAR to "Year", GraphRange.ALL to "All time").forEach { (item, label) ->
                    FilterChip(
                        selected = range == item,
                        onClick = { onSettings { it.copy(graphRange = item.name, graphAnchor = 0) } },
                        label = { Text(label) },
                        colors = chipColors(),
                    )
                }
            }
            if (range != GraphRange.ALL) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        val previous = if (range == GraphRange.MONTH) start.minusMonths(1) else start.minusYears(1)
                        onSettings { it.copy(graphAnchor = previous.toEpochDay()) }
                    }) {
                        SymbolIcon(
                            "chevron_left",
                            contentDescription = if (range == GraphRange.MONTH) "Previous month" else "Previous year",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Text(
                        title,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 16.sp,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = {
                        val next = if (range == GraphRange.MONTH) start.plusMonths(1) else start.plusYears(1)
                        onSettings { it.copy(graphAnchor = next.toEpochDay()) }
                    }) {
                        SymbolIcon(
                            "chevron_right",
                            contentDescription = if (range == GraphRange.MONTH) "Next month" else "Next year",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            } else {
                Text(title, color = MaterialTheme.colorScheme.onBackground, fontSize = 16.sp, modifier = Modifier.padding(vertical = 8.dp))
            }
            if (dimension) {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    girthPickers.forEach { (label, _, _) ->
                        FilterChip(
                            selected = label in selectedParts,
                            onClick = {
                                selectedParts = if (label in selectedParts) selectedParts - label else selectedParts + label
                            },
                            label = { Text(label) },
                            colors = chipColors(),
                        )
                    }
                }
            } else {
                SettingsSwitchRow(
                    label = "Show morning, afternoon, and night",
                    checked = settings.graphSplit,
                    onChecked = { on -> onSettings { it.copy(graphSplit = on) } },
                )
            }
            if (dimension) {
                if (partSeries.isEmpty()) {
                    Text(
                        "No measurements in this range",
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                } else {
                    DimensionChart(startDay, endDay, range, partSeries, partSeries.joinToString(". ") { "${it.first}, ${it.third.size} points" })
                    partSeries.forEach { (label, color, _) -> LegendRow(color, label) }
                }
            } else if (plotted.isEmpty()) {
                Text(
                    summary,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            } else {
                WeightChart(
                    startDay = startDay,
                    endDay = endDay,
                    range = range,
                    split = settings.graphSplit,
                    single = single,
                    morning = morning,
                    afternoon = afternoon,
                    night = night,
                    cheated = cheated,
                    action = action,
                    summary = summary,
                )
                if (settings.graphSplit) {
                    LegendRow(MorningBlue, "Morning, solid")
                    LegendRow(AfternoonAmber, "Afternoon, dashed")
                    LegendRow(NightPurple, "Night, dotted")
                }
            }
        }
    }
}

@Composable
private fun LegendRow(color: Color, label: String) {
    Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.padding(end = 8.dp).width(28.dp).height(8.dp)) {
            drawLine(color, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth = 4f)
        }
        Text(label, color = MaterialTheme.colorScheme.onBackground, fontSize = 14.sp)
    }
}

@Composable
private fun WeightChart(
    startDay: Long,
    endDay: Long,
    range: GraphRange,
    split: Boolean,
    single: List<Pair<Long, Double>>,
    morning: List<Pair<Long, Double>>,
    afternoon: List<Pair<Long, Double>>,
    night: List<Pair<Long, Double>>,
    cheated: Set<Long>,
    action: Color,
    summary: String,
) {
    val measurer = rememberTextMeasurer()
    val labelColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
    val axis = MaterialTheme.colorScheme.outline
    val style = remember(labelColor) { TextStyle(color = labelColor, fontSize = 11.sp) }
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(300.dp)
            .semantics { contentDescription = summary }
            .padding(top = 8.dp),
    ) {
        val points = if (split) morning + afternoon + night else single
        val minW = points.minOf { it.second } - 1.0
        val maxW = points.maxOf { it.second } + 1.0
        val spanY = (maxW - minW).coerceAtLeast(0.1)
        val left = 48.dp.toPx()
        val bottom = size.height - 28.dp.toPx()
        val top = 8.dp.toPx()
        val right = size.width - 8.dp.toPx()
        val plotW = (right - left).coerceAtLeast(1f)
        val plotH = (bottom - top).coerceAtLeast(1f)
        fun xOf(day: Long): Float {
            if (startDay == endDay) return left + plotW / 2f
            return left + ((day - startDay).toFloat() / (endDay - startDay).toFloat()) * plotW
        }
        fun yOf(weight: Double): Float = top + ((maxW - weight) / spanY).toFloat() * plotH
        drawLine(axis, Offset(left, top), Offset(left, bottom), strokeWidth = 1.dp.toPx())
        drawLine(axis, Offset(left, bottom), Offset(right, bottom), strokeWidth = 1.dp.toPx())
        val yTicks = 4
        for (i in 0..yTicks) {
            val weight = minW + spanY * i / yTicks
            val y = yOf(weight)
            val label = formatNumber(weight)
            val measured = measurer.measure(label, style)
            drawText(measured, topLeft = Offset(0f, y - measured.size.height / 2f))
        }
        xLabels(range, startDay, endDay).forEach { (day, label) ->
            val measured = measurer.measure(label, style)
            val x = xOf(day) - measured.size.width / 2f
            drawText(measured, topLeft = Offset(x.coerceIn(left, right - measured.size.width), bottom + 4.dp.toPx()))
        }
        fun drawSeries(series: List<Pair<Long, Double>>, color: Color, effect: PathEffect?) {
            if (series.isEmpty()) return
            val path = Path()
            series.forEachIndexed { index, (day, weight) ->
                val x = xOf(day)
                val y = yOf(weight)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path,
                color,
                style = Stroke(
                    width = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = effect,
                ),
            )
            series.forEach { (day, weight) ->
                val pointColor = if (!split && day in cheated) CheatRed else color
                drawCircle(pointColor, radius = 4.dp.toPx(), center = Offset(xOf(day), yOf(weight)))
            }
        }
        if (split) {
            drawSeries(morning, MorningBlue, null)
            drawSeries(afternoon, AfternoonAmber, PathEffect.dashPathEffect(floatArrayOf(14f, 10f)))
            drawSeries(night, NightPurple, PathEffect.dashPathEffect(floatArrayOf(3f, 8f)))
        } else {
            drawSeries(single, action, null)
        }
    }
}

private val girthPickers = listOf(
    Triple("Waist", MorningBlue, { it: WeighIn -> it.waistCm }),
    Triple("Hips", AfternoonAmber, { it: WeighIn -> it.hipsCm }),
    Triple("Chest", NightPurple, { it: WeighIn -> it.chestCm }),
    Triple("Neck", Color(0xFF81C995), { it: WeighIn -> it.neckCm }),
    Triple("Upper arm", CheatRed, { it: WeighIn -> it.armCm }),
    Triple("Thigh", Color(0xFF78D9EC), { it: WeighIn -> it.thighCm }),
    Triple("Calf", Color(0xFFF28B82), { it: WeighIn -> it.calfCm }),
)

@Composable
private fun DimensionChart(
    startDay: Long,
    endDay: Long,
    range: GraphRange,
    series: List<Triple<String, Color, List<Pair<Long, Double>>>>,
    summary: String,
) {
    val measurer = rememberTextMeasurer()
    val labelColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
    val axis = MaterialTheme.colorScheme.outline
    val style = remember(labelColor) { TextStyle(color = labelColor, fontSize = 11.sp) }
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(300.dp)
            .semantics { contentDescription = summary }
            .padding(top = 8.dp),
    ) {
        val points = series.flatMap { it.third }
        val minW = points.minOf { it.second } - 1.0
        val maxW = points.maxOf { it.second } + 1.0
        val spanY = (maxW - minW).coerceAtLeast(0.1)
        val left = 48.dp.toPx()
        val bottom = size.height - 28.dp.toPx()
        val top = 8.dp.toPx()
        val right = size.width - 8.dp.toPx()
        val plotW = (right - left).coerceAtLeast(1f)
        val plotH = (bottom - top).coerceAtLeast(1f)
        fun xOf(day: Long): Float {
            if (startDay == endDay) return left + plotW / 2f
            return left + ((day - startDay).toFloat() / (endDay - startDay).toFloat()) * plotW
        }
        fun yOf(value: Double): Float = top + ((maxW - value) / spanY).toFloat() * plotH
        drawLine(axis, Offset(left, top), Offset(left, bottom), strokeWidth = 1.dp.toPx())
        drawLine(axis, Offset(left, bottom), Offset(right, bottom), strokeWidth = 1.dp.toPx())
        for (i in 0..4) {
            val value = minW + spanY * i / 4
            val y = yOf(value)
            val measured = measurer.measure(formatNumber(value), style)
            drawText(measured, topLeft = Offset(0f, y - measured.size.height / 2f))
        }
        xLabels(range, startDay, endDay).forEach { (day, label) ->
            val measured = measurer.measure(label, style)
            val x = xOf(day) - measured.size.width / 2f
            drawText(measured, topLeft = Offset(x.coerceIn(left, right - measured.size.width), bottom + 4.dp.toPx()))
        }
        series.forEach { (_, color, pointsOnLine) ->
            val path = Path()
            pointsOnLine.forEachIndexed { index, (day, value) ->
                val x = xOf(day)
                val y = yOf(value)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            pointsOnLine.forEach { (day, value) ->
                drawCircle(color, radius = 4.dp.toPx(), center = Offset(xOf(day), yOf(value)))
            }
        }
    }
}

private fun xLabels(range: GraphRange, startDay: Long, endDay: Long): List<Pair<Long, String>> {
    val start = LocalDate.ofEpochDay(startDay)
    val end = LocalDate.ofEpochDay(endDay)
    return when (range) {
        GraphRange.MONTH -> {
            val marks = mutableListOf(1, 8, 15, 22, end.dayOfMonth)
            marks.distinct().sorted().map { day ->
                start.withDayOfMonth(day).toEpochDay() to day.toString()
            }
        }
        GraphRange.YEAR -> (1..12).map { month ->
            val date = LocalDate.of(start.year, month, 1)
            date.toEpochDay() to shortMonthLabel(date.toEpochDay())
        }
        GraphRange.ALL -> {
            val span = endDay - startDay
            when {
                span <= 40 -> {
                    val step = if (span <= 10) 1L else 5L
                    buildList {
                        var day = startDay
                        while (day <= endDay) {
                            add(day to LocalDate.ofEpochDay(day).dayOfMonth.toString())
                            day += step
                        }
                        if (lastOrNull()?.first != endDay) add(endDay to end.dayOfMonth.toString())
                    }
                }
                span > 500 -> {
                    (start.year..end.year).map { year ->
                        val date = LocalDate.of(year, 1, 1).let { if (it.isBefore(start)) start else it }
                        date.toEpochDay() to year.toString()
                    }
                }
                else -> {
                    val labels = mutableListOf<Pair<Long, String>>()
                    var cursor = start.withDayOfMonth(1)
                    while (!cursor.isAfter(end)) {
                        val day = maxOf(cursor.toEpochDay(), startDay)
                        labels += day to shortMonthLabel(day)
                        cursor = cursor.plusMonths(1)
                    }
                    labels
                }
            }
        }
    }
}
