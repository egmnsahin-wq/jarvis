package com.jarvis.assistant.call

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Message
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.jarvis.assistant.commands.AlarmController
import com.jarvis.assistant.commands.CommandProcessor
import com.jarvis.assistant.commands.FlashlightController
import com.jarvis.assistant.commands.NotesController
import com.jarvis.assistant.commands.PhoneController
import com.jarvis.assistant.commands.ReminderController
import com.jarvis.assistant.commands.SearchController
import com.jarvis.assistant.commands.SystemController
import com.jarvis.assistant.commands.WhatsAppController
import com.jarvis.assistant.data.ConversationStore
import com.jarvis.assistant.data.DailyCallStore
import com.jarvis.assistant.speech.SpeechRecognizerManager
import com.jarvis.assistant.speech.TextToSpeechManager
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * iPhone tarzı "gelen arama" ekranı. Kabul Et'e basınca Jarvis hazırladığı günlük özeti
 * konuşur, sonra seni dinler ve söylediklerine cevap verir (uygulamadaki tüm komutlar
 * çalışır). Konuşma bitecekse "başka söylemek istediğin bir şey var mı?" diye sorar.
 */
class IncomingCallActivity : ComponentActivity() {

    private var phase by mutableStateOf(CallPhase.RINGING)
    private var status by mutableStateOf("")
    private var seconds by mutableIntStateOf(0)
    private var amplitude by mutableFloatStateOf(0f)

    private val handler = Handler(Looper.getMainLooper())
    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null

    private lateinit var tts: TextToSpeechManager
    private var recognizer: SpeechRecognizerManager? = null
    private lateinit var commandProcessor: CommandProcessor
    private lateinit var briefingJob: Deferred<String>

    private var afterSpeech: (() -> Unit)? = null
    private var speechStarted = false
    private var speakToken = 0
    private var silentRounds = 0
    private var closing = false
    private var finished = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showOverLockScreen()
        IncomingCallLauncher.cancelRingNotification(this)

        val app = applicationContext
        commandProcessor = CommandProcessor(
            context = app,
            phoneController = PhoneController(app),
            alarmController = AlarmController(app),
            flashlightController = FlashlightController(app),
            systemController = SystemController(app),
            searchController = SearchController(app),
            notesController = NotesController(app),
            reminderController = ReminderController(app),
            whatsAppController = WhatsAppController(app),
            getLastKnownLocation = { DailyCallBriefing.lastKnownLocation(app) }
        )
        tts = TextToSpeechManager(
            app,
            onStart = { handler.post { speechStarted = true } },
            onDone = { handler.post { onSpeechDone() } }
        )
        // Telefon çalarken konuşma metni arka planda hazırlanır; açınca bekletmez.
        briefingJob = DailyCallBriefing.prefetch(app)

