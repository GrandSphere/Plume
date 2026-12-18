package com.grandsphere.plume.stats

import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.time.DayOfWeek
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.roundToLong

private const val SPREAD_KG = 1.5
private const val HALF_LIFE_DAYS = 28.0
private const val FLAT_WEEKLY_KG = 0.05
private const val AT_GOAL_KG = 0.05
const val HEALTHY_BMI_LOW = 18.5
const val HEALTHY_BMI_HIGH = 24.9

fun partOfDay(minuteOfDay: Int): PartOfDay {
    val minute = minuteOfDay.coerceIn(0, 23 * 60 + 59)
    return when {
        minute >= 4 * 60 && minute < 12 * 60 -> PartOfDay.MORNING
        minute >= 12 * 60 && minute < 20 * 60 -> PartOfDay.AFTERNOON
        else -> PartOfDay.NIGHT
    }
}

fun weekStartEpoch(epochDay: Long): Long {
    val monday = LocalDate.ofEpochDay(epochDay)
        .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    return monday.toEpochDay()
}

/** Mean, or the median when the readings in the set differ by more than 1.5 kg. */
fun robustCenter(values: List<Double>): Double {
    require(values.isNotEmpty())
    if (values.size == 1) return values[0]
    val sorted = values.sorted()
    if (sorted.last() - sorted.first() > SPREAD_KG) {
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2.0
    }
    return values.average()
}

/**
 * Morning readings when any exist, otherwise afternoon, otherwise night.
 * Morning is the usual fasted weigh-in.
 */
fun dailyValue(readings: List<Pair<Int, Double>>): Double? {
    if (readings.isEmpty()) return null
    val grouped = readings.groupBy { partOfDay(it.first) }
    val chosen = grouped[PartOfDay.MORNING]
        ?: grouped[PartOfDay.AFTERNOON]
        ?: grouped[PartOfDay.NIGHT]
        ?: return null
    return robustCenter(chosen.map { it.second })
}

fun dailySeries(entries: List<WeighIn>): List<Pair<Long, Double>> {
    return entries
        .filter { it.weightKg != null }
        .groupBy { it.epochDay }
        .mapNotNull { (day, list) ->
            val value = dailyValue(list.map { it.minuteOfDay to it.weightKg!! }) ?: return@mapNotNull null
            day to value
        }
        .sortedBy { it.first }
}

fun periodSeries(entries: List<WeighIn>, part: PartOfDay): List<Pair<Long, Double>> {
    return entries
        .filter { it.weightKg != null && partOfDay(it.minuteOfDay) == part }
        .groupBy { it.epochDay }
        .map { (day, list) -> day to robustCenter(list.map { it.weightKg!! }) }
        .sortedBy { it.first }
}

fun bmi(weightKg: Double, heightCm: Double): Double? {
    if (weightKg <= 0.0 || heightCm <= 0.0) return null
    val metres = heightCm / 100.0
    return weightKg / (metres * metres)
}

/** BMI scaled by waist-to-height. Equals BMI when the waist is half the height. */
fun complexBmi(weightKg: Double, heightCm: Double, waistCm: Double): Double? {
    val index = bmi(weightKg, heightCm) ?: return null
    if (waistCm <= 0.0 || heightCm <= 0.0) return null
    return index * (waistCm / heightCm) / 0.5
}

/**
 * US Navy circumference body fat, Hodgdon and Beckett. Inputs are centimetres
 * and are converted to inches because the published coefficients use inches.
 */
fun navyBodyFat(
    gender: Gender?,
    heightCm: Double?,
    neckCm: Double?,
    waistCm: Double?,
    hipsCm: Double?,
): Double? {
    if (gender == null || heightCm == null || neckCm == null || waistCm == null) return null
    if (heightCm <= 0.0 || neckCm <= 0.0 || waistCm <= 0.0) return null
    val heightIn = heightCm / 2.54
    val neckIn = neckCm / 2.54
    val waistIn = waistCm / 2.54
    val percent = when (gender) {
        Gender.MALE -> {
            if (waistIn <= neckIn) return null
            val density = 1.0324 - 0.19077 * log10(waistIn - neckIn) + 0.15456 * log10(heightIn)
            fatPercent(density)
        }
        Gender.FEMALE -> {
            if (hipsCm == null || hipsCm <= 0.0) return null
            val hipsIn = hipsCm / 2.54
            if (waistIn + hipsIn <= neckIn) return null
            val density = 1.29579 - 0.35004 * log10(waistIn + hipsIn - neckIn) + 0.22100 * log10(heightIn)
            fatPercent(density)
        }
    }
    if (percent == null || percent !in 3.0..60.0) return null
    return percent
}

