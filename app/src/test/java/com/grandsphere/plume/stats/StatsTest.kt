package com.grandsphere.plume.stats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StatsTest {
    @Test
    fun dateDigitsAndSeparators() {
        assertEquals(DayMonth(26, 1), (parseDayMonth("2601") as FieldParse.Ok).value)
        assertEquals(DayMonth(26, 1), (parseDayMonth("26/01") as FieldParse.Ok).value)
        assertEquals(DayMonth(26, 1), (parseDayMonth("26-1") as FieldParse.Ok).value)
        assertEquals(DayMonth(26, 1), (parseDayMonth("26.01") as FieldParse.Ok).value)
        assertEquals(DayMonth(26, 1), (parseDayMonth("26 01") as FieldParse.Ok).value)
        assertTrue(parseDayMonth("301") is FieldParse.Incomplete)
        assertTrue(parseDayMonth("111") is FieldParse.Incomplete)
        assertTrue(parseDayMonth("151") is FieldParse.Incomplete)
        assertTrue(parseDayMonth("32") is FieldParse.Incomplete)
        assertTrue(parseDayMonth("3201") is FieldParse.Invalid)
        assertTrue(parseDayMonth("26/") is FieldParse.Incomplete)
        assertTrue(isRealDate(2024, 2, 29))
        assertTrue(!isRealDate(2026, 2, 31))
    }

    @Test
    fun yearAndTime() {
        assertEquals(2026, (parseYear("26") as FieldParse.Ok).value)
        assertEquals(2026, (parseYear("2026") as FieldParse.Ok).value)
        assertTrue(parseYear("202") is FieldParse.Incomplete)
        assertTrue(parseYear("1899") is FieldParse.Invalid)
        assertEquals(14 * 60 + 30, (parseTime("1430") as FieldParse.Ok).value)
        assertEquals(9 * 60 + 30, (parseTime("930") as FieldParse.Ok).value)
        assertEquals(9 * 60 + 5, (parseTime("9:05") as FieldParse.Ok).value)
        assertEquals(14 * 60 + 30, (parseTime("14/30") as FieldParse.Ok).value)
        assertEquals(14 * 60 + 30, (parseTime("14-30") as FieldParse.Ok).value)
        assertTrue(parseTime("1460") is FieldParse.Invalid)
        assertTrue(parseTime("24:00") is FieldParse.Invalid)
        assertEquals(98.5, (parseDecimal("98,5") as FieldParse.Ok).value, 0.0001)
        assertTrue(parseDecimal("") is FieldParse.Empty)
        assertTrue(parseDecimal("98.") is FieldParse.Incomplete)
    }

    @Test
    fun partsOfDay() {
        assertEquals(PartOfDay.NIGHT, partOfDay(3 * 60 + 59))
        assertEquals(PartOfDay.MORNING, partOfDay(4 * 60))
        assertEquals(PartOfDay.MORNING, partOfDay(11 * 60 + 59))
        assertEquals(PartOfDay.AFTERNOON, partOfDay(12 * 60))
        assertEquals(PartOfDay.AFTERNOON, partOfDay(19 * 60 + 59))
        assertEquals(PartOfDay.NIGHT, partOfDay(20 * 60))
    }

    @Test
    fun weekStartsOnMonday() {
        val sunday = LocalDate.of(2026, 1, 4).toEpochDay()
        val monday = LocalDate.of(2026, 1, 5).toEpochDay()
        assertEquals(LocalDate.of(2025, 12, 29).toEpochDay(), weekStartEpoch(sunday))
        assertEquals(monday, weekStartEpoch(monday))
    }

    @Test
    fun bmiAndComplexBmi() {
        assertEquals(25.0, bmi(81.0, 180.0)!!, 0.001)
        assertEquals(25.0, complexBmi(81.0, 180.0, 90.0)!!, 0.001)
        assertEquals(27.778, complexBmi(81.0, 180.0, 100.0)!!, 0.01)
    }

    @Test
    fun navyUsesInches() {
        val male = navyBodyFat(Gender.MALE, 177.8, 38.1, 91.44, null)
        assertEquals(14.641, male!!, 0.02)
        val female = navyBodyFat(Gender.FEMALE, 165.0, 32.0, 75.0, 100.0)
        assertEquals(6.794, female!!, 0.02)
        assertNull(navyBodyFat(Gender.MALE, 180.0, 40.0, 38.0, null))
        assertNull(navyBodyFat(Gender.FEMALE, 165.0, 32.0, 75.0, null))
    }

    @Test
    fun dailyValuePrefersMorningAndUsesMedianWhenSpreadIsLarge() {
        val morning = dailyValue(listOf(7 * 60 to 80.0, 8 * 60 to 80.2, 21 * 60 to 83.0))
        assertEquals(80.1, morning!!, 0.001)
        val median = dailyValue(listOf(7 * 60 to 70.0, 8 * 60 to 71.0, 9 * 60 to 74.0))
        assertEquals(71.0, median!!, 0.001)
        val afternoon = dailyValue(listOf(13 * 60 to 81.0, 22 * 60 to 79.0))
        assertEquals(81.0, afternoon!!, 0.001)
    }

    @Test
    fun periodChangeAndWaistChoice() {
        val day = LocalDate.of(2026, 11, 27).toEpochDay()
        val entries = listOf(
            WeighIn(day, 8 * 60, 102.0, waistCm = 80.0),
            WeighIn(day, 10 * 60, 100.0),
            WeighIn(day, 12 * 60, 99.0),
            WeighIn(day, 14 * 60, 110.0, waistCm = 95.0),
        )
        val stats = periodStats(setOf(day), entries, emptyList(), 180.0)
        assertEquals(99.0, stats.lowestWeightKg!!, 0.001)
        val expected = complexBmi(99.0, 180.0, 95.0)!!
        assertEquals(expected, stats.complexBmi!!, 0.001)

        val withOwnWaist = entries + WeighIn(day, 12 * 60, 98.0, waistCm = 70.0)
        val own = periodStats(setOf(day), withOwnWaist, emptyList(), 180.0)
        assertEquals(complexBmi(98.0, 180.0, 70.0)!!, own.complexBmi!!, 0.001)

        val later = day + 9
        val change = periodStats(
            setOf(day, later),
            listOf(
                WeighIn(day, 7 * 60, 100.0),
                WeighIn(day, 21 * 60, 110.0),
                WeighIn(later, 7 * 60, 98.0),
            ),
            listOf(DayNote(later, cheated = true, exercised = true, note = "late meal")),
            180.0,
        )
        assertEquals(2.0, change.changeKg!!, 0.001)
        assertTrue(change.weightDayCheated)
        assertEquals(1, change.cheatedDayCount)
        assertTrue(change.hasNote)
    }

    @Test
    fun lowestPeriodNeedsThreeComparableDays() {
        fun day(offset: Long, morning: Double?, afternoon: Double?, night: Double?) = listOfNotNull(
            morning?.let { WeighIn(offset, 7 * 60, it) },
            afternoon?.let { WeighIn(offset, 15 * 60, it) },
            night?.let { WeighIn(offset, 21 * 60, it) },
        )
        val few = lowestPeriod(day(1, 80.0, 82.0, null) + day(2, 80.0, null, 83.0))
        assertTrue(few.leaders.isEmpty())
        val enough = lowestPeriod(
            day(1, 80.0, 82.0, null) +
                day(2, 80.0, null, 83.0) +
                day(3, null, 80.0, 82.0),
        )
        assertEquals(listOf(PartOfDay.MORNING), enough.leaders)
        assertEquals(3, enough.comparableDays)
        assertEquals(2, enough.votes[PartOfDay.MORNING])
    }

    @Test
    fun projectionUsesEveryPoint() {
        val series = listOf(0L to 100.0, 28L to 96.0)
        val projection = project(series, 90.0)!!
        assertEquals(-1.0, projection.weeklyKg, 0.001)
        assertEquals(70L, projection.goalEpochDay)
        assertTrue(projection.towardGoal)

        val flat = project(listOf(0L to 100.0, 10L to 100.0), 90.0)!!
        assertTrue(!flat.towardGoal)
        assertNull(flat.goalEpochDay)

        val away = project(listOf(0L to 100.0, 10L to 102.0), 90.0)!!
        assertTrue(!away.towardGoal)
    }

    @Test
    fun bestMonthIsTheLargestDrop() {
        val jan1 = LocalDate.of(2026, 1, 1).toEpochDay()
        val jan20 = LocalDate.of(2026, 1, 20).toEpochDay()
        val feb1 = LocalDate.of(2026, 2, 1).toEpochDay()
        val feb20 = LocalDate.of(2026, 2, 20).toEpochDay()
        val best = bestMonth(
            listOf(
                WeighIn(jan1, 7 * 60, 100.0),
                WeighIn(jan20, 7 * 60, 96.0),
                WeighIn(feb1, 7 * 60, 96.0),
                WeighIn(feb20, 7 * 60, 95.0),
            ),
        )!!
        assertEquals(2026, best.year)
        assertEquals(1, best.month)
        assertEquals(4.0, best.changeKg, 0.001)
        val worst = worstMonth(
            listOf(
                WeighIn(jan1, 7 * 60, 100.0),
                WeighIn(jan20, 7 * 60, 96.0),
                WeighIn(feb1, 7 * 60, 96.0),
                WeighIn(feb20, 7 * 60, 95.0),
            ),
        )!!
        assertEquals(2, worst.month)
        assertEquals(1.0, worst.changeKg, 0.001)
    }

    @Test
    fun streaksUseWeeklyTargetsAndStopAtAMiss() {
        val today = LocalDate.of(2026, 1, 7)
        val monday = LocalDate.of(2026, 1, 5).toEpochDay()
        val previous = monday - 7
        val notes = listOf(
            DayNote(previous, exercised = true),
            DayNote(previous + 1, exercised = true),
            DayNote(previous + 2, exercised = true),
            DayNote(previous + 3, exercised = true),
            DayNote(monday, exercised = true),
            DayNote(monday + 1, exercised = true),
        )
        val (exercise, noCheat) = streaks(notes, today, 3.0, 0.5)
        assertEquals(9, exercise)
        assertEquals(10, noCheat)
        val broken = notes + DayNote(previous + 4, cheated = true)
        val (_, cheated) = streaks(broken, today, 3.0, 0.5)
        assertEquals(3, cheated)
        val unset = streaks(notes, today, null, null)
        assertNull(unset.first)
        assertNull(unset.second)
    }

    @Test
    fun noteCountIncludesDayAndEntryNotes() {
        val day = LocalDate.of(2026, 4, 1).toEpochDay()
        val stats = periodStats(
            setOf(day),
            listOf(WeighIn(day, 7 * 60, 90.0, note = "entry"), WeighIn(day, 8 * 60, 91.0)),
            listOf(DayNote(day, note = "day")),
            180.0,
        )
        assertEquals(2, stats.noteCount)
        assertTrue(stats.hasNote)
    }

    @Test
    fun cheatedWeightStillCounts() {
        val first = LocalDate.of(2026, 3, 1).toEpochDay()
        val second = first + 10
        val overview = buildOverview(
            listOf(
                WeighIn(first, 7 * 60, 100.0),
                WeighIn(second, 7 * 60, 98.0),
            ),
            emptyList(),
            Gender.MALE,
            180.0,
            90.0,
            null,
            null,
            null,
        )
        assertEquals(2.0, overview.totalChangeKg!!, 0.001)
        assertEquals(98.0, overview.currentWeightKg!!, 0.001)
        assertTrue(overview.projection!!.towardGoal)
    }
}
