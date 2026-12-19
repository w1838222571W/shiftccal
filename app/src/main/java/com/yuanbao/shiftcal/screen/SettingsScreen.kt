package com.yuanbao.shiftcal.screen

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yuanbao.shiftcal.data.D
import com.yuanbao.shiftcal.data.Repo
import com.yuanbao.shiftcal.data.Shift
import com.yuanbao.shiftcal.ui.shiftColor
import com.yuanbao.shiftcal.util.Perm
import com.yuanbao.shiftcal.util.ReminderScheduler

private val SHIFT_COLORS = listOf("#FF6B6B","#FFA94D","#FFD43B","#51CF66","#20C997","#4DABF7","#B197FC","#FF8CC8","#8E8E93")

/* ========== 设置页（班次管理 + 通知 + 排班 + 外观 + 备份） ========== */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(repo: Repo, initTab: Int = 0, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var sched by remember { mutableStateOf(repo.sched) }
    var notify by remember { mutableStateOf(repo.notify) }
    var ui by remember { mutableStateOf(repo.ui) }
    var tab by remember { mutableStateOf(initTab) }
    var permState by remember { mutableStateOf(0) }

    fun saveS(v: com.yuanbao.shiftcal.data.ScheduleConf) { sched = v; repo.sched = v; ReminderScheduler.rescheduleAll(ctx) }
    fun saveN(v: com.yuanbao.shiftcal.data.NotifyConf) { notify = v; repo.notify = v; ReminderScheduler.rescheduleAll(ctx) }
    fun saveU(v: com.yuanbao.shiftcal.data.UiConf) { ui = v; repo.ui = v }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permState++ }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            try { ctx.contentResolver.openOutputStream(uri)?.use { it.write(repo.exportAll().toByteArray()) } } catch (_: Exception) {}
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try { ctx.contentResolver.openInputStream(uri)?.use { repo.importAll(it.readBytes().toString(Charsets.UTF_8)) }; sched = repo.sched; notify = repo.notify; ui = repo.ui } catch (_: Exception) {}
        }
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("设置") }, navigationIcon = { TextButton(onClick = onClose) { Text("返回") } })
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("通知", "排班", "班次", "外观").forEachIndexed { i, t ->
                Box(Modifier.weight(1f).clip(RoundedCornerShape(8.dp))
                    .background(if (tab == i) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                    .clickable { tab = i }.padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
                    Text(t, fontSize = 12.sp, color = if (tab == i) Color.White else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        LazyColumn(Modifier.weight(1f).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (tab) {
                0 -> { // 通知
                    item {
                        CardC {
                            val granted = remember(permState) { Perm.notifyEnabled(ctx) }
                            Text("通知权限：${if (granted) "已开启" else "未开启"}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.height(4.dp))
                            Text("iOS/安卓需在系统设置允许通知；安卓13+还需前台通知权限", fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.45f))
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                                        permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    permState++
                                }, modifier = Modifier.height(32.dp)) { Text("申请通知权限", fontSize = 11.sp) }
                                OutlinedButton(onClick = {
                                    ctx.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }, modifier = Modifier.height(32.dp)) { Text("系统设置", fontSize = 11.sp) }
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !Perm.exactEnabled(ctx)) {
                                Spacer(Modifier.height(6.dp))
                                Text("建议允许精确闹钟，保证上下班到点提醒", fontSize = 10.sp, color = Color(0xFFFFD166))
                                Button(onClick = { ctx.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
                                    modifier = Modifier.height(30.dp)) { Text("允许精确闹钟", fontSize = 11.sp) }
                            }
                        }
                    }
                    item {
                        CardC {
                            Sw("通知总开关", notify.master) { saveN(notify.copy(master = it)) }
                            Hr()
                            Text("纪念日", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            Sw("当天提醒", notify.annOnDay) { saveN(notify.copy(annOnDay = it)) }
                            Sw("提前 N 天提醒", notify.annAdvance) { saveN(notify.copy(annAdvance = it)) }
                            Txt("提前天数", notify.annAdvanceDays) { saveN(notify.copy(annAdvanceDays = it)) }
                            Sw("每天早上汇总一条", notify.annDaily) { saveN(notify.copy(annDaily = it)) }
                        }
                    }
                    item {
                        CardC {
                            Text("班次打卡提醒", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            Sw("上下班到点提醒", notify.shiftClock) { saveN(notify.copy(shiftClock = it)) }
                            Sw("提前提醒一次", notify.shiftAdvance) { saveN(notify.copy(shiftAdvance = it)) }
                            Num("提前分钟数", notify.shiftAdvanceMin, 5, 180) { saveN(notify.copy(shiftAdvanceMin = it)) }
                            Sw("休息日也提醒", notify.shiftNotifyOnRest) { saveN(notify.copy(shiftNotifyOnRest = it)) }
                            Num("提醒时段起(时)", notify.remindStartHour, 0, 23) { saveN(notify.copy(remindStartHour = it)) }
                            Num("提醒时段止(时)", notify.remindEndHour, 0, 23) { saveN(notify.copy(remindEndHour = it)) }
                            Text("只提醒填了时间的班次；闹钟覆盖未来14天，改班表后请回来重存一次", fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.45f))
                            Spacer(Modifier.height(6.dp))
                            Button(onClick = {
                                ReminderScheduler.rescheduleAll(ctx)
                                com.yuanbao.shiftcal.util.Notify.show(ctx, "🔔 测试通知", "通知已生效：" + ReminderScheduler.buildEventDigest(repo))
                            }, modifier = Modifier.height(32.dp)) { Text("发送测试通知", fontSize = 11.sp) }
                        }
                    }
                }
                1 -> { // 排班设置
                    item {
                        CardC {
                            Sw("启用倒班模块", sched.enabled) { saveS(sched.copy(enabled = it)) }
                            Hr()
                            Sw("生成时带入班次时间", sched.fillTime) { saveS(sched.copy(fillTime = it)) }
                            Sw("月历显示时间", sched.showTime) { saveS(sched.copy(showTime = it)) }
                            Sw("月历显示纪念日", sched.showAnn) { saveS(sched.copy(showAnn = it)) }
                        }
                    }
                    item {
                        CardC {
                            Text("统计口径", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            Num("标准工时(小时)", sched.overtimeStandardHours.toInt().coerceIn(1, 24), 1, 24) {
                                saveS(sched.copy(overtimeStandardHours = it.toDouble()))
                            }
                            Text("加班 = 当日工时 − 标准工时（最小0）", fontSize = 10.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.45f))
                            Sw("休息日计入出勤", sched.countRestAsAttendance) { saveS(sched.copy(countRestAsAttendance = it)) }
                        }
                    }
                    item {
                        CardC {
                            Text("循环生成", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.height(4.dp))
                            Txt("循环顺序(逗号分隔)", sched.pattern.joinToString(",")) { s ->
                                val p = s.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                                if (p.isNotEmpty()) saveS(sched.copy(pattern = p))
                            }
                            Txt("起始日期 yyyy-MM-dd", sched.startDate.ifBlank { D.str(D.today()) }) { saveS(sched.copy(startDate = it)) }
                            Num("起始序号(从1起)", sched.startIndex + 1, 1, sched.pattern.size.coerceAtLeast(1)) { saveS(sched.copy(startIndex = it - 1)) }
                            Spacer(Modifier.height(6.dp))
                            Text("按循环顺序从起始日期排，已手动改过的日子不会被覆盖", fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.45f))
                        }
                    }
                }
                2 -> { // 班次管理
                    items(sched.shifts.size) { i ->
                        val s = sched.shifts[i]
                        var name by remember(s.id) { mutableStateOf(s.name) }
                        var start by remember(s.id) { mutableStateOf(s.start ?: "") }
                        var end by remember(s.id) { mutableStateOf(s.end ?: "") }
                        CardC {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(16.dp).clip(RoundedCornerShape(4.dp)).background(shiftColor(s.color)))
                                Spacer(Modifier.width(6.dp))
                                OutlinedTextField(value = name, onValueChange = { name = it; saveS(sched.copy(shifts = sched.shifts.toMutableList().also { l -> l[i] = s.copy(name = it) })) },
                                    label = { Text("班名") }, modifier = Modifier.weight(1f), singleLine = true)
                            }
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedTextField(value = start, onValueChange = { start = it; saveS(sched.copy(shifts = sched.shifts.toMutableList().also { l -> l[i] = s.copy(start = it.ifBlank { null }) })) },
                                    label = { Text("上班 HH:mm") }, modifier = Modifier.weight(1f), singleLine = true)
                                OutlinedTextField(value = end, onValueChange = { end = it; saveS(sched.copy(shifts = sched.shifts.toMutableList().also { l -> l[i] = s.copy(end = it.ifBlank { null }) })) },
                                    label = { Text("下班 HH:mm") }, modifier = Modifier.weight(1f), singleLine = true)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("休息班", fontSize = 11.sp, modifier = Modifier.weight(1f))
                                Switch(checked = s.isRest, onCheckedChange = { saveS(sched.copy(shifts = sched.shifts.toMutableList().also { l -> l[i] = s.copy(isRest = it) })) })
                                Text("跨零点", fontSize = 11.sp)
                                Switch(checked = s.crossDay, onCheckedChange = { saveS(sched.copy(shifts = sched.shifts.toMutableList().also { l -> l[i] = s.copy(crossDay = it) })) })
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                items(SHIFT_COLORS.size) { c ->
                                    Box(Modifier.size(20.dp).clip(RoundedCornerShape(10.dp)).background(shiftColor(SHIFT_COLORS[c]))
                                        .clickable {
                                            saveS(sched.copy(shifts = sched.shifts.toMutableList().also { l -> l[i] = s.copy(color = SHIFT_COLORS[c]) }))
                                        }
                                        .padding(2.dp), contentAlignment = Alignment.Center) {
                                        if (s.color.equals(SHIFT_COLORS[c], true)) Text("✓", color = Color.White, fontSize = 10.sp)
                                    }
                                }
                            }
                            if (sched.shifts.size > 1) {
                                TextButton(onClick = { saveS(sched.copy(shifts = sched.shifts.filterIndexed { j, _ -> j != i })) },
                                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFFF8FA3))) { Text("删除班次", fontSize = 11.sp) }
                            }
                        }
                    }
                    item {
                        Button(onClick = { saveS(sched.copy(shifts = sched.shifts + Shift("s${System.currentTimeMillis()}", "新班次", "#4DABF7", null, null, false, false))) },
                            modifier = Modifier.fillMaxWidth().height(36.dp)) { Text("＋ 新增班次") }
                    }
                }
                3 -> { // 外观 + 备份
                    item {
                        CardC {
                            Text("主题", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.height(4.dp))
                            val names = mapOf("dark" to "暗夜", "light" to "清新", "pink" to "樱粉", "purple" to "幻紫", "ocean" to "深海", "warm" to "暖阳")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(names.size) { i ->
                                    val k = names.keys.toList()[i]
                                    FilterChip(selected = ui.theme == k, onClick = { saveU(ui.copy(theme = k)) }, label = { Text(names[k]!!, fontSize = 10.sp) })
                                }
                            }
                            Hr()
                            Text("卡片样式", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            Seg3(listOf("normal" to "标准", "big" to "大数字", "mini" to "极简"), ui.style) { saveU(ui.copy(style = it)) }
                            Hr()
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("封面缩放 ${ui.scale}%", fontSize = 11.sp, modifier = Modifier.width(90.dp))
                                Slider(value = ui.scale.toFloat(), onValueChange = { saveU(ui.copy(scale = it.toInt())) },
                                    valueRange = 70f..130f, modifier = Modifier.weight(1f))
                            }
                            Hr()
                            Sw("显示倒班表内广告位", ui.adVisible) { saveU(ui.copy(adVisible = it)) }
                            Text("广告位只在倒班表页内显示，无开屏、无摇一摇，可随时关闭", fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.45f))
                        }
                    }
                    item {
                        CardC {
                            Text("数据备份", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(onClick = { exportLauncher.launch("倒计时台历备份.json") }, modifier = Modifier.height(32.dp)) { Text("导出", fontSize = 11.sp) }
                                OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) }, modifier = Modifier.height(32.dp)) { Text("导入", fontSize = 11.sp) }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun CardC(content: @Composable ColumnScope.() -> Unit) {
    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), content = content)
    }
}

