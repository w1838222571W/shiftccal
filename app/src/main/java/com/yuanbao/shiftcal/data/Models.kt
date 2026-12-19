package com.yuanbao.shiftcal.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/* ============ 班次 ============ */
data class Shift(
    val id: String,
    val name: String,
    val color: String,      // #RRGGBB
    val start: String?,     // HH:mm，可空=不填时段
    val end: String?,       // HH:mm
    val isRest: Boolean,    // 是否为休息班
    val crossDay: Boolean   // 是否跨零点（夜班）
) {
    fun spanText(): String = if (start.isNullOrBlank()) "" else "$start–$end"
    fun isWork(): Boolean = !isRest
    companion object {
        fun rest() = Shift("rest", "休息", "#8E8E93", null, null, true, false)
        fun fromJson(o: JSONObject) = Shift(
            id = o.optString("id"),
            name = o.optString("name", "班次"),
            color = o.optString("color", "#6C7BFF"),
            start = o.optString("start", "").ifBlank { null },
            end = o.optString("end", "").ifBlank { null },
            isRest = o.optBoolean("isRest", false),
            crossDay = o.optBoolean("crossDay", false)
        )
    }
    fun toJson() = JSONObject().apply {
        put("id", id); put("name", name); put("color", color)
        put("start", start ?: ""); put("end", end ?: "")
        put("isRest", isRest); put("crossDay", crossDay)
    }
}

/* ============ 某一天的排班结果 ============ */
data class DayShift(
    val date: String,        // yyyy-MM-dd
    val shiftId: String?,
    val manual: Boolean,     // 是否手动改过（不被重新生成覆盖）
    val note: String?
)

/* ============ 纪念日 ============ */
data class Event(
    val id: String,
    val title: String,
    val date: String,        // yyyy-MM-dd（农历已换算为当年公历）
    val icon: String,
    val color: String,
    val category: String,
    val repeatYearly: Boolean,
    val mode: String,        // count 倒计时 | since 正数日
    val calendar: String,    // solar | lunar
    val lunarMonth: Int,
    val lunarDay: Int,
    val lunarLeap: Boolean,
    val pinned: Boolean,
    val advance: String,     // 提前天数，逗号分隔；空=仅当天
    val photo: String?,
    val remindOnDay: Boolean,
    val remindDaily: Boolean
) {
    companion object {
        fun fromJson(o: JSONObject) = Event(
            id = o.optString("id"),
            title = o.optString("title", "纪念日"),
            date = o.optString("date", ""),
            icon = o.optString("icon", "🎉"),
            color = o.optString("color", "#FF6B6B"),
            category = o.optString("category", "其他"),
            repeatYearly = o.optBoolean("repeatYearly", true),
            mode = o.optString("mode", "count"),
            calendar = o.optString("calendar", "solar"),
            lunarMonth = o.optInt("lunarMonth", 1),
            lunarDay = o.optInt("lunarDay", 1),
            lunarLeap = o.optBoolean("lunarLeap", false),
            pinned = o.optBoolean("pinned", false),
            advance = o.optString("advance", ""),
            photo = o.optString("photo", "").ifBlank { null },
            remindOnDay = o.optBoolean("remindOnDay", true),
            remindDaily = o.optBoolean("remindDaily", false)
        )
    }
    fun toJson() = JSONObject().apply {
        put("id", id); put("title", title); put("date", date); put("icon", icon)
        put("color", color); put("category", category); put("repeatYearly", repeatYearly)
        put("mode", mode); put("calendar", calendar); put("lunarMonth", lunarMonth)
        put("lunarDay", lunarDay); put("lunarLeap", lunarLeap); put("pinned", pinned)
        put("advance", advance); put("photo", photo ?: "")
        put("remindOnDay", remindOnDay); put("remindDaily", remindDaily)
    }
}

/* ============ 排班设置 ============ */
data class ScheduleConf(
    val enabled: Boolean = false,
    val shifts: List<Shift> = defaultShifts(),
    val pattern: List<String> = listOf("白班", "夜班", "休", "休"),
    val startDate: String = "",
    val startIndex: Int = 0,
    val fillTime: Boolean = true,
    val showTime: Boolean = true,
    val showAnn: Boolean = true,
    val overtimeStandardHours: Double = 8.0,   // 标准工时，用于加班统计
    val countRestAsAttendance: Boolean = false // 休息日是否计入出勤
) {
    companion object {
        fun defaultShifts() = listOf(
            Shift("d", "白班", "#4DABF7", "08:00", "20:00", false, false),
            Shift("n", "夜班", "#7048E8", "20:00", "08:00", false, true),
            Shift("r", "休", "#8E8E93", null, null, true, false)
        )
        fun fromJson(o: JSONObject) = ScheduleConf(
            enabled = o.optBoolean("enabled", false),
            shifts = run {
                val a = o.optJSONArray("shifts"); if (a == null || a.length() == 0) defaultShifts()
                else (0 until a.length()).map { Shift.fromJson(a.getJSONObject(it)) }
            },
            pattern = run {
                val a = o.optJSONArray("pattern"); if (a == null || a.length() == 0) listOf("白班", "夜班", "休", "休")
                else (0 until a.length()).map { a.optString(it) }
            },
            startDate = o.optString("startDate", ""),
            startIndex = o.optInt("startIndex", 0),
            fillTime = o.optBoolean("fillTime", true),
            showTime = o.optBoolean("showTime", true),
            showAnn = o.optBoolean("showAnn", true),
            overtimeStandardHours = o.optDouble("overtimeStandardHours", 8.0),
            countRestAsAttendance = o.optBoolean("countRestAsAttendance", false)
        )
    }
    fun toJson() = JSONObject().apply {
        put("enabled", enabled)
        put("shifts", JSONArray().also { a -> shifts.forEach { a.put(it.toJson()) } })
        put("pattern", JSONArray(pattern))
        put("startDate", startDate); put("startIndex", startIndex)
        put("fillTime", fillTime); put("showTime", showTime); put("showAnn", showAnn)
        put("overtimeStandardHours", overtimeStandardHours)
        put("countRestAsAttendance", countRestAsAttendance)
    }
    fun shiftByName(n: String?): Shift? = shifts.firstOrNull { it.name == n }
    fun shiftById(id: String?): Shift? = shifts.firstOrNull { it.id == id }
}

