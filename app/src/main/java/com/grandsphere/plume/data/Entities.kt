package com.grandsphere.plume.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.grandsphere.plume.stats.DayNote
import com.grandsphere.plume.stats.Gender
import com.grandsphere.plume.stats.WeighIn

@Entity(tableName = "profile")
data class Profile(
    @PrimaryKey val id: Int = 1,
    val ageYears: Int? = null,
    val gender: String? = null,
    val heightCm: Double? = null,
    val desiredWeightKg: Double? = null,
    val targetBmi: Double? = null,
    val exercisePerWeek: Double? = null,
    val cheatsPerWeek: Double? = null,
) {
    fun genderEnum(): Gender? = when (gender) {
        Gender.MALE.name -> Gender.MALE
        Gender.FEMALE.name -> Gender.FEMALE
        else -> null
    }

    companion object {
        fun genderName(gender: Gender?): String? = gender?.name
    }
}

@Entity(tableName = "days")
data class DayLog(
    @PrimaryKey val epochDay: Long,
    val cheated: Boolean = false,
    val exercised: Boolean = false,
    val note: String = "",
) {
    fun toNote() = DayNote(epochDay, cheated, exercised, note)
}

@Entity(
    tableName = "entries",
    indices = [Index("epochDay")],
)
data class Entry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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
) {
    fun toWeighIn() = WeighIn(
        epochDay, minuteOfDay, weightKg, waistCm, hipsCm, chestCm, neckCm, armCm, thighCm, calfCm, note,
    )
}

@Entity(tableName = "settings")
data class AppSettings(
    @PrimaryKey val id: Int = 1,
    val fontScale: Float = 1f,
    val appFontColor: Int = DEFAULT_FONT,
    val bgColor: Int = DEFAULT_BG,
    val actionColor: Int = DEFAULT_ACTION,
    val listGrouping: String = "MONTH",
    val graphRange: String = "MONTH",
    val graphSplit: Boolean = false,
    val graphAnchor: Long = 0L,
    val showBodyFat: Boolean = false,
    val showLogTabs: Boolean = false,
) {
    companion object {
        val DEFAULT_FONT = 0xFFE8EAED.toInt()
        val DEFAULT_BG = 0xFF000000.toInt()
        val DEFAULT_ACTION = 0xFFE6D6F5.toInt()
    }
}