private fun fatPercent(density: Double): Double? {
    if (density <= 0.2) return null
    return 495.0 / density - 450.0
}

fun periodStats(
    epochDays: Set<Long>,
    entries: List<WeighIn>,
    notes: List<DayNote>,
    heightCm: Double?,
): PeriodStats {
    val inPeriod = entries.filter { it.epochDay in epochDays }
    val dayNotes = notes.filter { it.epochDay in epochDays }
    val weighed = inPeriod.filter { it.weightKg != null }
    val lowest = weighed.minWithOrNull(compareBy({ it.weightKg }, { it.epochDay }, { it.minuteOfDay }))
    val waist = when {
        lowest?.waistCm != null -> lowest.waistCm
        else -> inPeriod.filter { it.waistCm != null }
            .maxWithOrNull(compareBy({ it.epochDay }, { it.minuteOfDay }))
            ?.waistCm
    }
    val weight = lowest?.weightKg
    val index = if (weight != null && heightCm != null) bmi(weight, heightCm) else null
    val complex = if (weight != null && heightCm != null && waist != null) {
        complexBmi(weight, heightCm, waist)
    } else {
        null
    }
    val series = dailySeries(inPeriod)
    val change = if (series.size >= 2) series.first().second - series.last().second else null
    val flagDay = lowest?.epochDay?.let { day -> dayNotes.find { it.epochDay == day } }
    return PeriodStats(
        lowestWeightKg = weight,
        lowestDay = lowest?.epochDay,
        bmi = index,
        complexBmi = complex,
        changeKg = change,
        cheatedDayCount = dayNotes.count { it.cheated },
        exercisedDayCount = dayNotes.count { it.exercised },
        hasNote = dayNotes.any { it.note.isNotBlank() } || inPeriod.any { it.note.isNotBlank() },
        noteCount = dayNotes.count { it.note.isNotBlank() } + inPeriod.count { it.note.isNotBlank() },
        weightDayCheated = flagDay?.cheated == true,
        weightDayExercised = flagDay?.exercised == true,
    )
}

fun lowestPeriod(entries: List<WeighIn>): LowestPeriodResult {
    val votes = mutableMapOf<PartOfDay, Int>()
    var comparable = 0
    val byDay = entries.filter { it.weightKg != null }.groupBy { it.epochDay }
    for (list in byDay.values) {
        val centers = list.groupBy { partOfDay(it.minuteOfDay) }
            .mapValues { (_, readings) -> robustCenter(readings.map { it.weightKg!! }) }
        if (centers.size < 2) continue
        comparable++
        val min = centers.values.min()
        val winners = centers.filter { abs(it.value - min) < 1e-9 }.keys
        if (winners.size == 1) {
            val winner = winners.first()
            votes[winner] = (votes[winner] ?: 0) + 1
        }
    }
    if (comparable < 3) {
        return LowestPeriodResult(emptyList(), votes, comparable)
    }
    val top = votes.values.maxOrNull() ?: return LowestPeriodResult(emptyList(), votes, comparable)
    val leaders = PartOfDay.entries.filter { votes[it] == top }
    return LowestPeriodResult(leaders, votes, comparable)
}

fun monthChanges(entries: List<WeighIn>): List<BestMonth> {
    return entries.filter { it.weightKg != null }
        .groupBy {
            val date = LocalDate.ofEpochDay(it.epochDay)
            date.year to date.monthValue
        }
        .mapNotNull { (ym, list) ->
            val series = dailySeries(list)
            if (series.size < 2) null else BestMonth(ym.first, ym.second, series.first().second - series.last().second)
        }
}

fun bestMonth(entries: List<WeighIn>): BestMonth? = monthChanges(entries).maxByOrNull { it.changeKg }

fun worstMonth(entries: List<WeighIn>): BestMonth? = monthChanges(entries).minByOrNull { it.changeKg }

