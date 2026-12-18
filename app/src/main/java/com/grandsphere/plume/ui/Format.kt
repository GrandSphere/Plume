package com.grandsphere.plume.ui

import com.grandsphere.plume.stats.BestMonth
import com.grandsphere.plume.stats.Gender
import com.grandsphere.plume.stats.HEALTHY_BMI_HIGH
import com.grandsphere.plume.stats.HEALTHY_BMI_LOW
import com.grandsphere.plume.stats.HealthyKind
import com.grandsphere.plume.stats.LowestPeriodResult
import com.grandsphere.plume.stats.OverviewModel
import com.grandsphere.plume.stats.PartOfDay
import com.grandsphere.plume.stats.PeriodStats
import com.grandsphere.plume.stats.WeighIn
import com.grandsphere.plume.stats.navyBodyFat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val dayMonth: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM", Locale.ENGLISH)
private val dayMonthYear: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)
private val monthYear: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
private val monthName: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM", Locale.ENGLISH)
private val shortMonth: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)

fun formatDay(epochDay: Long, withYear: Boolean): String {
    val date = LocalDate.ofEpochDay(epochDay)
    return date.format(if (withYear) dayMonthYear else dayMonth)
}

fun formatMonth(year: Int, month: Int, withYear: Boolean): String {
    val date = LocalDate.of(year, month, 1)
    return date.format(if (withYear) monthYear else monthName)
}

fun formatWeek(startEpoch: Long): String {
    val start = LocalDate.ofEpochDay(startEpoch)
    val end = start.plusDays(6)
    return when {
        start.year == end.year && start.month == end.month ->
            "${start.dayOfMonth}–${end.dayOfMonth} ${start.format(monthName)} ${start.year}"
        start.year == end.year ->
            "${start.dayOfMonth} ${start.format(monthName)}–${end.dayOfMonth} ${end.format(monthName)} ${start.year}"
        else ->
            "${start.dayOfMonth} ${start.format(monthName)} ${start.year}–${end.dayOfMonth} ${end.format(monthName)} ${end.year}"
    }
}

fun formatNumber(value: Double): String {
    val text = String.format(Locale.US, "%.1f", value)
    return if (text.endsWith(".0")) text.dropLast(2) else text
}

fun formatClock(minuteOfDay: Int): String =
    "%02d:%02d".format(minuteOfDay / 60, minuteOfDay % 60)

fun changePhrase(changeKg: Double): String = when {
    changeKg > 0.05 -> "Lost ${formatNumber(changeKg)} kg"
    changeKg < -0.05 -> "Gained ${formatNumber(-changeKg)} kg"
    else -> "No change"
}

fun cardTalk(
    title: String,
    stats: PeriodStats,
    heightMissing: Boolean,
    showChange: Boolean,
    showCounts: Boolean,
): String {
    val parts = mutableListOf(title)
    when {
        stats.lowestWeightKg == null -> parts += "No weigh-in"
        heightMissing -> {
            parts += "Weight ${formatNumber(stats.lowestWeightKg)} kilograms"
            parts += "Set height in Profile"
        }
        else -> {
            parts += "Weight ${formatNumber(stats.lowestWeightKg)} kilograms"
            stats.bmi?.let { parts += "BMI ${formatNumber(it)}" }
            stats.complexBmi?.let { parts += "Complex BMI ${formatNumber(it)}" }
        }
    }
    if (!showCounts && stats.weightDayCheated) parts += "Cheated"
    if (!showCounts && stats.weightDayExercised) parts += "Exercised"
    if (!showCounts && stats.hasNote) parts += "Has a note"
    if (showChange && stats.changeKg != null) parts += changePhrase(stats.changeKg).replace(" kg", " kilograms")
    if (showCounts) {
        parts += countPhrase(stats.cheatedDayCount, "cheated day")
        parts += countPhrase(stats.exercisedDayCount, "exercised day")
        if (stats.noteCount > 0) parts += countPhrase(stats.noteCount, "note")
    }
    return parts.joinToString(". ")
}

