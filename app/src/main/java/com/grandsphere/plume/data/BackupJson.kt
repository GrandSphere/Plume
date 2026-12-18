package com.grandsphere.plume.data

import org.json.JSONArray
import org.json.JSONObject

object BackupJson {
    const val FORMAT = "Plume"
    const val SCHEMA_VERSION = 2

    data class Parsed(
        val profile: Profile,
        val days: List<DayLog>,
        val entries: List<Entry>,
        val settings: AppSettings,
    )

    fun importTemplate(): String = export(
        profile = Profile(
            ageYears = 40,
            gender = "MALE",
            heightCm = 180.0,
            desiredWeightKg = 80.0,
            targetBmi = 25.0,
            exercisePerWeek = 3.0,
            cheatsPerWeek = 1.0,
        ),
        days = listOf(
            DayLog(epochDay = 20000, cheated = false, exercised = true, note = "example day note"),
        ),
        entries = listOf(
            Entry(
                id = 1,
                epochDay = 20000,
                minuteOfDay = 450,
                weightKg = 80.0,
                waistCm = 90.0,
                hipsCm = 100.0,
                chestCm = 95.0,
                neckCm = 38.0,
                armCm = 32.0,
                thighCm = 55.0,
                calfCm = 38.0,
                note = "morning",
            ),
            Entry(
                id = 2,
                epochDay = 20000,
                minuteOfDay = 1200,
                weightKg = 80.4,
                note = "evening",
            ),
        ),
        settings = AppSettings(),
    )

    fun export(profile: Profile, days: List<DayLog>, entries: List<Entry>, settings: AppSettings): String {
        val root = JSONObject()
            .put("format", FORMAT)
            .put("schemaVersion", SCHEMA_VERSION)
            .put("profile", profileObject(profile))
            .put("days", JSONArray().apply { days.forEach { put(dayObject(it)) } })
            .put("entries", JSONArray().apply { entries.forEach { put(entryObject(it)) } })
            .put("settings", settingsObject(settings))
        return root.toString(2)
    }

    fun parse(text: String): Parsed {
        val root = JSONObject(text)
        if (root.optString("format") != FORMAT) throw IllegalArgumentException("FORMAT")
        val profile = if (root.has("profile") && !root.isNull("profile")) {
            profileFrom(root.getJSONObject("profile"))
        } else {
            Profile()
        }
        val settings = if (root.has("settings") && !root.isNull("settings")) {
            settingsFrom(root.getJSONObject("settings"))
        } else {
            AppSettings()
        }
        return Parsed(
            profile = profile,
            days = objects(root, "days").map { dayFrom(it) },
            entries = objects(root, "entries").map { entryFrom(it) },
            settings = settings,
        )
    }

    private fun profileObject(p: Profile) = JSONObject()
        .put("ageYears", p.ageYears ?: JSONObject.NULL)
        .put("gender", p.gender ?: JSONObject.NULL)
        .put("heightCm", p.heightCm ?: JSONObject.NULL)
        .put("desiredWeightKg", p.desiredWeightKg ?: JSONObject.NULL)
        .put("targetBmi", p.targetBmi ?: JSONObject.NULL)
        .put("exercisePerWeek", p.exercisePerWeek ?: JSONObject.NULL)
        .put("cheatsPerWeek", p.cheatsPerWeek ?: JSONObject.NULL)

    private fun profileFrom(obj: JSONObject) = Profile(
        ageYears = obj.optIntOrNull("ageYears"),
        gender = obj.optStringOrNull("gender"),
        heightCm = obj.optDoubleOrNull("heightCm"),
        desiredWeightKg = obj.optDoubleOrNull("desiredWeightKg"),
        targetBmi = obj.optDoubleOrNull("targetBmi"),
        exercisePerWeek = obj.optDoubleOrNull("exercisePerWeek"),
        cheatsPerWeek = obj.optDoubleOrNull("cheatsPerWeek"),
    )

    private fun dayObject(d: DayLog) = JSONObject()
        .put("epochDay", d.epochDay)
        .put("cheated", d.cheated)
        .put("exercised", d.exercised)
        .put("note", d.note)