        startRinging()
        handler.postDelayed({ if (phase == CallPhase.RINGING) missed() }, 40_000L)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (phase == CallPhase.RINGING) reject() else hangUp()
            }
        })

        val callerName = DailyCallStore.getCallerName(this)
        setContent {
            CallScreen(
                callerName = callerName,
                phase = phase,
                status = status,
                seconds = seconds,
                energy = amplitude,
                onAccept = { accept() },
                onReject = { reject() },
                onSnooze = { snooze() },
                onMessage = { sendAsMessage() },
                onHangUp = { hangUp() }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Zaten açık bir arama varken yeni tetik gelirse yok say.
    }

    private fun showOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.statusBarColor = CallBg.toArgb()
        window.navigationBarColor = CallBg.toArgb()
    }

    // ---------- Çalma / titreşim ----------

    private fun startRinging() {
        try {
            val uri = RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ringtone = RingtoneManager.getRingtone(this, uri)?.apply {
                audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) isLooping = true
                play()
            }
        } catch (e: Exception) {
            // zil çalmazsa da ekran görünür
        }
        try {
            vibrator = getSystemService(Vibrator::class.java)
            vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 900, 700), 0))
        } catch (e: Exception) { }
    }

    private fun stopRinging() {
        try { ringtone?.stop() } catch (e: Exception) { }
        try { vibrator?.cancel() } catch (e: Exception) { }
        ringtone = null
        IncomingCallLauncher.cancelRingNotification(this)
    }

    // ---------- Düğmeler ----------

    private fun accept() {
        if (phase != CallPhase.RINGING) return
        stopRinging()
        handler.removeCallbacksAndMessages(null)
        phase = CallPhase.IN_CALL
        status = "Bağlanıyor…"
        recognizer = SpeechRecognizerManager(
            applicationContext,
            onResult = { text -> handleUser(text) },
            onAmplitude = { amplitude = it },
            onError = { onSilence() }
        )
        lifecycleScope.launch {
            while (isActive && !finished) {
                delay(1000)
                seconds++
            }
        }
        lifecycleScope.launch {
            delay(600)
            val text = try { briefingJob.await() } catch (e: Exception) { "Merhaba! Başka bir konuda yardımcı olmamı ister misin?" }
            if (finished) return@launch
            // Sohbetin devamında Jarvis ne anlattığını bilsin diye geçmişe işlenir.
            ConversationStore.append(applicationContext, "user", "Günlük bilgilendirme yap.")
            ConversationStore.append(applicationContext, "model", text)
            say(text) { listen() }
        }
    }

    private fun reject() {
        if (phase != CallPhase.RINGING) return
        stopRinging()
        finishCall()
    }

    private fun snooze() {
        if (phase != CallPhase.RINGING) return
        stopRinging()
        DailyCallScheduler.scheduleSnooze(this, 10)
        Toast.makeText(this, "10 dakika sonra tekrar arayacağım.", Toast.LENGTH_LONG).show()
        finishCall()
    }

    private fun sendAsMessage() {
        if (phase != CallPhase.RINGING) return
        stopRinging()
        val app = applicationContext
        val job = briefingJob
        DailyCallBriefing.scope.launch {
            val text = try { job.await() } catch (e: Exception) { return@launch }
            IncomingCallLauncher.postTextNotification(app, DailyCallStore.getCallerName(app), text)
        }
        Toast.makeText(this, "Özeti mesaj olarak bildirime gönderiyorum.", Toast.LENGTH_LONG).show()
        finishCall()
    }

    private fun missed() {
        if (phase != CallPhase.RINGING) return
        stopRinging()
        IncomingCallLauncher.postTextNotification(
            applicationContext, "Cevapsız arama", "${DailyCallStore.getCallerName(this)} seni aradı."
        )
        finishCall()
    }

    /** Kırmızı düğme: hemen kapatır. */
    private fun hangUp() {
        tts.stop()
        afterSpeech = null
        finishCall()
    }

    private fun finishCall() {
        if (finished) return
        finished = true
        phase = CallPhase.ENDED
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({ finish() }, 500)
    }

    // ---------- Konuşma ----------

    private fun say(text: String, then: (() -> Unit)? = null) {
        if (finished) return
        status = "Konuşuyor…"
        amplitude = 0.6f
        afterSpeech = then
        speechStarted = false
        val token = ++speakToken
        tts.speak(text)
        // Ses motoru geç açılırsa ya da hiç başlamazsa konuşma kilitlenmesin.
        handler.postDelayed({ if (token == speakToken && !speechStarted) onSpeechDone() }, 6000L)
    }

    private fun onSpeechDone() {
        val cb = afterSpeech
        afterSpeech = null
        amplitude = 0f
        cb?.invoke()
    }

    private fun listen() {
        if (finished || phase != CallPhase.IN_CALL) return
        status = "Seni dinliyor…"
        handler.postDelayed({
            if (!finished) recognizer?.startListening()
        }, 300L)
    }

    private fun onSilence() {
        if (finished || phase != CallPhase.IN_CALL) return
        silentRounds++
        when {
            closing -> farewell()
            silentRounds == 1 -> listen()
            else -> askClosing("Sesin gelmiyor.")
        }
    }

    private fun handleUser(text: String) {
        if (finished || phase != CallPhase.IN_CALL) return
        silentRounds = 0
        val norm = normalize(text)
        if (closing) {
            when {
                isYes(norm) -> { closing = false; say("Dinliyorum.") { listen() }; return }
                isGoodbye(norm) || norm.startsWith("hayır") || norm.startsWith("yok") -> { farewell(); return }
                else -> closing = false // yeni bir şey söyledi: normal komut gibi işle
            }
        } else if (isGoodbye(norm)) {
            askClosing("")
            return
        }
        status = "Düşünüyor…"
        lifecycleScope.launch {
            val reply = try {
                commandProcessor.process(text)
            } catch (e: Exception) {
                "Bir sorun oldu, tekrar söyler misin?"
            }
            if (!finished) say(reply) { listen() }
        }
    }

    private fun askClosing(prefix: String) {
        closing = true
        silentRounds = 0
        val ask = CLOSING_QUESTIONS.random()
        say(if (prefix.isBlank()) ask else "$prefix $ask") { listen() }
    }

    private fun farewell() {
        closing = false
        say(FAREWELLS.random()) { finishCall() }
    }

    private fun normalize(text: String): String =
        text.lowercase(Locale("tr")).replace(Regex("[^\\p{L}\\p{N} ]"), "").trim()

    private fun isYes(n: String): Boolean {
        val words = n.split(" ").filter { it.isNotBlank() }
        return words.size <= 3 && (n.startsWith("evet") || n == "var" || n.startsWith("var ") || n.contains("dinliyorum"))
    }

    private fun isGoodbye(n: String): Boolean {
        if (n in EXACT_BYE) return true
        val words = n.split(" ").filter { it.isNotBlank() }
        if (words.size > 5) return false
        return BYE_PHRASES.any { n.contains(it) }
    }

    // ---------- Yaşam döngüsü ----------

    override fun onDestroy() {
        finished = true
        handler.removeCallbacksAndMessages(null)
        stopRinging()
        try { tts.stop(); tts.shutdown() } catch (e: Exception) { }
        try { recognizer?.destroy() } catch (e: Exception) { }
        super.onDestroy()
    }

    companion object {
        private val EXACT_BYE = setOf(
            "tamam", "tamamdır", "kapat", "kapatabilirsin", "telefonu kapat", "aramayı kapat",
            "kapatalım", "hayır", "yok", "hayır yok", "hayır teşekkürler", "yok teşekkürler"
        )
        private val BYE_PHRASES = listOf(
            "görüşürüz", "hoşça kal", "hoşçakal", "sağ ol", "sağol", "teşekkür", "bu kadar",
            "başka bir şey yok", "hepsi bu", "iyi günler", "iyi akşamlar", "bay bay", "kolay gelsin"
        )
        private val CLOSING_QUESTIONS = listOf(
            "Tamam, kapatıyorum. Başka söylemek istediğin bir şey var mı?",
            "Peki, aramayı bitiriyorum. Kapatmadan önce başka söylemek istediğin bir şey var mı?",
            "Kapatıyorum, başka söylemek istediğin bir şey var mı?"
        )
        private val FAREWELLS = listOf(
            "Tamam, iyi günler. Görüşürüz.",
            "Peki, kolay gelsin. Görüşmek üzere.",
            "Anlaştık, iyi günler dilerim."
        )

    }
}

