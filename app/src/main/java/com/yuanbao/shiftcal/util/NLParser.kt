package com.yuanbao.shiftcal.util

import com.yuanbao.shiftcal.data.D
import java.util.Calendar
import kotlin.math.roundToInt

/* ============================================================
 *  自然语言一句话指令解析（纯本地，不联网）
 *  支持：
 *   纪念日：帮我添加纪念日 结婚纪念日 明年5月20日 每年重复
 *   排班  ：明天排白班 08:00到20:00 / 后天休息 / 从下周一开始三班倒
 *   查询  ：今天我上什么班 / 本月加班多少小时
 * ============================================================ */
object NLParser {

    /* ---------------- 词条库 ---------------- */
    private val CN_NUM = mapOf(
        '零' to 0, '〇' to 0, '一' to 1, '二' to 2, '两' to 2, '三' to 3, '四' to 4,
        '五' to 5, '六' to 6, '七' to 7, '八' to 8, '九' to 9, '十' to 10,
        '十一' to 11, '十二' to 12, '廿' to 20, '三十' to 30, '卅' to 30
    )

    private val HOLIDAYS = linkedMapOf(
        "情人节" to "02-14", "七夕" to null, "圣诞节" to "12-25", "平安夜" to "12-24",
        "元旦" to "01-01", "跨年" to "01-01", "劳动节" to "05-01", "五一" to "05-01",
        "国庆节" to "10-01", "十一国庆" to "10-01", "建军节" to "08-01",
        "妇女节" to "03-08", "三八" to "03-08", "儿童节" to "06-01", "六一" to "06-01",
        "教师节" to "09-10", "光棍节" to "11-11", "双十一" to "11-11",
        "植树节" to "03-12", "青年节" to "05-04", "党的生日" to "07-01"
    )

    private val ICON_RULES = listOf(
        "生日" to "🎂", "诞辰" to "🎂", "出生" to "👶",
        "结婚" to "💍", "领证" to "💍", "求婚" to "💍", "婚礼" to "💍",
        "恋爱" to "❤️", "在一起" to "❤️", "相识" to "❤️", "纪念日" to "❤️", "周年" to "💍",
        "旅行" to "✈️", "旅游" to "✈️", "出游" to "✈️", "出发" to "✈️", "出差" to "✈️",
        "毕业" to "🎓", "开学" to "🎓", "考试" to "🎓", "考研" to "🎓", "面试" to "🎓",
        "搬家" to "🏠", "买房" to "🏠", "乔迁" to "🏠", "新房" to "🏠",
        "宝宝" to "👶", "满月" to "👶", "孕" to "👶",
        "过年" to "🧧", "春节" to "🧧", "年夜" to "🧧", "新年" to "🎄",
        "圣诞" to "🎄", "情人" to "🌹", "表白" to "🌹",
        "生日会" to "🍰", "聚会" to "🎉", " party" to "🎉",
        "交税" to "💰", "还款" to "💰", "账单" to "💰", "缴费" to "💰", "发工资" to "💰",
        "体检" to "🏥", "手术" to "🏥", "看病" to "🏥",
        "生日快乐" to "🎂", "退休" to "🏆", "比赛" to "🏆", "领奖" to "🏆"
    )

    private val CAT_RULES = listOf(
        "生日" to "生日", "诞辰" to "生日",
        "结婚" to "纪念", "领证" to "纪念", "恋爱" to "纪念", "在一起" to "纪念",
        "相识" to "纪念", "周年" to "纪念", "求婚" to "纪念", "婚礼" to "纪念",
        "旅行" to "旅行", "旅游" to "旅行", "出游" to "旅行", "出差" to "旅行", "出发" to "旅行",
        "家" to "家人", "爸妈" to "家人", "母亲" to "家人", "父亲" to "家人",
        "孩子" to "家人", "宝宝" to "家人", "儿子" to "家人", "女儿" to "家人",
        "考试" to "其他", "面试" to "其他", "体检" to "其他"
    )