@Composable private fun Hr() { Spacer(Modifier.height(6.dp)); Divider(); Spacer(Modifier.height(6.dp)) }

@Composable
private fun Sw(label: String, v: Boolean, on: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 12.sp); Switch(checked = v, onCheckedChange = on)
    }
}

@Composable
private fun Txt(label: String, v: String, on: (String) -> Unit) {
    var t by remember(label) { mutableStateOf(v) }
    OutlinedTextField(value = t, onValueChange = { t = it }, label = { Text(label) }, modifier = Modifier.fillMaxWidth(), singleLine = true,
        trailingIcon = { TextButton(onClick = { on(t) }) { Text("存", fontSize = 11.sp) } })
}

@Composable
private fun Num(label: String, v: Int, from: Int, to: Int, on: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 12.sp, modifier = Modifier.weight(1f))
        IconButton(onClick = { on((v - 1).coerceIn(from, to)) }, modifier = Modifier.size(24.dp)) { Text("−", fontSize = 14.sp) }
        Text("$v", fontSize = 12.sp, modifier = Modifier.padding(horizontal = 4.dp))
        IconButton(onClick = { on((v + 1).coerceIn(from, to)) }, modifier = Modifier.size(24.dp)) { Text("+", fontSize = 14.sp) }
    }
}

@Composable
private fun Seg3(items: List<Pair<String, String>>, cur: String, on: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))) {
        items.forEach { (v, t) ->
            Box(Modifier.weight(1f).clickable { on(v) }.padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                Text(t, fontSize = 11.sp, color = if (cur == v) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                    fontWeight = if (cur == v) FontWeight.Bold else FontWeight.Normal, textAlign = TextAlign.Center)
            }
        }
    }
}