// ======================= Arayüz =======================

private enum class CallPhase { RINGING, IN_CALL, ENDED }

private val CallBg = Color(0xFF5B4552)
private val CallRed = Color(0xFFFF453A)
private val CallGreen = Color(0xFF30D158)

@Composable
private fun CallScreen(
    callerName: String,
    phase: CallPhase,
    status: String,
    seconds: Int,
    energy: Float,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onSnooze: () -> Unit,
    onMessage: () -> Unit,
    onHangUp: () -> Unit
) {
    val ringing = phase == CallPhase.RINGING
    val ended = phase == CallPhase.ENDED

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CallBg)
    ) {
        CallBlob(modifier = Modifier.fillMaxSize(), energy = if (ringing) 0.2f else energy)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(56.dp))
            Text(
                text = callerName,
                color = Color.White,
                fontSize = 34.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = when {
                    ringing -> "asistan"
                    ended -> "Arama bitti"
                    else -> String.format("%02d:%02d", seconds / 60, seconds % 60)
                },
                color = Color(0xB3FFFFFF),
                fontSize = 20.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
            if (!ringing && !ended && status.isNotBlank()) {
                Text(
                    text = status,
                    color = Color(0x99FFFFFF),
                    fontSize = 16.sp,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            Spacer(Modifier.weight(1f))

            if (ringing) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SmallAction(Icons.Filled.Alarm, "Anımsat", onSnooze)
                    SmallAction(Icons.Filled.Message, "Mesaj", onMessage)
                }
                Spacer(Modifier.height(36.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    RoundAction(CallRed, "Reddet", onReject, rotated = true)
                    RoundAction(CallGreen, "Kabul Et", onAccept, rotated = false)
                }
            } else if (!ended) {
                RoundAction(CallRed, "Kapat", onHangUp, rotated = true)
            }
        }
    }
}

@Composable
private fun SmallAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(26.dp))
        Text(label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun RoundAction(color: Color, label: String, onClick: () -> Unit, rotated: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(color)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (rotated) Icons.Filled.CallEnd else Icons.Filled.Call,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(34.dp)
            )
        }
        Text(label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 10.dp))
    }
}

/** Ekran görüntüsündeki gibi, ortada nefes alan mor leke ve çevresinde ince halkalar. */
@Composable
private fun CallBlob(modifier: Modifier, energy: Float) {
    val transition = rememberInfiniteTransition(label = "blob")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Restart),
        label = "phase"
    )
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height * 0.46f
        val base = size.minDimension * 0.34f
        val twoPi = (2.0 * PI).toFloat()
        val center = Offset(cx, cy)

        for (i in 1..3) {
            val r = base * (1.25f + i * 0.14f) * (1f + 0.02f * sin(phase * twoPi + i))
            drawCircle(color = Color(0x14FFFFFF), radius = r, center = center, style = Stroke(width = 2f))
        }

        val path = Path()
        val steps = 90
        for (k in 0..steps) {
            val a = k * twoPi / steps
            val wobble = 1f +
                0.07f * sin(3f * a + phase * twoPi) +
                0.05f * sin(5f * a - phase * twoPi * 2f) +
                energy * 0.10f * sin(7f * a + phase * twoPi * 3f)
            val r = base * wobble * (1f + energy * 0.12f)
            val x = cx + r * cos(a)
            val y = cy + r * sin(a) * 1.12f
            if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(
            path = path,
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF5E1156), Color(0xCC5B2A56), Color(0x005B4552)),
                center = center,
                radius = base * 1.25f
            )
        )
    }
}
