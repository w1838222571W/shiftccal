package com.yuanbao.shiftcal.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yuanbao.shiftcal.data.D
import com.yuanbao.shiftcal.data.Event
import com.yuanbao.shiftcal.data.Repo
import com.yuanbao.shiftcal.ui.shiftColor

private val ICONS = listOf("🎉","🎂","💍","❤️","✈️","🎓","🏠","👶","🎄","🧧","⭐","🌹","💐","🍰","🏆","🎁")
private val COLORS = listOf("#FF6B6B","#FFA94D","#FFD43B","#51CF66","#20C997","#4DABF7","#B197FC","#FF8CC8")
private val CATS = listOf("纪念","生日","节日","旅行","家人","其他")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventEditScreen(repo: Repo, id: String?, onClose: () -> Unit) {
    val existing = remember { id?.let { k -> repo.events.firstOrNull { it.id == k } } }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var calendar by remember { mutableStateOf(existing?.calendar ?: "solar") }
    var date by remember { mutableStateOf(existing?.date ?: D.str(D.today())) }
    var lMonth by remember { mutableStateOf(existing?.lunarMonth ?: 1) }
    var lDay by remember { mutableStateOf(existing?.lunarDay ?: 1) }
    var lLeap by remember { mutableStateOf(existing?.lunarLeap ?: false) }
    var repeat by remember { mutableStateOf(existing?.repeatYearly ?: true) }
    var mode by remember { mutableStateOf(existing?.mode ?: "count") }
    var icon by remember { mutableStateOf(existing?.icon ?: "🎉") }
    var color by remember { mutableStateOf(existing?.color ?: COLORS[0]) }
    var cat by remember { mutableStateOf(existing?.category ?: CATS[0]) }
    var advance by remember { mutableStateOf(existing?.advance ?: "1,3,7") }
    var remindOnDay by remember { mutableStateOf(existing?.remindOnDay ?: true) }
    var remindDaily by remember { mutableStateOf(existing?.remindDaily ?: false) }
    var pinned by remember { mutableStateOf(existing?.pinned ?: false) }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(if (existing == null) "新增纪念日" else "编辑纪念日") },
            navigationIcon = { TextButton(onClick = onClose) { Text("取消") } },
            actions = {
                TextButton(onClick = {
                    if (title.isBlank()) return@TextButton
                    val ev = Event(
                        id = existing?.id ?: System.currentTimeMillis().toString(),
                        title = title.trim(), date = date, icon = icon, color = color,
                        category = cat, repeatYearly = repeat, mode = mode,
                        calendar = calendar, lunarMonth = lMonth, lunarDay = lDay, lunarLeap = lLeap,
                        pinned = pinned, advance = advance.trim(), photo = existing?.photo,
                        remindOnDay = remindOnDay, remindDaily = remindDaily)
                    val m = repo.events.filter { it.id != ev.id } + ev
                    repo.events = m; onClose()
                }) { Text("保存", fontWeight = FontWeight.Bold) }
            })
        Column(Modifier.verticalScroll(rememberScrollState()).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("名称") },
                modifier = Modifier.fillMaxWidth(), singleLine = true)
            Labeled("历法")
            Seg(listOf("solar" to "公历", "lunar" to "农历"), calendar) { calendar = it }
            if (calendar == "solar") {
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("日期 yyyy-MM-dd") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true)
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NumberPick("月", 1, 12, lMonth) { lMonth = it }
                    NumberPick("日", 1, 30, lDay) { lDay = it }
                    Column(Modifier.weight(1f)) {
                        Text("闰月", fontSize = 11.sp)
                        Switch(checked = lLeap, onCheckedChange = { lLeap = it })
                    }
                }
            }
            SwitchRow("每年重复", repeat) { repeat = it }
            Labeled("模式")
            Seg(listOf("count" to "倒计时（还有X天）", "since" to "正数日（已经X天）"), mode) { mode = it }
            Labeled("图标")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(ICONS.size) { i ->
                    Box(Modifier.size(34.dp).clip(RoundedCornerShape(8.dp))
                        .background(if (icon == ICONS[i]) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) else Color.Transparent)
                        .clickable { icon = ICONS[i] }, contentAlignment = Alignment.Center) {
                        Text(ICONS[i], fontSize = 18.sp)
                    }
                }
            }
            Labeled("分类")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(CATS.size) { i ->
                    FilterChip(selected = cat == CATS[i], onClick = { cat = CATS[i] }, label = { Text(CATS[i], fontSize = 11.sp) })
                }
            }
            Labeled("颜色")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(COLORS.size) { i ->
                    Box(Modifier.size(26.dp).clip(RoundedCornerShape(13.dp)).background(shiftColor(COLORS[i]))
                        .clickable { color = COLORS[i] }
                        .padding(3.dp),
                        contentAlignment = Alignment.Center) {
                        if (color == COLORS[i]) Text("✓", color = Color.White, fontSize = 12.sp)
                    }
                }
            }
            SwitchRow("置顶", pinned) { pinned = it }
            OutlinedTextField(value = advance, onValueChange = { advance = it },
                label = { Text("提前提醒天数（逗号分隔，如 1,3,7）") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            SwitchRow("当天提醒", remindOnDay) { remindOnDay = it }
            SwitchRow("每天汇总提醒", remindDaily) { remindDaily = it }
            if (existing != null) {
                TextButton(onClick = { repo.events = repo.events.filter { it.id != existing.id }; onClose() },
                    colors = ButtonDefaults.textButtonContentColor(contentColor = Color(0xFFFF8FA3))) {
                    Text("删除此纪念日")
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun Labeled(t: String) {
    Text(t, fontSize = 11.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f))
}

@Composable
private fun Seg(items: List<Pair<String, String>>, cur: String, onPick: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surface)) {
        items.forEach { (v, t) ->
            Box(Modifier.weight(1f).clickable { onPick(v) }.padding(vertical = 8.dp),
                contentAlignment = Alignment.Center) {
                Text(t, fontSize = 11.sp, color = if (cur == v) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                    fontWeight = if (cur == v) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun SwitchRow(label: String, v: Boolean, on: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 13.sp)
        Switch(checked = v, onCheckedChange = on)
    }
}

@Composable
private fun NumberPick(label: String, from: Int, to: Int, v: Int, on: (Int) -> Unit) {
    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
        Text("$label ", fontSize = 11.sp)
        IconButton(onClick = { on((v - 1).coerceAtLeast(from)) }, modifier = Modifier.size(24.dp)) { Text("−", fontSize = 14.sp) }
        Text("$v", fontSize = 12.sp, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        IconButton(onClick = { on((v + 1).coerceAtMost(to)) }, modifier = Modifier.size(24.dp)) { Text("+", fontSize = 14.sp) }
    }
}
