package com.yuanbao.shiftcal

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yuanbao.shiftcal.data.Repo
import com.yuanbao.shiftcal.screen.*
import com.yuanbao.shiftcal.ui.AppTheme
import com.yuanbao.shiftcal.util.ReminderScheduler
import com.yuanbao.shiftcal.widget.ScheduleWidget

class MainActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val repo = Repo(this)
        val initTab = if (intent?.getIntExtra("tab", 0) == 1 && repo.sched.enabled) 1 else 0
        setContent {
            val ui by remember { mutableStateOf(repo.ui) }
            AppTheme(ui.theme) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    var tab by remember { mutableStateOf(initTab) }
                    var page by remember { mutableStateOf<String?>(null) }
                    var navTarget by remember { mutableStateOf(0) }
                    var settingsTab by remember { mutableStateOf(0) }
                    when {
                        page == "settings" -> SettingsScreen(repo, settingsTab) { page = null }
                        page == "stats" -> StatsScreen(repo) { page = null }
                        page?.startsWith("edit") == true -> EventEditScreen(repo, page!!.removePrefix("edit").ifBlank { null }) { page = null }
                        else -> {
                            LaunchedEffect(navTarget) {
                                if (navTarget == 1 && repo.sched.enabled) tab = 1
                                if (navTarget == 2) { navTarget = 0; page = "stats" }
                            }
                            Scaffold(
                            topBar = {
                                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.End) {
                                    TextButton(onClick = { page = "settings" }) { Text("⚙ 设置", fontSize = 12.sp) }
                                }
                            },
                            bottomBar = {
                                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                                    NavigationBarItem(selected = tab == 0, onClick = { tab = 0 },
                                        icon = { Text("📅") }, label = { Text("纪念日", fontSize = 10.sp) })
                                    if (repo.sched.enabled)
                                        NavigationBarItem(selected = tab == 1, onClick = { tab = 1 },
                                            icon = { Text("🗓") }, label = { Text("倒班表", fontSize = 10.sp) })
                                }
                            }
                        ) { p ->
                            Box(Modifier.padding(p)) {
                                if (tab == 0) CoverScreen(repo, ui, onAdd = { page = "edit" },
                                    onEdit = { page = "edit" + it.id },
                                    onNavigate = { navTarget = if (it == "shift") 1 else if (it == "stats") 2 else 0 })
                                else ScheduleScreen(repo, onOpenStats = { page = "stats" },
                                    onOpenShiftMgr = { settingsTab = 2; page = "settings" },
                                    onOpenSettings = { page = "settings" },
                                    onNavigate = { navTarget = if (it == "shift") 1 else if (it == "stats") 2 else 0 })
                            }
                        }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        try { ReminderScheduler.rescheduleAll(this) } catch (_: Exception) {}
        ScheduleWidget.refresh(this)
    }
}
