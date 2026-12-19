package com.yuanbao.shiftcal.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yuanbao.shiftcal.data.*
import com.yuanbao.shiftcal.ui.shiftColor
import java.util.Calendar

/* ========== 倒班表页 ========== */
@Composable
fun ScheduleScreen(repo: Repo, onOpenStats: () -> Unit, onOpenShiftMgr: () -> Unit,
                           onOpenSettings: () -> Unit, onNavigate: (String) -> Unit = {}) {
    var conf by remember { mutableStateOf(repo.sched) }
    var table by remember { mutableStateOf(repo.table) }
    val events = remember { mutableStateListOf<Event>().also { it.addAll(repo.events) } }
    var ym by remember { mutableStateOf(D.nowYm()) }
    var adVisible by remember { mutableStateOf(repo.ui.adVisible) }
    var selDate by remember { mutableStateOf<String?>(null) }

    fun refresh() { conf = repo.sched; table = repo.table; events.clear(); events.addAll(repo.events) }
    LaunchedEffect(Unit) {
        refresh()
        while (true) {
            kotlinx.coroutines.delay(1500)
            if (conf != repo.sched || table != repo.table || events.size != repo.events.size) refresh()
        }
    }

    if (!conf.enabled) {
        ModuleDisabled(onOpenSettings); return
    }

    val y = ym.substring(0, 4).toInt(); val m = ym.substring(5, 7).toInt()
    val today = D.today()
    val stat = ScheduleEngine.monthStat(conf, table, events, ym) { ev, yy, mm -> occurrenceKey(ev, yy, mm) }
    val todayShift = ScheduleEngine.shiftOf(conf, table[D.str(today)])
    val todayEvents = events.filter { occurrenceKey(it, today.get(Calendar.YEAR), today.get(Calendar.MONTH) + 1) == D.str(today) }

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            QuickInputBar(repo, onEventAdded = { refresh() }, onShiftChanged = { refresh() },
                onNavigate = onNavigate)
        }
        /* 今日横幅 */
        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("📍 今天", fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
                    Spacer(Modifier.width(8.dp))
                    Text("${today.get(Calendar.MONTH)+1}月${today.get(Calendar.DAY_OF_MONTH)}日",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
                }
                Spacer(Modifier.height(6.dp))
                if (todayShift != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(shiftColor(todayShift.color)))
                        Spacer(Modifier.width(8.dp))
                        Text(todayShift.name, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface)
                        if (todayShift.start != null)
                            Text("  ${todayShift.start}${if (todayShift.end != null) "–${todayShift.end}" else ""}",
                                fontSize = 13.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
                    }
                } else Text("今天没排班", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                if (todayEvents.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text("🎉 今天：" + todayEvents.joinToString("、") { it.title },
                        fontSize = 12.sp, color = Color(0xFFFFD166))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        /* 月份导航 + 操作 */
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { ym = shiftYm(ym, -1) }) { Text("‹", fontSize = 20.sp) }
            Text("$y 年 $m 月", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            IconButton(onClick = { ym = shiftYm(ym, 1) }) { Text("›", fontSize = 20.sp) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = { ScheduleEngine.generate(conf, table, 730).also { repo.table = it; refresh() } },
                modifier = Modifier.weight(1f).height(34.dp), contentPadding = PaddingValues(0.dp)) { Text("⚙ 生成班表", fontSize = 12.sp) }
            OutlinedButton(onClick = onOpenShiftMgr, modifier = Modifier.weight(1f).height(34.dp),
                contentPadding = PaddingValues(0.dp)) { Text("🕒 班次", fontSize = 12.sp) }
            OutlinedButton(onClick = { ym = D.nowYm() }, modifier = Modifier.weight(1f).height(34.dp),
                contentPadding = PaddingValues(0.dp)) { Text("📍 今天", fontSize = 12.sp) }
            OutlinedButton(onClick = onOpenStats, modifier = Modifier.weight(1f).height(34.dp),
                contentPadding = PaddingValues(0.dp)) { Text("📊 统计", fontSize = 12.sp) }
        }
        /* 本月纪念日汇总 */
        val monthEvents = events.mapNotNull { ev ->
            val k = occurrenceKey(ev, y, m) ?: return@mapNotNull null
            k to ev
        }.sortedBy { it.first }
        if (monthEvents.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text("本月纪念日：" + monthEvents.joinToString("  ") { "${it.first.substring(8).toInt()}日${it.second.title}" },
                fontSize = 10.5.sp, color = Color(0xFFFFD166), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(6.dp))
        /* 星期表头 */
        Row(Modifier.fillMaxWidth()) {
            listOf("日","一","二","三","四","五","六").forEach {
                Text(it, fontSize = 10.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                    modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            }
        }
        /* 月历网格 */
        val first = D.cal(y, m, 1)
        val lead = first.get(Calendar.DAY_OF_WEEK) - 1
        val days = first.getActualMaximum(Calendar.DAY_OF_MONTH)
        LazyVerticalGrid(GridCells.Fixed(7), modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 4.dp)) {
            items(lead) { Box(Modifier.aspectRatio(0.8f)) }
            items(days) { i ->
                val d = i + 1
                val key = String.format("%04d-%02d-%02d", y, m, d)
                val sh = ScheduleEngine.shiftOf(conf, table[key])
                val isToday = key == D.str(today)
                val evs = events.filter { occurrenceKey(it, y, m) == key }
                Box(Modifier.aspectRatio(0.8f).padding(2.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(if (isToday) 2.dp else 0.dp, if (isToday) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(8.dp))
                    .background(if (sh != null) shiftColor(sh.color).copy(alpha = if (sh.isRest) 0.18f else 0.32f)
                    else MaterialTheme.colorScheme.surface)
                    .clickable { selDate = key },
                    contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$d", fontSize = 11.sp, fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface)
                        if (sh != null)
                            Text(sh.name, fontSize = 8.5.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                        if (conf.showTime && sh?.start != null)
                            Text(sh.start, fontSize = 7.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f), maxLines = 1)
                        if (conf.showAnn && evs.isNotEmpty())
                            Text("🎉", fontSize = 8.sp)
                    }
                }
            }
        }
        /* 图例 */
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            conf.shifts.take(4).forEach { s ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(shiftColor(s.color)))
                    Spacer(Modifier.width(3.dp))
                    Text(s.name, fontSize = 9.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
                }
            }
        }
        /* 广告位：仅此页内部，可关闭 */
        if (adVisible) {
            AdSlot(onClose = { repo.ui = repo.ui.copy(adVisible = false); adVisible = false })
        } else {
            TextButton(onClick = { repo.ui = repo.ui.copy(adVisible = true); adVisible = true },
                modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("恢复广告位", fontSize = 10.sp)
            }
        }
        Spacer(Modifier.height(4.dp))
    }
    /* 单日改班弹窗 */
    selDate?.let { date ->
        DayEditDialog(date = date, conf = conf, cur = table[date],
            onDismiss = { selDate = null },
            onSave = { shiftId, note ->
                val m = HashMap(table); m[date] = DayShift(date, shiftId, true, note)
                repo.table = m; refresh(); selDate = null
            },
            onClear = { val m = HashMap(table); m.remove(date); repo.table = m; refresh(); selDate = null })
    }
}

