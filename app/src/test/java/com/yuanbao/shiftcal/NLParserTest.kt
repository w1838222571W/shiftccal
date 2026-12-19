package com.yuanbao.shiftcal

import com.yuanbao.shiftcal.util.NLParser
import org.junit.Assert.*
import org.junit.Test

/* 一句话解析回归测试 */
class NLParserTest {

    private fun p(s: String) = NLParser.parse(s)

    @Test
    fun testAddEventBasic() {
        val r = p("添加纪念日 结婚纪念日 2027年5月20日")
        assertTrue(r is NLParser.Result.AddEvent)
        val d = (r as NLParser.Result.AddEvent).draft
        assertEquals("2027-05-20", d.date)
        assertTrue(d.title.contains("结婚"))
        assertEquals("💍", d.icon)
        assertEquals("纪念", d.category)
    }

    @Test
    fun testAddEventRelative() {
        val r = p("明天是我生日")
        assertTrue(r is NLParser.Result.AddEvent)
        val d = (r as NLParser.Result.AddEvent).draft
        assertEquals("🎂", d.icon)
        assertEquals("生日", d.category)
    }

    @Test
    fun testAddEventRepeatAndAdvance() {
        val r = p("添加妈妈生日 5月12日 每年重复 提前1,3,7天")
        assertTrue(r is NLParser.Result.AddEvent)
        val d = (r as NLParser.Result.AddEvent).draft
        assertTrue(d.repeatYearly)
        assertEquals("1,3,7", d.advance)
    }

    @Test
    fun testAddEventMonthDay() {
        val r = p("记一下 10月1日 国庆节出游")
        assertTrue(r is NLParser.Result.AddEvent)
        val d = (r as NLParser.Result.AddEvent).draft
        assertTrue(d.date.endsWith("10-01"))
        assertEquals("✈️", d.icon)
    }

    @Test
    fun testSetShiftDay() {
        val r = p("明天排白班 8点到20点")
        assertTrue(r is NLParser.Result.SetShift)
        val s = r as NLParser.Result.SetShift
        assertEquals("白班", s.shiftName)
        assertEquals("08:00", s.start)
        assertEquals("20:00", s.end)
    }

    @Test
    fun testSetShiftRest() {
        val r = p("后天休息")
        assertTrue(r is NLParser.Result.SetShift)
        assertEquals("休", (r as NLParser.Result.SetShift).shiftName)
    }

    @Test
    fun testSetShiftNightNoTime() {
        val r = p("大后天上夜班")
        assertTrue(r is NLParser.Result.SetShift)
        val s = r as NLParser.Result.SetShift
        assertEquals("夜班", s.shiftName)
        assertNull(s.start)
    }

    @Test
    fun testGenPattern() {
        val r = p("从下周一开始 白白夜休")
        assertTrue(r is NLParser.Result.GenPattern)
        val g = r as NLParser.Result.GenPattern
        assertEquals(listOf("白班", "白班", "夜班", "休"), g.pattern)
    }

    @Test
    fun testQuery() {
        assertTrue(p("今天我上什么班") is NLParser.Result.Query)
        assertTrue(p("本月加班多少小时") is NLParser.Result.Query)
    }

    @Test
    fun testGarbage() {
        val r = p("asdfgh 乱码")
        assertTrue(r is NLParser.Result.Fail)
    }

    @Test
    fun testLunarFlag() {
        val r = p("农历八月十五 中秋家庭聚餐")
        assertTrue(r is NLParser.Result.AddEvent)
        assertEquals("lunar", (r as NLParser.Result.AddEvent).draft.calendar)
    }
}