    private val WEEK_CN = mapOf(
        "一" to Calendar.MONDAY, "二" to Calendar.TUESDAY, "三" to Calendar.WEDNESDAY,
        "四" to Calendar.THURSDAY, "五" to Calendar.FRIDAY, "六" to Calendar.SATURDAY,
        "日" to Calendar.SUNDAY, "天" to Calendar.SUNDAY, "末" to Calendar.SATURDAY
    )

    /* ---------------- 意图 ---------------- */
    sealed class Result {
        data class AddEvent(val draft: EventDraft, val reply: String) : Result()
        data class SetShift(val date: String, val shiftName: String, val start: String?,
                            val end: String?, val reply: String) : Result()
        data class GenPattern(val startDate: String, val pattern: List<String>,
                              val reply: String) : Result()
        data class Query(val kind: String, val reply: String) : Result()
        data class Fail(val msg: String) : Result()
    }

    data class EventDraft(
        val title: String,
        val date: String,
        val icon: String,
        val category: String,
        val repeatYearly: Boolean,
        val mode: String,
        val advance: String,
        val calendar: String = "solar"
    )

    /* ================= 主入口 ================= */
    fun parse(raw: String): Result {
        val t = raw.trim().replace("\\s+".toRegex(), "")
        if (t.isBlank()) return Result.Fail("说点什么吧，比如：明天排白班")

        // 1. 排班：手动改某天
        parseSetShift(t)?.let { return it }
        // 2. 排班：生成循环班表
        parseGenPattern(t)?.let { return it }
        // 3. 查询
        parseQuery(t)?.let { return it }
        // 4. 纪念日（兜底，最宽松）
        parseAddEvent(t)?.let { return it }

        return Result.Fail("没听懂 🤔 可以试试：\n" +
            "· 添加纪念日 妈妈生日 5月12日 每年\n" +
            "· 明天排白班 8点到20点\n" +
            "· 后天休息\n" +
            "· 从下周一开始 白白夜休\n" +
            "· 今天我上什么班")
    }

    /* ================= 排班：某天上某班 ================= */
    private fun parseSetShift(t: String): Result? {
        val setVerb = Regex("(排|上|值|改成|设为|调成|换班为|调班|安排)")
        val hasShiftWord = Regex("(白班|夜班|中班|早班|晚班|休息|休班|放假|调休|休|班)").containsMatchIn(t)
        if (!setVerb.containsMatchIn(t) && !hasShiftWord) return null

        val date = parseDate(t) ?: return null
        val isRest = Regex("(休息|休班|放假|调休|不上班|轮休|休)$").containsMatchIn(t) ||
                Regex("排休|安排休息|明天休|今天休|后天休").containsMatchIn(t)

        val shiftName = when {
            isRest -> "休"
            Regex("白班|白").containsMatchIn(t) -> "白班"
            Regex("夜班|夜").containsMatchIn(t) -> "夜班"
            Regex("中班|中").containsMatchIn(t) -> "中班"
            Regex("早班|早").containsMatchIn(t) -> "早班"
            Regex("晚班|晚").containsMatchIn(t) -> "晚班"
            else -> null
        } ?: return null

        val (s, e) = parseTimeRange(t)
        val dateCn = prettyDate(date)
        return Result.SetShift(date, shiftName, s, e,
            if (isRest) "已把 $dateCn 设为【休息】"
            else if (s != null) "已把 $dateCn 排为【$shiftName $s–$e】"
            else "已把 $dateCn 排为【$shiftName】（未填时段）")
    }

