package com.yuanbao.shiftcal.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yuanbao.shiftcal.data.D
import com.yuanbao.shiftcal.data.Event
import com.yuanbao.shiftcal.data.Repo
import com.yuanbao.shiftcal.data.ScheduleConf
import com.yuanbao.shiftcal.util.NLParser
import java.util.UUID

/* ========== 一句话快捷输入条 ==========
 * 展开后输入自然语言，本地解析后直接执行
 */
@Composable
fun QuickInputBar(repo: Repo, modifier: Modifier = Modifier,
                  onEventAdded: () -> Unit = {}, onShiftChanged: () -> Unit = {},
                  onNavigate: (String) -> Unit = {}) {
    var expanded by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<String?>(null) }
    var ok by remember { mutableStateOf(true) }

    Column(modifier) {
        if (!expanded) {
            Button(
                onClick = { expanded = true },
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) { Text("✨ 一句话添加", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        } else {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextField(
                            value = text,
                            onValueChange = { text = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("如：明天排白班 8点到20点", fontSize = 12.sp) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent
                            )
                        )
                        TextButton(onClick = {
                            if (text.isNotBlank()) {
                                val r = NLParser.parse(text)
                                val m = execute(repo, r, onEventAdded, onShiftChanged, onNavigate)
                                msg = m; ok = r !is NLParser.Result.Fail
                                if (ok) text = ""
                            }
                        }) { Text("确定", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                        TextButton(onClick = { expanded = false; text = ""; msg = null }) {
                            Text("收起", fontSize = 12.sp)
                        }
                    }
                    if (msg != null)
                        Text(msg!!, fontSize = 11.sp, color = if (ok) Color(0xFF51CF66) else Color(0xFFFF8FA3),
                            modifier = Modifier.padding(start = 6.dp, bottom = 4.dp))
                    Text("支持：添加纪念日 / 排班 / 查询", fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                        modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }
}

/* 把解析结果真正落库 */
private fun execute(repo: Repo, r: NLParser.Result,
                    onEventAdded: () -> Unit, onShiftChanged: () -> Unit,
                    onNavigate: (String) -> Unit): String = when (r) {

    is NLParser.Result.AddEvent -> {
        val d = r.draft
        val ev = Event(
            id = UUID.randomUUID().toString(),
            title = d.title, date = d.date, icon = d.icon, color = "#FF6B6B",
            category = d.category, repeatYearly = d.repeatYearly, mode = d.mode,
            calendar = d.calendar,
            lunarMonth = D.parse(d.date)?.get(java.util.Calendar.MONTH)?.plus(1) ?: 1,
            lunarDay = D.parse(d.date)?.get(java.util.Calendar.DAY_OF_MONTH) ?: 1,
            lunarLeap = false, pinned = false, advance = d.advance, photo = null,
            remindOnDay = true, remindDaily = false
        )
        repo.events = repo.events + ev
        onEventAdded()
        r.reply
    }

    is NLParser.Result.SetShift -> {
        if (!repo.sched.enabled) {
            repo.sched = repo.sched.copy(enabled = true)
        }
        val shifts = repo.sched.shifts
        val sid = if (r.shiftName == "休")
            shifts.firstOrNull { it.isRest }?.id ?: "rest"
        else
            shifts.firstOrNull { it.name == r.shiftName }?.id
                ?: run {  // 没有这个班次就自动建一个
                    val ns = shifts + com.yuanbao.shiftcal.data.Shift(
                        id = UUID.randomUUID().toString(), name = r.shiftName,
                        color = "#6C7BFF", start = r.start, end = r.end,
                        isRest = false, crossDay = isCross(r.start, r.end))
                    repo.sched = repo.sched.copy(shifts = ns, enabled = true)
                    ns.last().id
                }
        val t = repo.table.toMutableMap()
        t[r.date] = com.yuanbao.shiftcal.data.DayShift(r.date, sid, true, null)
        repo.table = t
        onShiftChanged()
        r.reply
    }

    is NLParser.Result.GenPattern -> {
        val sc = repo.sched
        // 保证 pattern 里的班名都有对应班次
        val have = sc.shifts.map { it.name }.toSet()
        val miss = r.pattern.filter { it != "休" && it !in have }
        val more = miss.mapIndexed { i, n ->
            com.yuanbao.shiftcal.data.Shift(UUID.randomUUID().toString(), n,
                PickColor[i % PickColor.size], null, null, false, false)
        }
        repo.sched = sc.copy(
            enabled = true,
            shifts = sc.shifts + more,
            pattern = r.pattern,
            startDate = r.startDate,
            startIndex = 0
        )
        repo.table = com.yuanbao.shiftcal.data.ScheduleEngine.generate(
            repo.sched, repo.table, 365, false)
        onShiftChanged()
        r.reply
    }

    is NLParser.Result.Query -> { onNavigate(r.kind); r.reply }
    is NLParser.Result.Fail -> r.msg
}

private val PickColor = listOf("#4DABF7", "#7048E8", "#51CF66", "#FFA94D", "#FF6B6B", "#20C997")

private fun isCross(s: String?, e: String?): Boolean {
    val a = D.minutes(s) ?: return false
    val b = D.minutes(e) ?: return false
    return b <= a
}