fun weightLine(model: OverviewModel): String =
    if (model.currentWeightKg == null) "Weight: no weigh-in yet" else "Weight: ${formatNumber(model.currentWeightKg)} kg"

fun changeLine(model: OverviewModel): String {
    val change = model.totalChangeKg ?: return "Lost: not enough weigh-ins"
    return changePhrase(change)
}

fun goalHeading(model: OverviewModel): String {
    val weight = model.desiredWeightKg?.let { "${formatNumber(it)} kg" }
    val bmi = model.targetBmi?.let { "${formatNumber(it)} BMI" }
    val bits = listOfNotNull(weight, bmi)
    return if (bits.isEmpty()) "Goal: set a weight and BMI in Profile" else "Goal: ${bits.joinToString(" (")}${if (bits.size == 2) ")" else ""}"
}

fun weightGoalLine(model: OverviewModel): String {
    val desired = model.desiredWeightKg ?: return "To reach weight goal: set a desired weight in Profile"
    val delta = model.goalDeltaKg ?: return "To reach weight goal: add a weigh-in"
    return when {
        abs(delta) < 0.05 -> "To reach weight goal: at ${formatNumber(desired)} kg"
        delta > 0 -> "To reach weight goal: Lose ${formatNumber(delta)} kg"
        else -> "To reach weight goal: Gain ${formatNumber(-delta)} kg"
    }
}

fun bmiGoalLine(model: OverviewModel): String {
    val target = model.targetBmi ?: return "To reach BMI goal: set a target BMI in Profile"
    val delta = model.bmiGoalDeltaKg ?: return "To reach BMI goal: set your height and add a weigh-in"
    return when {
        abs(delta) < 0.05 -> "To reach BMI goal: at BMI ${formatNumber(target)}"
        delta > 0 -> "To reach BMI goal: Lose ${formatNumber(delta)} kg"
        else -> "To reach BMI goal: Gain ${formatNumber(-delta)} kg"
    }
}

fun projectionSentence(model: OverviewModel): String {
    if (model.desiredWeightKg == null) return "Set a desired weight in Profile to project a goal date."
    if (model.weighInDays < 2) return "Add weigh-ins on at least two days to project a goal date."
    val projection = model.projection ?: return "Add weigh-ins on at least two days to project a goal date."
    if (projection.towardGoal && abs(model.goalDeltaKg ?: 1.0) < 0.05) return "You are at your goal weight."
    val rate = String.format(Locale.US, "%.2f", abs(projection.weeklyKg))
    if (!projection.towardGoal || projection.goalEpochDay == null) {
        val how = when {
            projection.weeklyKg <= -0.01 -> "losing about $rate kg/week"
            projection.weeklyKg >= 0.01 -> "gaining about $rate kg/week"
            else -> "holding steady"
        }
        return "Not moving toward your goal, $how."
    }
    return "At $rate kg/week, can reach by ${formatDay(projection.goalEpochDay, true)}"
}

fun bestMonthLine(best: BestMonth?): String {
    if (best == null) return "Best month: not enough weigh-ins"
    return "Best month: ${formatMonth(best.year, best.month, true)} (${formatNumber(best.changeKg)} kg)"
}

fun worstMonthLine(worst: BestMonth?): String {
    if (worst == null) return "Worst month: not enough weigh-ins"
    val signed = if (worst.changeKg < 0) formatNumber(worst.changeKg) else formatNumber(worst.changeKg)
    return "Worst month: ${formatMonth(worst.year, worst.month, true)} ($signed kg)"
}

fun bestTimeLine(result: LowestPeriodResult): String {
    if (result.comparableDays < 3 || result.leaders.isEmpty()) {
        return "Best Time: not enough days yet"
    }
    val names = result.leaders.joinToString(" and ") { "${it.label} (${it.hours})" }
    return "Best Time: $names"
}