    private fun dayFrom(obj: JSONObject) = DayLog(
        epochDay = obj.optLong("epochDay"),
        cheated = obj.optBoolean("cheated", false),
        exercised = obj.optBoolean("exercised", false),
        note = obj.optString("note", ""),
    )

    private fun entryObject(e: Entry) = JSONObject()
        .put("id", e.id)
        .put("epochDay", e.epochDay)
        .put("minuteOfDay", e.minuteOfDay)
        .put("weightKg", e.weightKg ?: JSONObject.NULL)
        .put("waistCm", e.waistCm ?: JSONObject.NULL)
        .put("hipsCm", e.hipsCm ?: JSONObject.NULL)
        .put("chestCm", e.chestCm ?: JSONObject.NULL)
        .put("neckCm", e.neckCm ?: JSONObject.NULL)
        .put("armCm", e.armCm ?: JSONObject.NULL)
        .put("thighCm", e.thighCm ?: JSONObject.NULL)
        .put("calfCm", e.calfCm ?: JSONObject.NULL)
        .put("note", e.note)

    private fun entryFrom(obj: JSONObject) = Entry(
        id = obj.optLong("id"),
        epochDay = obj.optLong("epochDay"),
        minuteOfDay = obj.optInt("minuteOfDay"),
        weightKg = obj.optDoubleOrNull("weightKg"),
        waistCm = obj.optDoubleOrNull("waistCm"),
        hipsCm = obj.optDoubleOrNull("hipsCm"),
        chestCm = obj.optDoubleOrNull("chestCm"),
        neckCm = obj.optDoubleOrNull("neckCm"),
        armCm = obj.optDoubleOrNull("armCm"),
        thighCm = obj.optDoubleOrNull("thighCm"),
        calfCm = obj.optDoubleOrNull("calfCm"),
        note = obj.optString("note", ""),
    )

    private fun settingsObject(s: AppSettings) = JSONObject()
        .put("fontScale", s.fontScale.toDouble())
        .put("appFontColor", s.appFontColor.toLong() and 0xFFFFFFFFL)
        .put("bgColor", s.bgColor.toLong() and 0xFFFFFFFFL)
        .put("actionColor", s.actionColor.toLong() and 0xFFFFFFFFL)
        .put("listGrouping", s.listGrouping)
        .put("graphRange", s.graphRange)
        .put("graphSplit", s.graphSplit)
        .put("graphAnchor", s.graphAnchor)
        .put("showBodyFat", s.showBodyFat)
        .put("showLogTabs", s.showLogTabs)

    private fun settingsFrom(obj: JSONObject): AppSettings {
        val defaults = AppSettings()
        return defaults.copy(
            fontScale = obj.optDouble("fontScale", defaults.fontScale.toDouble()).toFloat(),
            appFontColor = obj.color("appFontColor", defaults.appFontColor),
            bgColor = obj.color("bgColor", defaults.bgColor),
            actionColor = obj.color("actionColor", defaults.actionColor),
            listGrouping = obj.optString("listGrouping", defaults.listGrouping),
            graphRange = obj.optString("graphRange", defaults.graphRange),
            graphSplit = obj.optBoolean("graphSplit", defaults.graphSplit),
            graphAnchor = obj.optLong("graphAnchor", defaults.graphAnchor),
            showBodyFat = obj.optBoolean("showBodyFat", defaults.showBodyFat),
            showLogTabs = obj.optBoolean("showLogTabs", defaults.showLogTabs),
        )
    }

    private fun objects(root: JSONObject, key: String): List<JSONObject> {
        val array = root.optJSONArray(key) ?: return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                array.optJSONObject(i)?.let { add(it) }
            }
        }
    }

    private fun JSONObject.optDoubleOrNull(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        return optDouble(key).takeIf { !it.isNaN() }
    }

    private fun JSONObject.optIntOrNull(key: String): Int? {
        if (!has(key) || isNull(key)) return null
        return optInt(key)
    }

    private fun JSONObject.optStringOrNull(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key).ifBlank { null }
    }

    private fun JSONObject.color(key: String, default: Int): Int {
        if (!has(key) || isNull(key)) return default
        return optLong(key).toInt()
    }
}
