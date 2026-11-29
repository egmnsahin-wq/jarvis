package com.jarvis.assistant.ui.screens

import android.app.NotificationManager
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.jarvis.assistant.call.DailyCallScheduler
import com.jarvis.assistant.call.IncomingCallActivity
import com.jarvis.assistant.data.DailyCallStore
import com.jarvis.assistant.ui.theme.JarvisBlue
import com.jarvis.assistant.ui.theme.JarvisOrange
import com.jarvis.assistant.ui.theme.JarvisTextSecondary

/**
 * Ayarlar > "Jarvis Seni Arasın": hangi saatlerde arayacağı, neleri anlatacağı, arayan adı,
 * ve gerekli izinlerin durumu. Değişiklikler anında kaydedilir (alttaki Kaydet düğmesi gerekmez).
 */
@Composable
fun DailyCallSettingsSection() {
    val context = LocalContext.current

    var enabled by remember { mutableStateOf(DailyCallStore.isEnabled(context)) }
    var callerName by remember { mutableStateOf(DailyCallStore.getCallerName(context)) }
    var customNote by remember { mutableStateOf(DailyCallStore.getCustomNote(context)) }
    val times = remember { DailyCallStore.getTimes(context).toMutableStateList() }
    val topics = remember { mutableStateOf(DailyCallStore.getTopics(context)) }

    // Ayar ekranından izin verip dönünce durum yazıları yenilensin.
    var resumeTick by remember { mutableIntStateOf(0) }
    val activity = context as? ComponentActivity
    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer) }
    }
    val overlayOk = remember(resumeTick) { Settings.canDrawOverlays(context) }
    val exactOk = remember(resumeTick) { DailyCallScheduler.canScheduleExact(context) }
    val fullScreenOk = remember(resumeTick) { canUseFullScreenIntent(context) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = JarvisBlue,
        unfocusedBorderColor = JarvisTextSecondary,
        focusedLabelColor = JarvisBlue,
        cursorColor = JarvisBlue
    )
    val switchColors = SwitchDefaults.colors(checkedThumbColor = JarvisOrange, checkedTrackColor = JarvisBlue)

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Jarvis Seni Arasın",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 32.dp, bottom = 4.dp)
        )
        Text(
            text = "Seçtiğin saatlerde Jarvis seni arıyormuş gibi telefonun çalar. Kabul Et'e basınca hava durumu, " +
                "yapılacaklar gibi seçtiğin konuları anlatır; sonra seninle konuşabilirsin. " +
                "Bu gerçek bir şebeke araması değil, uygulamanın kendi arama ekranıdır, tamamen ücretsizdir.",
            style = MaterialTheme.typography.labelSmall,
            color = JarvisTextSecondary,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(
                checked = enabled,
                onCheckedChange = { on ->
                    enabled = on
                    DailyCallStore.setEnabled(context, on)
                    if (on) DailyCallScheduler.scheduleAll(context) else DailyCallScheduler.cancelAll(context)
                },
                colors = switchColors
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text("Günlük arama açık", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
        }

        OutlinedTextField(
            value = callerName,
            onValueChange = {
                callerName = it
                DailyCallStore.setCallerName(context, it)
            },
            label = { Text("Arama ekranında görünecek ad") },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        )

        Text(
            text = "Arama saatleri",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
        )
        if (times.isEmpty()) {
            Text("Henüz saat eklenmedi.", style = MaterialTheme.typography.labelSmall, color = JarvisTextSecondary)
        }
        times.forEach { time ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(time, style = MaterialTheme.typography.titleMedium, color = JarvisBlue)
                IconButton(onClick = {
                    DailyCallScheduler.cancelTime(context, time)
                    DailyCallStore.removeTime(context, time)
                    times.remove(time)
                }) {
                    Icon(Icons.Filled.Close, contentDescription = "Saati sil", tint = JarvisOrange)
                }
            }
        }
        Button(
            onClick = {
                TimePickerDialog(context, { _, hour, minute ->
                    val label = DailyCallStore.formatTime(hour, minute)
                    if (!times.contains(label)) {
                        DailyCallStore.addTime(context, hour, minute)
                        times.clear()
                        times.addAll(DailyCallStore.getTimes(context))
                        if (enabled) DailyCallScheduler.scheduleNext(context, label, 0L)
                    }
                }, 8, 0, true).show()
            },
            colors = ButtonDefaults.buttonColors(containerColor = JarvisBlue),
            modifier = Modifier.padding(top = 4.dp)
        ) { Text("Saat ekle", color = Color.Black) }

        Text(
            text = "Neler anlatsın?",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 20.dp, bottom = 4.dp)
        )
        DailyCallStore.ALL_TOPICS.forEach { (key, label) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = key in topics.value,
                    onCheckedChange = { on ->
                        DailyCallStore.setTopic(context, key, on)
                        topics.value = DailyCallStore.getTopics(context)
                    },
                    colors = switchColors
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
            }
        }

        OutlinedTextField(
            value = customNote,
            onValueChange = {
                customNote = it
                DailyCallStore.setCustomNote(context, it)
            },
            label = { Text("Her aramaya eklenecek not (isteğe bağlı)") },
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        )

        Text(
            text = "Aramanın kilit ekranında da açılması için",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 20.dp, bottom = 4.dp)
        )
        PermissionRow(
            ok = overlayOk,
            label = "Diğer uygulamaların üzerinde göster",
            onFix = {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        )
        PermissionRow(
            ok = fullScreenOk,
            label = "Tam ekran bildirim",
            onFix = {
                if (Build.VERSION.SDK_INT >= 34) {
                    context.startActivity(
                        Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:${context.packageName}"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
        )
        PermissionRow(
            ok = exactOk,
            label = "Tam zamanında alarm",
            onFix = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.startActivity(
                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
        )

        Button(
            onClick = {
                context.startActivity(
                    Intent(context, IncomingCallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            },
            colors = ButtonDefaults.buttonColors(containerColor = JarvisOrange),
            modifier = Modifier.padding(top = 16.dp)
        ) { Text("Şimdi test et", color = Color.Black) }
    }
}

@Composable
private fun PermissionRow(ok: Boolean, label: String, onFix: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = (if (ok) "AÇIK  " else "KAPALI  ") + label,
            style = MaterialTheme.typography.labelSmall,
            color = if (ok) JarvisBlue else JarvisOrange
        )
        if (!ok) {
            Button(
                onClick = onFix,
                colors = ButtonDefaults.buttonColors(containerColor = JarvisBlue)
            ) { Text("İzin ver", color = Color.Black) }
        }
    }
}

private fun canUseFullScreenIntent(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < 34) return true
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    return nm.canUseFullScreenIntent()
}