fun exerciseStreakLine(days: Int?): String =
    if (days == null) "Exercise streak: set a weekly target in Profile" else "Exercise streak: $days days"

fun noCheatStreakLine(days: Int?): String =
    if (days == null) "No cheat streak: set a weekly target in Profile" else "No cheat streak: $days days"

private fun totalLine(model: OverviewModel): String {
    val since = model.totalSince ?: return "No weigh-ins yet."
    val change = model.totalChangeKg ?: return "One weigh-in day so far, on ${formatDay(since, true)}."
    val dated = changePhrase(change)
    return "$dated since ${formatDay(since, true)}."
}

private fun bestLine(best: BestMonth?): String {
    if (best == null) return "Not enough weigh-ins to compare months."
    val name = formatMonth(best.year, best.month, true)
    return when {
        best.changeKg > 0.05 -> "Best month: $name, lost ${formatNumber(best.changeKg)} kg."
        best.changeKg < -0.05 -> "No month with a loss. Smallest gain: $name, ${formatNumber(-best.changeKg)} kg."
        else -> "Best month: $name, no change."
    }
}

private fun bmiLine(model: OverviewModel): String = when {
    model.currentWeightKg == null -> "BMI needs a weigh-in."
    model.currentBmi == null -> "Set height in Profile to see BMI."
    else -> "BMI ${formatNumber(model.currentBmi)}."
}

private fun complexLine(model: OverviewModel): String = when {
    model.currentComplexBmi != null -> "Complex BMI ${formatNumber(model.currentComplexBmi)}."
    model.currentWeightKg == null || model.currentBmi == null -> "Complex BMI needs height, weight, and a waist measurement."
    else -> "Complex BMI needs a waist measurement."
}

private fun bodyFatLine(model: OverviewModel): String? = when {
    model.bodyFatPercent != null -> "Body fat ${formatNumber(model.bodyFatPercent)}% (US Navy)."
    model.bodyFatNeedsSex -> "Set gender in Profile to estimate body fat."
    else -> null
}

private fun healthyLine(model: OverviewModel): String = when (model.healthy.kind) {
    HealthyKind.NEED_HEIGHT -> "Set height in Profile to compare with the healthy BMI range."
    HealthyKind.NEED_WEIGHT -> "Add a weigh-in to compare with the healthy BMI range."
    HealthyKind.ABOVE -> "${formatNumber(model.healthy.kg ?: 0.0)} kg to lose to reach the healthy BMI range (BMI $HEALTHY_BMI_HIGH)."
    HealthyKind.BELOW -> "${formatNumber(model.healthy.kg ?: 0.0)} kg to gain to reach the healthy BMI range (BMI $HEALTHY_BMI_LOW)."
    HealthyKind.WITHIN -> "Within the healthy BMI range ($HEALTHY_BMI_LOW–$HEALTHY_BMI_HIGH)."
}

private fun goalLine(model: OverviewModel): String {
    val desired = model.desiredWeightKg ?: return "Set a desired weight in Profile."
    val delta = model.goalDeltaKg ?: return "Add a weigh-in to compare with your goal."
    return when {
        abs(delta) < 0.05 -> "At your goal weight of ${formatNumber(desired)} kg."
        delta > 0 -> "${formatNumber(delta)} kg to lose to reach ${formatNumber(desired)} kg."
        else -> "${formatNumber(-delta)} kg to gain to reach ${formatNumber(desired)} kg."
    }
}

