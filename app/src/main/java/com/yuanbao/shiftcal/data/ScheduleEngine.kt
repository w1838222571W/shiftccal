package com.yuanbao.shiftcal.data

import java.util.Calendar

/* ============================================================
 * 班表生成引擎 + 出勤/加班统计
 * ============================================================ */
object ScheduleEngine {

    /** 生成从 startDate 起 maxDays 天的班表；手动改过的日期不覆盖（除非 overwriteManual） */
    fun generate(
        conf: ScheduleConf,
        existing: Map<String, DayShift>,
        maxDays: Int = 730,
        overwriteManual: Boolean = false
    ): Map<String, DayShift> {
        val out = LinkedHashMap<String, DayShift>(existing)
        val start = D.parse(conf.startDate) ?: return out
        if (conf.pattern.isEmpty()) return out
        for (i in 0 until maxDays) {
            val d = D.addDays(start, i)
            val key = D.str(d)
            val old = out[key]
            if (old != null && old.manual && !overwriteManual) continue
            val idx = (conf.startIndex + i) % conf.pattern.size
            val name = conf.pattern[(idx + conf.pattern.size) % conf.pattern.size]
            val shift = conf.shiftByName(name)
            out[key] = DayShift(
                date = key,
                shiftId = shift?.id ?: (if (conf.shiftById(name) != null) name else null),
                manual = false,
                note = old?.note
            )
        }
        return out
    }

    fun shiftOf(conf: ScheduleConf, ds: DayShift?): Shift? {
        if (ds == null) return null
        return conf.shiftById(ds.shiftId) ?: conf.shiftByName(ds.shiftId)
    }

    fun isRest(conf: ScheduleConf, ds: DayShift?): Boolean {
        val s = shiftOf(conf, ds)
        return s == null || s.isRest
    }

    /** 单个班次时长（小时）；跨零点按 24-(start-end) 计算；无时段返回 0 */
    fun hoursOf(s: Shift): Double {
        val a = D.minutes(s.start) ?: return 0.0
        val b = D.minutes(s.end) ?: return 0.0
        return if (s.crossDay || b <= a) (24 * 60 - (a - b)) / 60.0 else (b - a) / 60.0
    }

    /* ==================== 月度汇总 ==================== */

    data class DayStat(
        val date: String,
        val day: Int,
        val shift: Shift?,
        val hours: Double,
        val overtime: Double,
        val isRest: Boolean,
        val isWork: Boolean,
        val note: String?,
        val events: List<Event>
    )

    data class MonthStat(
        val ym: String,
        val year: Int,
        val month: Int,
        val days: List<DayStat>,
        val standardHours: Double,
        val workDays: Int,
        val restDays: Int,
        val noShiftDays: Int,
        val totalHours: Double,
        val totalOvertime: Double,
        val attendanceDays: Int,
        val attendanceRate: Double,
        val byShift: List<Pair<String, Int>>,
        val overtimeDays: Int,
        val maxOvertimeDay: DayStat?,
        val eventDays: Int
    )

    fun monthStat(
        conf: ScheduleConf,
        table: Map<String, DayShift>,
        events: List<Event>,
        ym: String,
        eventResolver: (Event, Int, Int) -> String?
    ): MonthStat {
        val y = ym.substring(0, 4).toInt()
        val m = ym.substring(5, 7).toInt()
        val daysInMonth = D.cal(y, m, 1).getActualMaximum(Calendar.DAY_OF_MONTH)
        val std = conf.overtimeStandardHours
        val list = ArrayList<DayStat>(daysInMonth)
        val shiftCount = LinkedHashMap<String, Int>()
        var workDays = 0; var restDays = 0; var noShift = 0
        var totalH = 0.0; var totalOt = 0.0; var attDays = 0
        var otDays = 0; var evDays = 0

        for (d in 1..daysInMonth) {
            val key = String.format("%04d-%02d-%02d", y, m, d)
            val ds = table[key]
            val sh = shiftOf(conf, ds)
            val evs = events.filter { e ->
                val s = eventResolver(e, y, m) ?: return@filter false
                s == key
            }
            if (evs.isNotEmpty()) evDays++
            if (sh == null) {
                noShift++
                list.add(DayStat(key, d, null, 0.0, 0.0, true, false, ds?.note, evs))
                continue
            }
            val h = hoursOf(sh)
            val isRest = sh.isRest
            val ot = if (isRest) 0.0 else Math.max(0.0, h - std)
            if (isRest) restDays else workDays++
            totalH += h; totalOt += ot
            if (!isRest) {
                shiftCount[sh.name] = (shiftCount[sh.name] ?: 0) + 1
                attDays++
            } else if (conf.countRestAsAttendance) attDays++
            if (ot > 0.0) otDays++
            list.add(DayStat(key, d, sh, h, ot, isRest, !isRest, ds?.note, evs))
        }
        var mx: DayStat? = null
        for (s in list) if (s.overtime > (mx?.overtime ?: 0.0)) mx = s
        val schedulable = workDays + restDays
        val rate = if (conf.countRestAsAttendance && schedulable > 0)
            attDays * 100.0 / schedulable
        else if (workDays > 0) attDays * 100.0 / workDays else 0.0
        return MonthStat(
            ym = ym, year = y, month = m, days = list, standardHours = std,
            workDays = workDays, restDays = restDays, noShiftDays = noShift,
            totalHours = round1(totalH), totalOvertime = round1(totalOt),
            attendanceDays = attDays, attendanceRate = round1(rate),
            byShift = shiftCount.toList().sortedByDescending { it.second },
            overtimeDays = otDays, maxOvertimeDay = mx, eventDays = evDays
        )
    }

    /** 多个月累计：用于“今年至今”统计 */
    fun rangeStat(
        conf: ScheduleConf, table: Map<String, DayShift>, events: List<Event>,
        ymFrom: String, ymTo: String,
        eventResolver: (Event, Int, Int) -> String?
    ): Triple<Double, Double, Int> { // totalHours, totalOvertime, workDays
        var h = 0.0; var ot = 0.0; var wd = 0
        var y = ymFrom.substring(0, 4).toInt(); var m = ymFrom.substring(5, 7).toInt()
        val ey = ymTo.substring(0, 4).toInt(); val em = ymTo.substring(5, 7).toInt()
        while (y < ey || (y == ey && m <= em)) {
            val s = monthStat(conf, table, events, String.format("%04d-%02d", y, m), eventResolver)
            h += s.totalHours; ot += s.totalOvertime; wd += s.workDays
            m++; if (m > 12) { m = 1; y++ }
        }
        return Triple(round1(h), round1(ot), wd)
    }

    private fun round1(v: Double): Double = Math.round(v * 10.0) / 10.0
}