    /* ================= 排班：循环班制 ================= */
    private fun parseGenPattern(t: String): Result? {
        if (!Regex("(开始|起|生成|排班|排|循环|轮班|倒班)").containsMatchIn(t)) return null
        val pm = Regex("(?:按|用|模式|班制|顺序|规律)?[:：]?([白夜中早晚休班]{2,12})").find(t) ?: return null
        val seq = pm.groupValues[1]
        if (seq.length < 2) return null
        if (!Regex("[白夜中早晚休]").containsMatchIn(seq)) return null
        // 排除把“白班”当序列的误判（长度>=2 才有意义）
        val pattern = seq.map { ch ->
            when (ch) {
                '白' -> "白班"; '夜' -> "夜班"; '中' -> "中班"
                '早' -> "早班"; '晚' -> "晚班"; '休' -> "休"
                else -> "白班"
            }
        }
        val startDate = parseDate(t) ?: D.str(D.today())
        return Result.GenPattern(startDate, pattern,
            "已按 ${pattern.joinToString("→")} 从 ${prettyDate(startDate)} 开始生成班表")
    }

    /* ================= 查询 ================= */
    private fun parseQuery(t: String): Result? {
        if (Regex("(上什么班|什么班|班表|排班表|今天班|明天班|几天班)").containsMatchIn(t))
            return Result.Query("shift", "在「倒班表」页查看今天的班次～")
        if (Regex("(加班|工时|出勤|上班几天|休息几天|统计)").containsMatchIn(t))
            return Result.Query("stats", "点「倒班表」页的 📊 统计，看加班与出勤汇总")
        if (Regex("(纪念日|倒计时|还有几天|多少天)").containsMatchIn(t))
            return Result.Query("event", "在「纪念日」页左右滑动查看～")
        return null
    }

    /* ================= 纪念日 ================= */
    private fun parseAddEvent(t: String): Result? {
        // 必须有日期线索或明确添加动词
        val addVerb = Regex("(添加|新增|加|建|记|创建|设置|提醒我|记得)").containsMatchIn(t)
        val date = parseDate(t) ?: if (addVerb) null else return null
        if (date == null && !addVerb) return null

        val title = extractTitle(t, date)
        if (title.isBlank()) return null

        val repeat = Regex("(每年|年年|每年重复|重复|周年|农历|阴历)").containsMatchIn(t)
        val isLunar = Regex("(农历|阴历)").containsMatchIn(t)
        val mode = if (Regex("(已经|第几天|正数|在一起|认识|恋爱)\\d*天?了?").containsMatchIn(t) && !addVerb) "since"
        else if (Regex("正数|已经|在一起多少天|第").containsMatchIn(t)) "since" else "count"

        val adv = Regex("提前(\\d+(?:[,，]\\d+)*)天?").find(t)?.groupValues?.get(1)
            ?: Regex("(\\d+(?:[,，]\\d+)*)天前提").find(t)?.groupValues?.get(1)

        val icon = ICON_RULES.firstOrNull { t.contains(it.first) }?.second ?: "🎉"
        val cat = CAT_RULES.firstOrNull { t.contains(it.first) }?.second ?: "其他"

        val sb = StringBuilder("已添加「$title」· ${prettyDate(date)}")
        if (isLunar) sb.append("（农历）")
        if (repeat) sb.append(" · 每年重复")
        if (!adv.isNullOrBlank()) sb.append(" · 提前${adv}天提醒")
        return Result.AddEvent(
            EventDraft(title, date ?: D.str(D.today()), icon, cat, repeat, mode,
                adv ?: "", if (isLunar) "lunar" else "solar"),
            sb.toString())
    }

