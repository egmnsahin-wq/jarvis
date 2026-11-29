package com.jarvis.assistant.data

import android.content.Context
import org.json.JSONArray

/**
 * "Jarvis seni arasın" özelliğinin ayarları: açık/kapalı, arama saatleri, anlatılacak konular,
 * arayan adı ve her aramaya eklenecek özel not. Hepsi cihazda SharedPreferences'ta durur.
 */
object DailyCallStore {
    private const val PREFS = "jarvis_daily_call"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_TIMES = "times"
    private const val KEY_TOPICS = "topics"
    private const val KEY_CALLER = "caller_name"
    private const val KEY_NOTE = "custom_note"

    /** anahtar -> ekranda görünen ad */
    val ALL_TOPICS: Map<String, String> = linkedMapOf(
        "weather" to "Hava durumu",
        "calendar" to "Takvimdeki etkinlikler",
        "todos" to "Yapılacaklar ve hatırlatıcılar",
        "news" to "Haber başlıkları",
        "currency" to "Dolar ve euro kuru",
        "battery" to "Pil durumu"
    )
    private val DEFAULT_TOPICS = setOf("weather", "calendar", "todos")

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ENABLED, false)
    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    /** "HH:mm" biçiminde, sıralı. */
    fun getTimes(context: Context): List<String> {
        val raw = prefs(context).getString(KEY_TIMES, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }.distinct().sorted()
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun saveTimes(context: Context, times: List<String>) {
        val arr = JSONArray()
        times.distinct().sorted().forEach { arr.put(it) }
        prefs(context).edit().putString(KEY_TIMES, arr.toString()).apply()
    }

    fun formatTime(hour: Int, minute: Int): String = String.format("%02d:%02d", hour, minute)

    fun addTime(context: Context, hour: Int, minute: Int) {
        saveTimes(context, getTimes(context) + formatTime(hour, minute))
    }

    fun removeTime(context: Context, time: String) {
        saveTimes(context, getTimes(context).filterNot { it == time })
    }

    fun getTopics(context: Context): Set<String> {
        val raw = prefs(context).getString(KEY_TOPICS, null) ?: return DEFAULT_TOPICS
        return raw.split(",").filter { it.isNotBlank() }.toSet()
    }

    fun setTopic(context: Context, key: String, on: Boolean) {
        val updated = if (on) getTopics(context) + key else getTopics(context) - key
        prefs(context).edit().putString(KEY_TOPICS, updated.joinToString(",")).apply()
    }

    fun getCallerName(context: Context): String =
        prefs(context).getString(KEY_CALLER, null)?.takeIf { it.isNotBlank() }
            ?: PreferencesManager.getAssistantName(context)

    fun setCallerName(context: Context, name: String) {
        prefs(context).edit().putString(KEY_CALLER, name.trim()).apply()
    }

    fun getCustomNote(context: Context): String = prefs(context).getString(KEY_NOTE, "") ?: ""
    fun setCustomNote(context: Context, note: String) {
        prefs(context).edit().putString(KEY_NOTE, note.trim()).apply()
    }
}
