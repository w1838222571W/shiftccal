package com.yuanbao.shiftcal.screen

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yuanbao.shiftcal.data.D
import com.yuanbao.shiftcal.data.Event
import com.yuanbao.shiftcal.data.Repo
import com.yuanbao.shiftcal.data.UiConf
import com.yuanbao.shiftcal.ui.shiftColor
import com.yuanbao.shiftcal.util.Lunar
import java.util.Calendar

/* ========== 封面：左右滑动切换纪念日 + 缩放 ========== */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CoverScreen(repo: Repo, ui: UiConf, onAdd: () -> Unit, onEdit: (Event) -> Unit,
                        onNavigate: (String) -> Unit = {}) {
    var events by remember { mutableStateOf(repo.events.sortedWith(compareByDescending<Event> { it.pinned }.thenBy { daysLeft(it) })) }
    fun refresh() { events = repo.events.sortedWith(compareByDescending<Event> { it.pinned }.thenBy { daysLeft(it) }) }
    LaunchedEffect(repo.events.size) { refresh() }

    val scale = ui.scale / 100f
    val pagerState = rememberPagerState { events.size.coerceAtLeast(1) }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("倒计时台历", fontSize = (18 * scale).sp, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.weight(1f))
            QuickInputBar(repo, onEventAdded = { refresh() }, onShiftChanged = {}, onNavigate = onNavigate)
        }
        Spacer(Modifier.height(12.dp))

        if (events.isEmpty()) {
            EmptyHint(scale, onAdd)
        } else {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth(),
                pageSpacing = 12.dp) { page ->
                if (page < events.size) EventCard(events[page], scale, ui.style, onClick = { onEdit(events[page]) })
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                repeat(events.size) { i ->
                    Box(Modifier.padding(3.dp).size(if (pagerState.currentPage == i) 8.dp else 5.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (pagerState.currentPage == i) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.3f)))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("← 左右滑动切换 →", fontSize = 11.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
    }
}

@Composable
private fun EmptyHint(scale: Float, onAdd: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 60.dp)) {
        Text("📅", fontSize = (48 * scale).sp)
        Spacer(Modifier.height(12.dp))
        Text("还没有纪念日", fontSize = (15 * scale).sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
        Spacer(Modifier.height(16.dp))
        Button(onClick = onAdd) { Text("＋ 添加第一个") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventCard(ev: Event, scale: Float, style: String, onClick: () -> Unit) {
    val left = daysLeft(ev)
    val today = left == 0L
    val past = left < 0
    val big = style == "big"
    val mini = style == "mini"
    val numSize = when { big -> 64f; mini -> 34f; else -> 48f }
    val cardH = when { big -> 300f; mini -> 150f; else -> 220f }
    val accent = shiftColor(ev.color)
    Card(onClick = onClick,
        modifier = Modifier.fillMaxWidth().height((cardH * scale).dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Box(Modifier.fillMaxSize()) {
            if (ev.photo != null && !mini) {
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.45f), Color.Black.copy(alpha = 0.75f)))))
            }
            Row(Modifier.fillMaxSize().padding(16.dp)) {
                Box(Modifier.width(4.dp).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(accent))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(ev.icon, fontSize = (20 * scale).sp)
                        Spacer(Modifier.width(6.dp))
                        Text(ev.title, fontSize = (15 * scale).sp, fontWeight = FontWeight.SemiBold,
                            color = if (ev.photo != null) Color.White else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1)
                        if (ev.pinned) { Spacer(Modifier.width(4.dp)); Text("📌", fontSize = (11 * scale).sp) }
                    }
                    Spacer(Modifier.height(6.dp))
                    val numText = when {
                        ev.mode == "since" -> Math.abs(left).toString()
                        today -> "今天"
                        else -> Math.abs(left).toString()
                    }
                    Text(numText, fontSize = (numSize * scale).sp, fontWeight = FontWeight.Bold,
                        color = when {
                            today -> Color(0xFFFFD166)
                            past -> Color(0xFFFF8FA3)
                            else -> if (ev.photo != null) Color.White else MaterialTheme.colorScheme.primary
                        }, textAlign = TextAlign.Center, lineHeight = (numSize * scale * 1.05f).sp)
                    Text(
                        when {
                            ev.mode == "since" -> "已经${Math.abs(left)}天"
                            today -> "就是今天"
                            past -> "${Math.abs(left)}天前"
                            else -> "天后"
                        },
                        fontSize = (12 * scale).sp,
                        color = if (ev.photo != null) Color.White.copy(alpha = 0.85f)
                        else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                    )
                    if (!mini) {
                        Spacer(Modifier.height(4.dp))
                        Text(ev.date + "  " + lunarText(ev),
                            fontSize = (10.5 * scale).sp,
                            color = if (ev.photo != null) Color.White.copy(alpha = 0.7f)
                            else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
                    }
                }
            }
        }
    }
}

fun daysLeft(ev: Event): Long {
    val t = D.today()
    val occ = occurrenceIn(ev, t.get(Calendar.YEAR)) ?: return 0
    var target = occ
    if (ev.mode == "count" && !ev.repeatYearly && target.before(t)) return D.daysBetween(target, t)
    if (ev.mode == "count" && ev.repeatYearly && target.before(t)) {
        target = occurrenceIn(ev, t.get(Calendar.YEAR) + 1) ?: target
    }
    return D.daysBetween(t, target)
}

fun occurrenceIn(ev: Event, year: Int): Calendar? {
    return if (ev.calendar == "lunar") {
        try { Lunar.lunarToSolar(year, ev.lunarMonth, ev.lunarDay, ev.lunarLeap) } catch (e: Exception) { null }
    } else {
        val b = D.parse(ev.date) ?: return null
        if (ev.repeatYearly) D.cal(year, b.get(Calendar.MONTH) + 1, b.get(Calendar.DAY_OF_MONTH)) else b
    }
}

fun lunarText(ev: Event): String =
    if (ev.calendar == "lunar") "农历${ev.lunarMonth}月${ev.lunarDay}日" else ""