private fun projectionLine(model: OverviewModel): String {
    if (model.desiredWeightKg == null) return "Set a desired weight in Profile to project a goal date."
    if (model.weighInDays < 2) return "Add weigh-ins on at least two days to project a goal date."
    val projection = model.projection ?: return "Add weigh-ins on at least two days to project a goal date."
    if (projection.towardGoal && abs(model.goalDeltaKg ?: 1.0) < 0.05) return "You are at your goal weight."
    val rate = String.format(Locale.US, "%.2f", abs(projection.weeklyKg))
    if (!projection.towardGoal || projection.goalEpochDay == null) {
        val how = when {
            projection.weeklyKg <= -0.01 -> "losing about $rate kg/week"
            projection.weeklyKg >= 0.01 -> "gaining about $rate kg/week"
            else -> "holding steady"
        }
        return "Not moving toward your goal, $how."
    }
    return "At $rate kg/week, about ${formatDay(projection.goalEpochDay, true)}."
}

private fun lowestLine(result: LowestPeriodResult): String {
    if (result.comparableDays < 3 || result.leaders.isEmpty()) {
        return "Not enough days with weigh-ins in more than one part of the day. A day is morning 04:00–12:00, afternoon 12:00–20:00, and night 20:00–04:00."
    }
    val names = result.leaders.joinToString(" and ") { "${it.label} (${it.hours})" }
    val votes = result.votes[result.leaders.first()] ?: 0
    return if (result.leaders.size == 1) {
        "$names is usually lowest, on $votes of ${result.comparableDays} comparable days."
    } else {
        "$names are tied for lowest, on $votes of ${result.comparableDays} comparable days."
    }
}

fun dayBodyFatPercent(entries: List<WeighIn>, gender: Gender?, heightCm: Double?): Double? {
    fun latest(pick: (WeighIn) -> Double?): Double? {
        val found = entries.filter { pick(it) != null }
            .maxWithOrNull(compareBy({ it.epochDay }, { it.minuteOfDay }))
            ?: return null
        return pick(found)
    }
    return navyBodyFat(gender, heightCm, latest { it.neckCm }, latest { it.waistCm }, latest { it.hipsCm })
}

fun dayBodyFatLine(entries: List<WeighIn>, gender: Gender?, heightCm: Double?): String? {
    fun latest(pick: (WeighIn) -> Double?): Double? {
        val found = entries.filter { pick(it) != null }
            .maxWithOrNull(compareBy({ it.epochDay }, { it.minuteOfDay }))
            ?: return null
        return pick(found)
    }
    val neck = latest { it.neckCm }
    val waist = latest { it.waistCm }
    val hips = latest { it.hipsCm }
    val fat = navyBodyFat(gender, heightCm, neck, waist, hips)
    return when {
        fat != null -> "Body fat ${formatNumber(fat)}% (US Navy)."
        gender == null && neck != null && waist != null && heightCm != null ->
            "Set gender in Profile to estimate body fat."
        else -> null
    }
}

fun graphSummary(
    title: String,
    points: List<Pair<Long, Double>>,
    cheatedDays: Int,
    startDay: Long,
    endDay: Long,
): String {
    if (points.isEmpty()) return "$title. No weigh-ins. The line is missing for this range."
    val low = points.minBy { it.second }
    val high = points.maxBy { it.second }
    val present = points.map { it.first }.toSet()
    val days = present.size
    val missing = (startDay..endDay).count { it !in present }
    val gap = if (missing == 0) {
        " The line covers every day in the range."
    } else {
        " The line is missing on ${countPhrase(missing, "day")} without a weigh-in."
    }
    val cheat = if (cheatedDays > 0) " Includes ${countPhrase(cheatedDays, "cheated day")}." else ""
    return "$title. Lowest ${formatNumber(low.second)} kilograms on ${formatDay(low.first, true)}. " +
        "Highest ${formatNumber(high.second)} kilograms on ${formatDay(high.first, true)}. " +
        "${countPhrase(days, "day")} with a weigh-in.$gap$cheat"
}

private fun countPhrase(count: Int, singular: String): String {
    val noun = if (count == 1) singular else singular + "s"
    return "$count $noun"
}

fun shortMonthLabel(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(shortMonth)

fun partLabel(part: PartOfDay): String = "${part.label} (${part.hours})"
