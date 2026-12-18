package com.grandsphere.plume.stats

enum class Gender { MALE, FEMALE }

enum class PartOfDay(val label: String, val hours: String) {
    MORNING("Morning", "04:00–12:00"),
    AFTERNOON("Afternoon", "12:00–20:00"),
    NIGHT("Night", "20:00–04:00"),
}

/** One logged moment. Weight and every girth are optional. */
data class WeighIn(
    val epochDay: Long,
    val minuteOfDay: Int,
    val weightKg: Double? = null,
    val waistCm: Double? = null,
    val hipsCm: Double? = null,
    val chestCm: Double? = null,
    val neckCm: Double? = null,
    val armCm: Double? = null,
    val thighCm: Double? = null,
    val calfCm: Double? = null,
    val note: String = "",
)

data class DayNote(
    val epochDay: Long,
    val cheated: Boolean = false,
    val exercised: Boolean = false,
    val note: String = "",
)

data class PeriodStats(
    val lowestWeightKg: Double? = null,
    val lowestDay: Long? = null,
    val bmi: Double? = null,
    val complexBmi: Double? = null,
    val changeKg: Double? = null,
    val cheatedDayCount: Int = 0,
    val exercisedDayCount: Int = 0,
    val hasNote: Boolean = false,
    val noteCount: Int = 0,
    val weightDayCheated: Boolean = false,
    val weightDayExercised: Boolean = false,
)

data class GirthSample(val label: String, val cm: Double, val epochDay: Long)

enum class HealthyKind { NEED_HEIGHT, NEED_WEIGHT, ABOVE, BELOW, WITHIN }

data class HealthyLine(val kind: HealthyKind, val kg: Double? = null)

data class BestMonth(val year: Int, val month: Int, val changeKg: Double)

/** weeklyKg is signed: negative means the fitted line is falling. */
data class Projection(
    val weeklyKg: Double,
    val goalEpochDay: Long?,
    val towardGoal: Boolean,
)

data class LowestPeriodResult(
    val leaders: List<PartOfDay>,
    val votes: Map<PartOfDay, Int>,
    val comparableDays: Int,
)

data class OverviewModel(
    val totalChangeKg: Double?,
    val totalSince: Long?,
    val weighInDays: Int,
    val bestMonth: BestMonth?,
    val worstMonth: BestMonth?,
    val currentWeightKg: Double?,
    val currentWeightDay: Long?,
    val currentBmi: Double?,
    val currentComplexBmi: Double?,
    val bodyFatPercent: Double?,
    val bodyFatNeedsSex: Boolean,
    val girths: List<GirthSample>,
    val healthy: HealthyLine,
    val goalDeltaKg: Double?,
    val desiredWeightKg: Double?,
    val targetBmi: Double?,
    val bmiGoalDeltaKg: Double?,
    val projection: Projection?,
    val lowestPeriod: LowestPeriodResult,
    val exerciseStreak: Int?,
    val noCheatStreak: Int?,
)
