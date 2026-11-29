package com.jarvis.assistant.call

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.jarvis.assistant.ai.AssistantAi
import com.jarvis.assistant.commands.CalendarController
import com.jarvis.assistant.commands.CurrencyController
import com.jarvis.assistant.commands.NewsController
import com.jarvis.assistant.commands.SystemController
import com.jarvis.assistant.commands.WeatherService
import com.jarvis.assistant.data.DailyCallStore
import com.jarvis.assistant.data.PreferencesManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Arama açılınca Jarvis'in anlatacağı konuşmayı hazırlar. Seçili konulardaki bilgiler toplanır
 * (hepsi ücretsiz kaynaklar), sonra yapay zekâ bunları telefonda konuşur gibi kısa bir metne çevirir.
 * Yapay zekâ ulaşılamazsa bilgiler düz cümlelerle birleştirilip okunur.
 */
object DailyCallBriefing {

    /** Arama ekranı kapansa bile ("Mesaj" düğmesi) iş bitsin diye uygulama genelinde yaşayan kapsam. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun prefetch(context: Context): Deferred<String> {
        val app = context.applicationContext
        return scope.async { build(app) }
    }

    private suspend fun <T> safe(block: suspend () -> T?): T? =
        withTimeoutOrNull(9_000L) { try { block() } catch (e: Exception) { null } }

    suspend fun build(context: Context): String {
        val topics = DailyCallStore.getTopics(context)
        val facts: List<String> = coroutineScope {
            val weather = if ("weather" in topics) async { safe { weatherFact(context) } } else null
            val news = if ("news" in topics) async {
                safe { NewsController.headlines(null, 3) }
            } else null
            val currency = if ("currency" in topics) async {
                safe {
                    val usd = CurrencyController.lookup("dolar tl")
                    val eur = CurrencyController.lookup("euro tl")
                    "Kurlar: $usd, $eur."
                }
            } else null

            val list = mutableListOf<String>()
            weather?.await()?.let { list.add(it) }
            if ("calendar" in topics) {
                try { list.add(CalendarController(context).eventsToday()) } catch (e: Exception) { }
            }
            if ("todos" in topics) list.addAll(todoFacts(context))
            news?.await()?.let { list.add(it) }
            currency?.await()?.let { list.add(it) }
            if ("battery" in topics) {
                try { list.add(SystemController(context).batteryStatus()) } catch (e: Exception) { }
            }
            val note = DailyCallStore.getCustomNote(context)
            if (note.isNotBlank()) list.add("Kullanıcının kendi notu: $note")
            list
        }

        val greeting = greetingWord()
        if (facts.isEmpty()) {
            return "$greeting! Seni sadece merhaba demek için aradım. Bir şeye ihtiyacın var mı?"
        }

        val assistantName = PreferencesManager.getAssistantName(context)
        val now = SimpleDateFormat("d MMMM EEEE, HH:mm", Locale("tr")).format(Date())
        val prompt = "Sen $assistantName adlı sesli asistansın ve kullanıcıyı telefonla arıyorsun. Şu an: $now.\n" +
            "Aşağıdaki bilgileri telefonda konuşur gibi doğal, samimi ve kısa (en fazla 7 cümle) Türkçe ile anlat. " +
            "\"$greeting\" diyerek başla. Emoji, madde işareti ve sembol kullanma. Sadece verilen bilgileri kullan, " +
            "hiçbir şey uydurma. Bilgi eksik ya da alınamadıysa onu hiç anma. " +
            "En sonda \"Başka bir konuda yardımcı olmamı ister misin?\" gibi kısa bir soru sor.\n\n" +
            "--- BİLGİLER ---\n" + facts.joinToString("\n")

        val aiText = try { AssistantAi.analyzeTextOrNull(context, prompt)?.trim() } catch (e: Exception) { null }
        if (!aiText.isNullOrBlank()) return aiText
        return "$greeting! " + facts.joinToString(" ") + " Başka bir konuda yardımcı olmamı ister misin?"
    }

    private suspend fun weatherFact(context: Context): String? {
        val loc = lastKnownLocation(context) ?: return null
        return WeatherService.getCurrentWeather(loc.first, loc.second)
    }

    private fun todoFacts(context: Context): List<String> {
        val out = mutableListOf<String>()
        val todos = PreferencesManager.getTodos(context).filterNot { it.done }
        out.add(
            if (todos.isEmpty()) "Yapılacak listesinde bir şey yok."
            else "Yapılacaklar: " + todos.take(8).joinToString(", ") { it.text }
        )
        val arrival = PreferencesManager.getArrivalReminders(context)
        if (arrival.isNotEmpty()) out.add("Eve varınca hatırlatılacaklar: " + arrival.joinToString(", "))
        val leave = PreferencesManager.getLeaveReminders(context)
        if (leave.isNotEmpty()) out.add("Evden çıkarken hatırlatılacaklar: " + leave.joinToString(", "))
        return out
    }

    private fun greetingWord(): String =
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Günaydın"
            in 12..17 -> "İyi günler"
            in 18..22 -> "İyi akşamlar"
            else -> "Merhaba"
        }

    /** Son bilinen konum (yoksa null). Hava durumu için kullanılır. */
    fun lastKnownLocation(context: Context): Pair<Double, Double>? {
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        if (coarse != PackageManager.PERMISSION_GRANTED && fine != PackageManager.PERMISSION_GRANTED) return null
        val lm = context.getSystemService(LocationManager::class.java) ?: return null
        var best: android.location.Location? = null
        for (provider in lm.getProviders(true)) {
            try {
                val loc = lm.getLastKnownLocation(provider) ?: continue
                if (best == null || loc.time > best.time) best = loc
            } catch (e: SecurityException) {
                // bu sağlayıcı için izin yetmiyor, diğerine bak
            }
        }
        return best?.let { it.latitude to it.longitude }
    }
}
