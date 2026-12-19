package com.yuanbao.shiftcal.util

import java.util.Calendar

/** 精简农历换算（1900-2100），用于农历生日/纪念日 */
object Lunar {
    private val INFO = intArrayOf(
        0x04bd8,0x04ae0,0x0a570,0x054d5,0x0d260,0x0d950,0x16554,0x056a0,0x09ad0,0x055d2,
        0x04ae0,0x0a5b6,0x0a4d0,0x0d250,0x1d255,0x0b540,0x0d6a0,0x0ada2,0x095b0,0x14977,
        0x04970,0x0a4b0,0x0b4b5,0x06a50,0x06d40,0x1ab54,0x02b60,0x09570,0x052f2,0x04970,
        0x06566,0x0d4a0,0x0ea50,0x06e95,0x05ad0,0x02b60,0x186e3,0x092e0,0x1c8d7,0x0c950,
        0x0d4a0,0x1d8a6,0x0b550,0x056a0,0x1a5b4,0x025d0,0x092d0,0x0d2b2,0x0a950,0x0b557,
        0x06ca0,0x0b550,0x15355,0x04da0,0x0a5b0,0x14573,0x052b0,0x0a9a8,0x0e950,0x06aa0,
        0x0aea6,0x0ab50,0x04b60,0x0aae4,0x0a570,0x05260,0x0f263,0x0d950,0x05b57,0x056a0,
        0x096d0,0x04dd5,0x04ad0,0x0a4d0,0x0d4d4,0x0d250,0x0d558,0x0b540,0x0b6a0,0x195a6,
        0x095b0,0x049b0,0x0a974,0x0a4b0,0x0b27a,0x06a50,0x06d40,0x0af46,0x0ab60,0x09570,
        0x04af5,0x04970,0x064b0,0x074a3,0x0ea50,0x06b58,0x055c0,0x0ab60,0x096d5,0x092e0,
        0x0c960,0x0d954,0x0d4a0,0x0da50,0x07552,0x056a0,0x0abb7,0x025d0,0x092d0,0x0cab5,
        0x0a950,0x0b4a0,0x0baa4,0x0ad50,0x055d9,0x04ba0,0x0a5b0,0x15176,0x052b0,0x0a930,
        0x07954,0x06aa0,0x0ad50,0x05b52,0x04b60,0x0a6e6,0x0a4e0,0x0d260,0x0ea65,0x0d530,
        0x05aa0,0x076a3,0x096d0,0x04afb,0x04ad0,0x0a4d0,0x1d0b6,0x0d250,0x0d520,0x0dd45,
        0x0b5a0,0x056d0,0x055b2,0x049b0,0x0a577,0x0a4b0,0x0aa50,0x1b255,0x06d20,0x0ada0
    )
    private val GAN = "甲乙丙丁戊己庚辛壬癸".toCharArray()
    private val ZHI = "子丑寅卯辰巳午未申酉戌亥".toCharArray()
    private val ANIMALS = "鼠牛虎兔龙蛇马羊猴鸡狗猪".toCharArray()
    private val LM = arrayOf("正","二","三","四","五","六","七","八","九","十","冬","腊")
    private val LD = arrayOf("初一","初二","初三","初四","初五","初六","初七","初八","初九","初十",
        "十一","十二","十三","十四","十五","十六","十七","十八","十九","二十",
        "廿一","廿二","廿三","廿四","廿五","廿六","廿七","廿八","廿九","三十")

