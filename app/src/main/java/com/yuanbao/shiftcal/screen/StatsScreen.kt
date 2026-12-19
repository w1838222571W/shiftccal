package com.yuanbao.shiftcal.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yuanbao.shiftcal.data.D
import com.yuanbao.shiftcal.data.Repo
import com.yuanbao.shiftcal.data.ScheduleEngine
import com.yuanbao.shiftcal.ui.shiftColor

/* ========== 统计页：加班统计 + 月度出勤汇总 ========== */
@Composable
fun StatsScreen(repo: Repo, onBack: () -> Unit) {
    val conf = remember { repo.sched }
    val table = remember { repo.table }
    val events = remember { repo.events }
    var ym by remember { mutableStateOf(D.nowYm()) }
    val stat = ScheduleEngine.monthStat(conf, table, events, ym) { ev, y, m -> occurrenceKey(ev, y, m) }
    val y = ym.substring(0, 4).toInt(); val m = ym.substring(5, 7).toInt()
    // 今年至今累计
    val nowYm = D.nowYm()
    val yearFrom = String.format("%04d-01", y)
    val range = ScheduleEngine.rangeStat(conf, table, events, yearFrom,
        if (y == nowYm.substring(0,4).toInt()) nowYm else String.format("%04d-12", y)) { ev, yy, mm -> occurrenceKey(ev, yy, mm) }

    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ 返回") }
            Text("出勤与加班统计", fontSize = 16.sp, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Spacer(Modifier.width(48.dp))
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { ym = shiftYm(ym, -1) }) { Text("‹", fontSize = 18.sp) }
            Text("$y 年 $m 月", fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            IconButton(onClick = { ym = shiftYm(ym, 1) }) { Text("›", fontSize = 18.sp) }
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        SectionTitle("📊 月度出勤汇总")
                        StatRow("出勤天数", "${stat.attendanceDays} 天", MaterialTheme.colorScheme.primary)
                        StatRow("出勤率", "${stat.attendanceRate}%", MaterialTheme.colorScheme.primary)
                        StatRow("上班天数", "${stat.workDays} 天")
                        StatRow("休息天数", "${stat.restDays} 天")
                        if (stat.noShiftDays > 0) StatRow("未排班", "${stat.noShiftDays} 天")
                        StatRow("总工时", "${stat.totalHours} 小时")
                        StatRow("标准工时", "${stat.standardHours} 小时/天")
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        SectionTitle("⏱ 加班统计")
                        StatRow("加班总时长", "${stat.totalOvertime} 小时", Color(0xFFFF8FA3))
                        StatRow("加班天数", "${stat.overtimeDays} 天", Color(0xFFFF8FA3))
                        val mx = stat.maxOvertimeDay
                        StatRow("单日最多加班",
                            if (mx != null) "${mx.day}日 ${mx.overtime}小时" else "无",
                            Color(0xFFFF8FA3))
                        Text("加班=当日工时−标准工时（${stat.standardHours}h），休息日不计加班",
                            fontSize = 9.5.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.45f))
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        SectionTitle("📈 今年累计（$y）")
                        StatRow("累计工时", "${range.first} 小时", MaterialTheme.colorScheme.secondary)
                        StatRow("累计加班", "${range.second} 小时", Color(0xFFFF8FA3))
                        StatRow("累计上班", "${range.third} 天")
                    }
                }
            }
            if (stat.byShift.isNotEmpty()) {
                item {
                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            SectionTitle("🕒 各班次天数")
                            val maxCnt = stat.byShift.maxOf { it.second }.coerceAtLeast(1)
                            stat.byShift.forEach { (name, cnt) ->
                                val sh = conf.shiftByName(name)
                                Column(Modifier.padding(vertical = 4.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(name, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                                        Text("$cnt 天", fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    LinearProgressIndicator(progress = cnt.toFloat() / maxCnt,
                                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                                        color = shiftColor(sh?.color), trackColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f))
                                }
                            }
                        }
                    }
                }
            }
            if (stat.eventDays > 0) {
                item {
                    Text("本月有 ${stat.eventDays} 天含纪念日", fontSize = 11.sp,
                        color = Color(0xFFFFD166), modifier = Modifier.padding(4.dp))
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun SectionTitle(t: String) {
    Text(t, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun StatRow(label: String, value: String, color: Color? = null) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = color ?: MaterialTheme.colorScheme.onSurface)
    }
}