@Composable
private fun AdSlot(onClose: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(vertical = 6.dp)
        .clip(RoundedCornerShape(8.dp))
        .border(1.dp, Color(0x33888888), RoundedCornerShape(8.dp))
        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
        .padding(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("广告", fontSize = 9.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f))
                Text("广告位（无开屏·无摇一摇）", fontSize = 11.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
            }
            IconButton(onClick = onClose, modifier = Modifier.size(22.dp)) {
                Text("✕", fontSize = 13.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
private fun ModuleDisabled(onOpenSettings: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        Text("🗓", fontSize = 44.sp)
        Spacer(Modifier.height(10.dp))
        Text("倒班模块未启用", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(6.dp))
        Text("开启后可使用班表、打卡提醒、加班统计与月度出勤汇总", fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f), textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onOpenSettings) { Text("去启用") }
    }
}

@Composable
private fun DayEditDialog(date: String, conf: ScheduleConf, cur: DayShift?,
                          onDismiss: () -> Unit, onSave: (String?, String?) -> Unit, onClear: () -> Unit) {
    var picked by remember { mutableStateOf(cur?.shiftId ?: "") }
    var note by remember { mutableStateOf(cur?.note ?: "") }
    AlertDialog(onDismissRequest = onDismiss,
        title = { Text("改班 · $date") },
        text = {
            Column {
                conf.shifts.forEach { s ->
                    Row(Modifier.fillMaxWidth().clickable { picked = s.id }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(shiftColor(s.color)))
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.name, fontSize = 13.sp)
                            if (s.start != null) Text("${s.start}–${s.end}", fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
                        }
                        RadioButton(selected = picked == s.id, onClick = { picked = s.id })
                    }
                }
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("备注") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(picked.ifBlank { null }, note.ifBlank { null }) }) { Text("保存") } },
        dismissButton = {
            Row {
                TextButton(onClick = onClear) { Text("清除") }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        })
}

fun occurrenceKey(ev: Event, y: Int, m: Int): String? {
    val c = occurrenceIn(ev, y) ?: return null
    return if (c.get(Calendar.MONTH) + 1 == m) D.str(c) else null
}

fun shiftYm(ym: String, delta: Int): String {
    var y = ym.substring(0, 4).toInt(); var m = ym.substring(5, 7).toInt()
    m += delta; while (m > 12) { m -= 12; y++ }; while (m < 1) { m += 12; y-- }
    return String.format("%04d-%02d", y, m)
}