fun girthSeries(entries: List<WeighIn>, pick: (WeighIn) -> Double?): List<Pair<Long, Double>> {
    return entries.filter { pick(it) != null }
        .groupBy { it.epochDay }
        .map { (day, list) ->
            val latest = list.maxWith(compareBy({ it.minuteOfDay }))
            day to pick(latest)!!
        }
        .sortedBy { it.first }
}

/**
 * Completed weeks count only when they meet the weekly target.
 * The walk stops at the first miss, and also before the first logged day.
 * A null target means that streak is not available yet.
 */
fun streaks(
    notes: List<DayNote>,
    today: LocalDate,
    exercisePerWeek: Double?,
    cheatsPerWeek: Double?,
): Pair<Int?, Int?> {
    val byDay = notes.associateBy { it.epochDay }
    val first = notes.minOfOrNull { it.epochDay }
    val todayEpoch = today.toEpochDay()
    val thisMonday = weekStartEpoch(todayEpoch)
    fun exercised(epoch: Long) = byDay[epoch]?.exercised == true
    fun cheated(epoch: Long) = byDay[epoch]?.cheated == true
    fun weekQualifies(start: Long, pass: (Long) -> Boolean): Boolean {
        if (first == null || start + 6 < first) return false
        return pass(start)
    }
    val exercise = exercisePerWeek?.let { target ->
        var total = 0
        var start = thisMonday - 7
        var guard = 0
        while (guard++ < 520 && weekQualifies(start) { week ->
                (0L..6L).count { exercised(week + it) } >= target
            }
        ) {
            total += 7
            start -= 7
        }
        val thisWeek = (0L..6L).count { offset ->
            val epoch = thisMonday + offset
            epoch <= todayEpoch && exercised(epoch)
        }
        total + thisWeek
    }
    val noCheat = cheatsPerWeek?.let { target ->
        var total = 0
        var start = thisMonday - 7
        var guard = 0
        while (guard++ < 520 && weekQualifies(start) { week ->
                (0L..6L).count { cheated(week + it) } <= target
            }
        ) {
            total += 7
            start -= 7
        }
        var running = 0
        var days = 0
        var epoch = thisMonday
        while (epoch <= todayEpoch) {
            if (cheated(epoch)) running++
            if (running > target) break
            days++
            epoch++
        }
        total + days
    }
    return exercise to noCheat
}

/**
 * Exponentially weighted least squares through every daily value.
 * A point 28 days before the latest one has half the influence.
 */
fun project(series: List<Pair<Long, Double>>, goalKg: Double): Projection? {
    val points = series.sortedBy { it.first }
    if (points.size < 2) return null
    val origin = points.first().first.toDouble()
    val latest = points.last().first.toDouble()
    var sw = 0.0
    var sx = 0.0
    var sy = 0.0
    var sxx = 0.0
    var sxy = 0.0
    for ((day, weight) in points) {
        val x = day - origin
        val age = latest - day
        val w = exp(-ln(2.0) * age / HALF_LIFE_DAYS)
        sw += w
        sx += w * x
        sy += w * weight
        sxx += w * x * x
        sxy += w * x * weight
    }
    val denom = sw * sxx - sx * sx
    if (abs(denom) < 1e-9 || sw == 0.0) return Projection(0.0, null, false)
    val slope = (sw * sxy - sx * sy) / denom
    val intercept = (sy - slope * sx) / sw
    val trend = intercept + slope * (latest - origin)
    val weekly = slope * 7.0
    if (abs(trend - goalKg) < AT_GOAL_KG) {
        return Projection(weekly, points.last().first, true)
    }
    val toward = if (goalKg < trend) slope < 0 else slope > 0
    if (abs(weekly) < FLAT_WEEKLY_KG || !toward) {
        return Projection(weekly, null, false)
    }
    val days = (goalKg - trend) / slope
    return Projection(weekly, points.last().first + days.roundToLong(), true)
}

