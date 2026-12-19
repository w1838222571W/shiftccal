package com.yuanbao.shiftcal

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** 上架硬性要求：首次启动明示同意隐私政策；未同意不得进入主功能、不得初始化通知/广告。 */
private const val PRIVACY_URL = "https://在此填入你的隐私政策网页地址.html"

private const val K_AGREED = "privacy_agreed_version"
private const val K_AGREE_TIME = "privacy_agree_time"
private const val K_AD_ENABLED = "ad_enabled"

private fun privacyPrefs(ctx: Context) =
    ctx.getSharedPreferences("shiftcal_privacy", Context.MODE_PRIVATE)

object PrivacyGate {
    fun agreed(ctx: Context): Boolean = privacyPrefs(ctx).getInt(K_AGREED, 0) >= 1

    /** 不同意时广告/通知必须保持关闭 */
    fun adsAllowed(ctx: Context): Boolean = agreed(ctx) && privacyPrefs(ctx).getBoolean(K_AD_ENABLED, false)
}

@Composable
fun PrivacyDialog(onAgree: () -> Unit, onReject: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { privacyPrefs(ctx) }
    var check1 by remember { mutableStateOf(false) }
    var check2 by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { /* 必须主动选择，禁止点遮罩关闭 */ },
        title = { Text("隐私政策提示") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("欢迎使用「倒计时台历」。本应用所有数据仅保存在你的手机本地，不上传服务器、不收集设备标识与位置。", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                Text("我们将：", fontWeight = FontWeight.Bold)
                Text("• 仅在本地保存你填写的纪念日、班次、考勤记录；\n• 仅在你主动开启提醒时使用通知权限；\n• 不接入任何统计/广告SDK（如后续接入会另行征得同意）。", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Checkbox(checked = check1, onCheckedChange = { check1 = it })
                    Text("我已阅读并同意《隐私政策》", style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_URL)))
                }) { Text("查看完整隐私政策") }
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Checkbox(checked = check2, onCheckedChange = { check2 = it })
                    Text("我已知悉：拒绝同意将无法使用本应用", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(enabled = check1 && check2, onClick = {
                prefs.edit().putInt(K_AGREED, 1).putLong(K_AGREE_TIME, System.currentTimeMillis()).apply()
                onAgree()
            }) { Text("同意") }
        },
        dismissButton = {
            TextButton(onClick = {
                prefs.edit().putInt(K_AGREED, 0).apply()
                onReject()
            }) { Text("不同意并退出") }
        }
    )
}

/** 忘记权限/弹窗状态后回到入口时调用：未同意则一律回到确认页 */
@Composable
fun requireAgreement(ctx: Context, content: @Composable () -> Unit) {
    var agreed by remember { mutableStateOf(PrivacyGate.agreed(ctx)) }
    if (agreed) content() else PrivacyDialog(
        onAgree = { agreed = true },
        onReject = {
            // 非 Activity 场景直接结束进程；系统级退出
            try {
                (ctx as? android.app.Activity)?.finishAffinity()
            } catch (_: Throwable) {}
            android.os.Process.killProcess(android.os.Process.myPid())
        }
    )
}

fun openNotificationSettings(ctx: Context) {
    val i = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
    ctx.startActivity(i)
}