    private fun leapMonth(y: Int): Int = INFO[y - 1900] and 0xf
    private fun leapDays(y: Int): Int =
        if (leapMonth(y) == 0) 0 else if (INFO[y - 1900] and 0x10000 != 0) 30 else 29
    private fun monthDays(y: Int, m: Int): Int =
        if (INFO[y - 1900] and (0x10000 shr m) != 0) 30 else 29
    fun yearDays(y: Int): Int {
        var s = 348
        for (i in 8 downTo 1) s += if (INFO[y - 1900] and (0x10000 shr i) != 0) 1 else 0
        return s + leapDays(y)
    }
    private fun baseDays(): Int {
        var s = 0
        for (i in 1900..1899) s += yearDays(i)
        return s
    }
    /** 公历转农历，返回 [y, m, day, isLeap] */
    fun solar2lunar(c: Calendar): IntArray {
        var offset = daysBetween(
            Calendar.getInstance().apply {
                set(1900, 0, 31, 0, 0, 0); set(Calendar.MILLISECOND, 0)
            }, c)
        var y = 1900
        while (y < 2101 && offset > 0) {
            val d = yearDays(y); offset -= d; y++
        }
        if (offset < 0) { offset += yearDays(--y) }
        val leap = leapMonth(y)
        var isLeap = false
        var m = 1
        while (m < 13 && offset >= 0) {
            if (leap in 1..12 && m == leap + 1 && !isLeap) { m--; isLeap = true; continue }
            val d = if (isLeap) leapDays(y) else monthDays(y, m)
            if (isLeap && d == 0) break
            offset -= d; m++; if (isLeap) isLeap = false
        }
        if (offset == 0 && leap in 1..12 && m == leap + 1) { isLeap = !isLeap }
        if (offset < 0) { offset += if (isLeap) leapDays(y) else monthDays(y, m); m-- } else offset++
        return intArrayOf(y, m, offset, if (isLeap) 1 else 0)
    }
    /** 农历某年某月某日 -> 该农历年正月初一的公历偏移天数 */
    fun lunar2solarOffset(y: Int, m: Int, d: Int, leap: Boolean): Int? {
        var off = 0
        val leapM = leapMonth(y)
        for (mm in 1 until m) off += monthDays(y, mm)
        if (leap && leapM == m) off += monthDays(y, m)
        if (leapM in 1..12 && m > leapM && !leap) off += leapDays(y)
        off += (d - 1)
        return off
    }
    /** 农历生日在指定公历年的公历日期 */
    fun lunarToSolar(ly: Int, lm: Int, ld: Int, leap: Boolean): Calendar? {
        val off = lunar2solarOffset(ly, lm, ld, leap) ?: return null
        val base = Calendar.getInstance().apply {
            set(ly, 0, 1, 0, 0, 0); set(Calendar.MILLISECOND, 0)
        }
        val firstNewMoon = solar2lunar(base)
        val newYearDay = Calendar.getInstance().apply {
            timeInMillis = base.timeInMillis
            add(Calendar.DAY_OF_MONTH, -(firstNewMoon[2] - 1))
        }
        return Calendar.getInstance().apply {
            timeInMillis = newYearDay.timeInMillis
            add(Calendar.DAY_OF_MONTH, off)
        }
    }
    fun text(c: Calendar): String {
        val l = solar2lunar(c)
        return if (l[2] == 1) "农历${LM[l[1] - 1]}月" else "农历${LD[l[2] - 1]}"
    }
    fun fullText(c: Calendar): String {
        val l = solar2lunar(c)
        val p = if (l[3] == 1) "闰" else ""
        return "${p}${LM[l[1]-1]}月${LD[l[2]-1]}"
    }
    fun ganZhiYear(c: Calendar): String {
        val y = c.get(Calendar.YEAR)
        return "${GAN[(y - 4) % 10]}${ZHI[(y - 4) % 12]}"
    }
    fun animal(c: Calendar): String {
        val y = c.get(Calendar.YEAR); return "${ANIMALS[(y - 4) % 12]}"
    }
    fun jieQi(c: Calendar): String {
        val term = doubleArrayOf(0.0,15.72,30.09,45.08,60.69,77.22,93.88,110.44,126.85,143.03,158.99,174.78,189.93,204.5,218.24,231.11,243.18,254.53,265.2,275.23,284.67,293.55,301.92,309.78,317.19,324.1,330.49,336.36,341.66,346.37,350.42,353.77,356.37,358.21,359.27,359.54)
        val y = c.get(Calendar.YEAR); val d = c.get(Calendar.DAY_OF_YEAR)
        val termAt = { n: Int ->
            val jul = 1721058.5 + (y - 1) * 365.25
            val dd = jul + term[n]
            dd
        }
        for (i in 0..23) {
            val t = termAt(i * 2 + 1 + 1).toLong()
            val cal = Calendar.getInstance().apply { timeInMillis = (t - 1721425L) * 86400000L }
            if (cal.get(Calendar.YEAR) == y && cal.get(Calendar.DAY_OF_YEAR) == d) return solarTermName(i)
        }
        return ""
    }
    private fun solarTermName(i: Int): String = arrayOf("小寒","立春","惊蛰","清明","立夏","芒种","小暑","立秋","白露","寒露","立冬","大雪","冬至","小寒")[i % 12]
    private fun daysBetween(a: Calendar, b: Calendar): Int {
        val ms = b.timeInMillis - a.timeInMillis
        return Math.round(ms / 86400000.0).toInt()
    }
}
