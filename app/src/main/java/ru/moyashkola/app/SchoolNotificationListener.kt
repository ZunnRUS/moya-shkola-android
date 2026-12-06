package ru.moyashkola.app

import android.app.Notification
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import org.json.JSONArray
import org.json.JSONObject

/**
 * Receives only notifications whose package name looks like a school diary / Gosuslugi app.
 * Android requires the user to explicitly grant Notification Access in system settings.
 * Notification text is kept locally on this device; no network requests are made.
 */
class SchoolNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName == packageName) return
        val pkg = sbn.packageName.lowercase()
        if (!listOf("gosuslugi", "myschool", "school", "dnevnik", "diary", "mos.ru").any { pkg.contains(it) }) return

        val extras = sbn.notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_SUB_TEXT))?.toString()?.trim().orEmpty()
        if (title.isBlank() && text.isBlank()) return

        val prefs = getSharedPreferences("moya_shkola", Context.MODE_PRIVATE)
        synchronized(this) {
            val existing = runCatching { JSONArray(prefs.getString("school_notification_inbox", "[]")) }.getOrDefault(JSONArray())
            val key = "${sbn.packageName}|${sbn.id}|${sbn.postTime}|${title}|${text}"
            if ((0 until existing.length()).any { existing.optJSONObject(it)?.optString("key") == key }) return
            val next = JSONArray()
            next.put(JSONObject().put("key", key).put("package", sbn.packageName)
                .put("title", title.ifBlank { "Школьное уведомление" })
                .put("text", text).put("time", java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale("ru")).format(java.util.Date(sbn.postTime))))
            for (i in 0 until existing.length()) {
                val item = existing.optJSONObject(i) ?: continue
                if (next.length() < 100) next.put(item)
            }
            prefs.edit().putString("school_notification_inbox", next.toString()).apply()
        }
    }
}
