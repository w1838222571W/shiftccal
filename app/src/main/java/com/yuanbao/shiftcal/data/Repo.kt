package com.yuanbao.shiftcal.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import java.util.Date

class Repo(ctx: Context) {
    private val sp: SharedPreferences = ctx.getSharedPreferences("shiftcal", Context.MODE_PRIVATE)

    var events: List<Event>
        get() = sp.getString("events", null)?.let {
            try {
                val a = JSONArray(it); (0 until a.length()).map { i -> Event.fromJson(a.getJSONObject(i)) }
            } catch (e: Exception) { emptyList() }
        } ?: defaultEvents()
        set(v) = sp.edit().putString("events",
            JSONArray().also { a -> v.forEach { a.put(it.toJson()) } }.toString()).apply()

    var table: Map<String, DayShift>
        get() = sp.getString("table", null)?.let {
            try {
                val o = org.json.JSONObject(it); val m = LinkedHashMap<String, DayShift>()
                o.keys().forEach { k -> m[k] = DayShift(k, o.getJSONObject(k).optString("shiftId"),
                    o.getJSONObject(k).optBoolean("manual"), o.getJSONObject(k).optString("note", "").ifBlank { null }) }
                m
            } catch (e: Exception) { emptyMap() }
        } ?: emptyMap()
        set(v) = sp.edit().putString("table",
            org.json.JSONObject().also { o ->
                v.forEach { (k, d) -> o.put(k, org.json.JSONObject().put("shiftId", d.shiftId ?: "")
                    .put("manual", d.manual).put("note", d.note ?: "")) }
            }.toString()).apply()

    var sched: ScheduleConf
        get() = sp.getString("sched", null)?.let {
            try { ScheduleConf.fromJson(org.json.JSONObject(it)) } catch (e: Exception) { ScheduleConf() }
        } ?: ScheduleConf()
        set(v) = sp.edit().putString("sched", v.toJson().toString()).apply()

    var notify: NotifyConf
        get() = sp.getString("notify", null)?.let {
            try { NotifyConf.fromJson(org.json.JSONObject(it)) } catch (e: Exception) { NotifyConf() }
        } ?: NotifyConf()
        set(v) = sp.edit().putString("notify", v.toJson().toString()).apply()

    var ui: UiConf
        get() = sp.getString("ui", null)?.let {
            try { UiConf.fromJson(org.json.JSONObject(it)) } catch (e: Exception) { UiConf() }
        } ?: UiConf()
        set(v) = sp.edit().putString("ui", v.toJson().toString()).apply()

    fun exportAll(): String = org.json.JSONObject().apply {
        put("v", 1)
        put("events", JSONArray().also { a -> events.forEach { a.put(it.toJson()) } })
        put("table", org.json.JSONObject().also { o ->
            table.forEach { (k, d) -> o.put(k, org.json.JSONObject().put("shiftId", d.shiftId ?: "")
                .put("manual", d.manual).put("note", d.note ?: "")) } })
        put("sched", sched.toJson()); put("notify", notify.toJson()); put("ui", ui.toJson())
    }.toString(2)

    fun importAll(json: String): Boolean = try {
        val o = org.json.JSONObject(json)
        if (o.has("events")) {
            val a = o.getJSONArray("events")
            events = (0 until a.length()).map { Event.fromJson(a.getJSONObject(it)) }
        }
        if (o.has("table")) {
            val t = o.getJSONObject("table"); val m = LinkedHashMap<String, DayShift>()
            t.keys().forEach { k ->
                val x = t.getJSONObject(k)
                m[k] = DayShift(k, x.optString("shiftId"), x.optBoolean("manual"), x.optString("note", "").ifBlank { null })
            }
            table = m
        }
        if (o.has("sched")) sched = ScheduleConf.fromJson(o.getJSONObject("sched"))
        if (o.has("notify")) notify = NotifyConf.fromJson(o.getJSONObject("notify"))
        if (o.has("ui")) ui = UiConf.fromJson(o.getJSONObject("ui"))
        true
    } catch (e: Exception) { false }

    private fun defaultEvents(): List<Event> = listOf(
        Event(Date().time.toString(), "示例：结婚纪念日", D.str(D.today()), "💍",
            "#FF6B6B", "纪念", true, "count", "solar", 1, 1, false, true, "1,3,7", null, true, false)
    )
}