    private fun extractTitle(t: String, date: String?): String {
        var s = t
        // 去掉动词
        s = s.replace(Regex("^(帮我|请|麻烦)?"), "")
            .replace(Regex("(帮我|给我|为我)?"), "")
        s = s.replace(Regex("(添加|新增|创建|设置|建立|记一下|记住|提醒我|记得|安排)"), "")
            .replace(Regex("(一个|一条|个)?(纪念日|倒计时|重要日子|日子|事项|提醒|日程)?"), "")
        // 去掉日期表达
        s = s.replace(Regex("\\d{4}年?\\d{1,2}月\\d{1,2}日?"), "")
            .replace(Regex("\\d{1,2}月\\d{1,2}[日号]?"), "")
            .replace(Regex("[今明后大前]天|后天|昨天|前天|今天|明天"), "")
            .replace(Regex("(农历|阴历)?[一二三四五六七八九十]{1,3}月[一二三四五六七八九十廿卅]{1,3}[日号]?"), "")
            .replace(Regex("(星期|周|礼拜)[一二三四五六日天末]"), "")
            .replace(Regex("(下|这|本|上)?(周|星期|礼拜)(一|二|三|四|五|六|日|天|末)?"), "")
            .replace(Regex("(今年|明年|后年|去年|本月|这个月|下个月|上月)"), "")
            .replace(Regex("(每年|年年|每年重复|重复|农历|阴历|公历)"), "")
            .replace(Regex("提前\\d+(?:[,，]\\d+)*天?(提醒)?"), "")
            .replace(Regex("\\d+(?:[,，]\\d+)*天前提(醒)?"), "")
            .replace(Regex("(正数|倒数|已\\d*天|第\\d*天)"), "")
            .replace(Regex("提前[\\d,，]+天?(提醒)?"), "")
            .replace(Regex("[\\d,，]+天前提(醒)?"), "")
            .replace(Regex("^是我|^是我的|^是"), "")
        // 节日名保留
        val hol = HOLIDAYS.keys.firstOrNull { t.contains(it) }
        s = s.trim().replace(Regex("^[的了是一个在给]+"), "")
            .replace(Regex("[，。、：:；;,.!！？?\\-—～~()（）\\[\\]【】]+"), "")
        if (s.isBlank() && hol != null) return hol
        return s.take(20)
    }

    /* ================= 日期解析 ================= */
    private fun parseDate(t: String): String? {
        val now = D.today()
        val y = now.get(Calendar.YEAR)

        // 相对天：大后天/后天/明天/今天/昨天/前天
        Regex("(大后天|后天|明天|今天|昨日|昨天|前天)").find(t)?.let {
            val d = when (it.groupValues[1]) {
                "大后天" -> 3; "后天" -> 2; "明天" -> 1
                "今天" -> 0; "昨日" -> 1 - 2; "昨天" -> -1; "前天" -> -2
                else -> 0
            }
            return D.str(D.addDays(now, d))
        }
        // N天后 / N天前
        Regex("(\\d+|[一二两三四五六七八九十]+)天(后|前)").find(t)?.let {
            val n = cn(it.groupValues[1]) ?: return@let
            return D.str(D.addDays(now, if (it.groupValues[2] == "后") n else -n))
        }
        // 下周X / 这周X / 周X
        Regex("(下|下个|这|本|这周|本周)?(周|星期|礼拜)([一二三四五六日天末])").find(t)?.let {
            val target = WEEK_CN[it.groupValues[3]] ?: return@let
            val cur = now.get(Calendar.DAY_OF_WEEK)
            var diff = target - cur
            if (it.groupValues[1].startsWith("下")) diff += 7
            if (diff <= 0 && it.groupValues[1].isBlank()) diff += 7
            return D.str(D.addDays(now, diff))
        }
        // 节日
        for ((k, v) in HOLIDAYS) {
            if (t.contains(k) && v != null) {
                val p = v.split("-")
                var yy = y
                val c = D.cal(yy, p[0].toInt(), p[1].toInt())
                if (t.contains("明年")) yy = y + 1
                if (t.contains("后年")) yy = y + 2
                if (D.daysBetween(now, D.cal(yy, p[0].toInt(), p[1].toInt())) < 0 && !t.contains("去年")) yy++
                return D.str(D.cal(yy, p[0].toInt(), p[1].toInt()))
            }
        }
        // yyyy年M月d日 / M月d日
        Regex("(\\d{4})年(\\d{1,2})月(\\d{1,2})[日号]?").find(t)?.let {
            return D.str(D.cal(it.groupValues[1].toInt(), it.groupValues[2].toInt(), it.groupValues[3].toInt()))
        }
        Regex("(\\d{1,2})月(\\d{1,2})[日号]?").find(t)?.let {
            var yy = y
            if (t.contains("明年")) yy = y + 1
            if (t.contains("后年")) yy = y + 2
            val c = D.cal(yy, it.groupValues[1].toInt(), it.groupValues[2].toInt())
            if (t.contains("去年")) return D.str(D.cal(y - 1, it.groupValues[1].toInt(), it.groupValues[2].toInt()))
            if (D.daysBetween(now, c) < 0 && !t.contains("今年")) yy++
            return D.str(D.cal(yy, it.groupValues[1].toInt(), it.groupValues[2].toInt()))
        }
        // 农历 X月X日（取公历近似，不做换算）
        Regex("(?:农历|阴历)([一二三四五六七八九十]{1,3})月([一二三四五六七八九十廿卅]{1,3})[日号]?").find(t)?.let {
            val m = cn(it.groupValues[1]) ?: return@let
            val d = cn(it.groupValues[2]) ?: return@let
            var yy = y
            if (t.contains("明年")) yy = y + 1
            return D.str(D.cal(yy, m.coerceIn(1, 12), d.coerceIn(1, 31)))
        }
        // 纯 MM-DD
        Regex("(\\d{1,2})[-/.](\\d{1,2})").find(t)?.let {
            var yy = y
            if (t.contains("明年")) yy = y + 1
            val c = D.cal(yy, it.groupValues[1].toInt(), it.groupValues[2].toInt())
            if (D.daysBetween(now, c) < 0) yy++
            return D.str(D.cal(yy, it.groupValues[1].toInt(), it.groupValues[2].toInt()))
        }
        return null
    }