fun buildOverview(
    entries: List<WeighIn>,
    notes: List<DayNote>,
    gender: Gender?,
    heightCm: Double?,
    desiredWeightKg: Double?,
    targetBmi: Double?,
    exercisePerWeek: Double?,
    cheatsPerWeek: Double?,
    today: LocalDate = LocalDate.now(),
): OverviewModel {
    val series = dailySeries(entries)
    val totalChange = if (series.size >= 2) series.first().second - series.last().second else null
    val latest = entries.filter { it.weightKg != null }
        .maxWithOrNull(compareBy({ it.epochDay }, { it.minuteOfDay }))
    val currentWeight = latest?.weightKg
    val currentBmi = if (currentWeight != null && heightCm != null) bmi(currentWeight, heightCm) else null
    val waist = if (latest != null) {
        entries.filter { it.waistCm != null && it.epochDay <= latest.epochDay }
            .maxWithOrNull(compareBy({ it.epochDay }, { it.minuteOfDay }))
            ?.waistCm
    } else {
        null
    }
    val currentComplex = if (currentWeight != null && heightCm != null && waist != null) {
        complexBmi(currentWeight, heightCm, waist)
    } else {
        null
    }
    val girths = latestGirths(entries)
    val neck = girths.find { it.label == "Neck" }?.cm
    val waistAny = girths.find { it.label == "Waist" }?.cm
    val hips = girths.find { it.label == "Hips" }?.cm
    val bodyFat = navyBodyFat(gender, heightCm, neck, waistAny, hips)
    val needsSex = gender == null && neck != null && waistAny != null && heightCm != null
    val healthy = healthyLine(currentWeight, heightCm)
    val goalDelta = if (currentWeight != null && desiredWeightKg != null) currentWeight - desiredWeightKg else null
    val bmiGoalWeight = if (targetBmi != null && heightCm != null && heightCm > 0.0) {
        val metres = heightCm / 100.0
        targetBmi * metres * metres
    } else {
        null
    }
    val bmiGoalDelta = if (currentWeight != null && bmiGoalWeight != null) currentWeight - bmiGoalWeight else null
    val projection = if (desiredWeightKg != null) project(series, desiredWeightKg) else null
    val (exerciseStreak, noCheatStreak) = streaks(notes, today, exercisePerWeek, cheatsPerWeek)
    return OverviewModel(
        totalChangeKg = totalChange,
        totalSince = series.firstOrNull()?.first,
        weighInDays = series.size,
        bestMonth = bestMonth(entries),
        worstMonth = worstMonth(entries),
        currentWeightKg = currentWeight,
        currentWeightDay = latest?.epochDay,
        currentBmi = currentBmi,
        currentComplexBmi = currentComplex,
        bodyFatPercent = bodyFat,
        bodyFatNeedsSex = needsSex && bodyFat == null,
        girths = girths,
        healthy = healthy,
        goalDeltaKg = goalDelta,
        desiredWeightKg = desiredWeightKg,
        targetBmi = targetBmi,
        bmiGoalDeltaKg = bmiGoalDelta,
        projection = projection,
        lowestPeriod = lowestPeriod(entries),
        exerciseStreak = exerciseStreak,
        noCheatStreak = noCheatStreak,
    )
}

private fun healthyLine(weightKg: Double?, heightCm: Double?): HealthyLine {
    if (heightCm == null || heightCm <= 0.0) return HealthyLine(HealthyKind.NEED_HEIGHT)
    if (weightKg == null) return HealthyLine(HealthyKind.NEED_WEIGHT)
    val metres = heightCm / 100.0
    val upper = HEALTHY_BMI_HIGH * metres * metres
    val lower = HEALTHY_BMI_LOW * metres * metres
    return when {
        weightKg > upper + 0.05 -> HealthyLine(HealthyKind.ABOVE, weightKg - upper)
        weightKg < lower - 0.05 -> HealthyLine(HealthyKind.BELOW, lower - weightKg)
        else -> HealthyLine(HealthyKind.WITHIN)
    }
}

private val girthPickers = listOf(
    "Waist" to { it: WeighIn -> it.waistCm },
    "Hips" to { it: WeighIn -> it.hipsCm },
    "Chest" to { it: WeighIn -> it.chestCm },
    "Neck" to { it: WeighIn -> it.neckCm },
    "Upper arm" to { it: WeighIn -> it.armCm },
    "Thigh" to { it: WeighIn -> it.thighCm },
    "Calf" to { it: WeighIn -> it.calfCm },
)

private fun latestGirths(entries: List<WeighIn>): List<GirthSample> {
    return girthPickers.mapNotNull { (label, pick) ->
        val found = entries.filter { pick(it) != null }
            .maxWithOrNull(compareBy({ it.epochDay }, { it.minuteOfDay }))
            ?: return@mapNotNull null
        GirthSample(label, pick(found)!!, found.epochDay)
    }
}