/* ============ 提醒设置 ============ */
data class NotifyConf(
    val master: Boolean = false,
    val annOnDay: Boolean = true,
    val annAdvance: Boolean = false,
    val annAdvanceDays: String = "1,3,7",
    val annDaily: Boolean = false,
    val shiftClock: Boolean = false,
    val shiftAdvance: Boolean = false,
    val shiftAdvanceMin: Int = 30,
    val shiftNotifyOnRest: Boolean = false,
    val remindStartHour: Int = 7,
    val remindEndHour: Int = 22
) {
    companion object {
        fun fromJson(o: JSONObject) = NotifyConf(
            master = o.optBoolean("master", false),
            annOnDay = o.optBoolean("annOnDay", true),
            annAdvance = o.optBoolean("annAdvance", false),
            annAdvanceDays = o.optString("annAdvanceDays", "1,3,7"),
            annDaily = o.optBoolean("annDaily", false),
            shiftClock = o.optBoolean("shiftClock", false),
            shiftAdvance = o.optBoolean("shiftAdvance", false),
            shiftAdvanceMin = o.optInt("shiftAdvanceMin", 30),
            shiftNotifyOnRest = o.optBoolean("shiftNotifyOnRest", false),
            remindStartHour = o.optInt("remindStartHour", 7),
            remindEndHour = o.optInt("remindEndHour", 22)
        )
    }
    fun toJson() = JSONObject().apply {
        put("master", master); put("annOnDay", annOnDay); put("annAdvance", annAdvance)
        put("annAdvanceDays", annAdvanceDays); put("annDaily", annDaily)
        put("shiftClock", shiftClock); put("shiftAdvance", shiftAdvance)
        put("shiftAdvanceMin", shiftAdvanceMin); put("shiftNotifyOnRest", shiftNotifyOnRest)
        put("remindStartHour", remindStartHour); put("remindEndHour", remindEndHour)
    }
}

/* ============ 外观设置 ============ */
data class UiConf(
    val theme: String = "dark",
    val style: String = "normal",   // normal | big | mini
    val scale: Int = 100,
    val adVisible: Boolean = true
) {
    companion object {
        fun fromJson(o: JSONObject) = UiConf(
            theme = o.optString("theme", "dark"),
            style = o.optString("style", "normal"),
            scale = o.optInt("scale", 100),
            adVisible = o.optBoolean("adVisible", true)
        )
    }
    fun toJson() = JSONObject().apply {
        put("theme", theme); put("style", style); put("scale", scale); put("adVisible", adVisible)
    }
}

/* ============ 日期工具 ============ */
object D {
    const val FMT = "yyyy-MM-dd"
    fun cal(y: Int, m: Int, d: Int): Calendar = Calendar.getInstance().apply {
        set(Calendar.YEAR, y); set(Calendar.MONTH, m - 1); set(Calendar.DAY_OF_MONTH, d)
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    fun today(): Calendar = calOf(System.currentTimeMillis())
    fun calOf(ms: Long): Calendar = Calendar.getInstance().apply {
        timeInMillis = ms
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    fun str(c: Calendar): String = String.format(
        "%04d-%02d-%02d",
        c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH)
    )
    fun parse(s: String): Calendar? = try {
        val p = s.split("-"); cal(p[0].toInt(), p[1].toInt(), p[2].toInt())
    } catch (e: Exception) { null }
    fun addDays(c: Calendar, n: Int): Calendar = Calendar.getInstance().apply {
        timeInMillis = c.timeInMillis; add(Calendar.DAY_OF_MONTH, n)
    }
    fun daysBetween(a: Calendar, b: Calendar): Long {
        val ms = b.timeInMillis - a.timeInMillis
        return Math.round(ms / 86400000.0)
    }
    fun ym(s: String): String = s.substring(0, 7)
    fun nowYm(): String = String.format(
        "%04d-%02d", today().get(Calendar.YEAR), today().get(Calendar.MONTH) + 1
    )
    /** 解析 HH:mm 为当天分钟数 */
    fun minutes(hm: String?): Int? = try {
        val p = hm!!.split(":"); p[0].toInt() * 60 + p[1].toInt()
    } catch (e: Exception) { null }
}