    private fun parseTimeRange(t: String): Pair<String?, String?> {
        // 8点到20点 / 08:00-20:00 / 早8晚8
        Regex("(\\d{1,2})[:：]?(\\d{2})?\\s*(?:点|时|:|：)?\\s*(?:到|至|–|-|~|～)\\s*(\\d{1,2})[:：]?(\\d{2})?\\s*(?:点|时)?")
            .find(t)?.let {
                val s = it.groupValues[1].toIntOrNull() ?: return@let
                val sm = it.groupValues[2].ifBlank { "00" }
                val e = it.groupValues[3].toIntOrNull() ?: return@let
                val em = it.groupValues[4].ifBlank { "00" }
                return String.format("%02d:%02d", s, sm.toIntOrNull() ?: 0) to
                        String.format("%02d:%02d", e, em.toIntOrNull() ?: 0)
            }
        // 早8晚8
        Regex("(早|上午|早上)(\\d{1,2})点?(?:到|至|-)?(晚|下午|晚上)?(\\d{1,2})?点?").find(t)?.let {
            val s = it.groupValues[2].toIntOrNull() ?: return@let
            val e = it.groupValues[4].toIntOrNull()
            return String.format("%02d:00", s) to e?.let { String.format("%02d:00", it) }
        }
        return null to null
    }

    private fun cn(s: String): Int? {
        if (s.toIntOrNull() != null) return s.toInt()
        if (s == "两") return 2
        if (s == "半") return null
        if (s.length == 1) return CN_NUM[s[0]]
        if (s.startsWith("十")) return 10 + (CN_NUM[s.getOrNull(1)] ?: 0)
        if (s.contains("十")) {
            val p = s.split("十")
            val a = CN_NUM[p[0].firstOrNull() ?: return null] ?: return null
            val b = if (p.size > 1 && p[1].isNotBlank()) CN_NUM[p[1].firstOrNull()] ?: 0 else 0
            return a * 10 + b
        }
        return CN_NUM[s.firstOrNull() ?: return null]
    }

    private fun prettyDate(s: String): String {
        val c = D.parse(s) ?: return s
        val w = arrayOf("", "日", "一", "二", "三", "四", "五", "六")
        return String.format("%d月%d日(周%s)", c.get(Calendar.MONTH) + 1,
            c.get(Calendar.DAY_OF_MONTH), w[c.get(Calendar.DAY_OF_WEEK)])
    }

    private fun hoursText(h: Double): String {
        val v = (h * 10).roundToInt() / 10.0
        return if (v == v.toLong().toDouble()) v.toLong().toString() else v.toString()
    }
}
