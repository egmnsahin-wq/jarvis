package com.jarvis.assistant.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import android.content.Intent
import android.os.Build
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import com.jarvis.assistant.commands.RemotePhoneController
import com.jarvis.assistant.service.RemoteCommandServerService
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.toMutableStateList
import androidx.compose.material.icons.filled.Close
import com.jarvis.assistant.data.Routine
import com.jarvis.assistant.data.RoutineAction
import com.jarvis.assistant.data.PreferencesManager
import com.jarvis.assistant.ui.theme.JarvisBlue
import com.jarvis.assistant.ui.theme.JarvisOrange
import com.jarvis.assistant.ui.theme.JarvisTextSecondary

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    var apiKey by remember { mutableStateOf(PreferencesManager.getApiKey(context)) }
    var groqApiKey by remember { mutableStateOf(PreferencesManager.getGroqApiKey(context)) }
    var openRouterApiKey by remember { mutableStateOf(PreferencesManager.getOpenRouterApiKey(context)) }
    var githubModelsApiKey by remember { mutableStateOf(PreferencesManager.getGithubModelsApiKey(context)) }
    var nvidiaApiKey by remember { mutableStateOf(PreferencesManager.getNvidiaApiKey(context)) }
    var showAdvancedProviders by remember {
        mutableStateOf(groqApiKey.isNotBlank() || openRouterApiKey.isNotBlank() || githubModelsApiKey.isNotBlank() || nvidiaApiKey.isNotBlank())
    }
    var geminiTestResult by remember { mutableStateOf("") }
    val geminiScope = rememberCoroutineScope()
    var whatsAppAssistant by remember { mutableStateOf(PreferencesManager.isWhatsAppAssistantEnabled(context)) }
    var youtubeApiKey by remember { mutableStateOf(PreferencesManager.getYoutubeApiKey(context)) }
    var spotifyClientId by remember { mutableStateOf(PreferencesManager.getSpotifyClientId(context)) }
    var spotifyClientSecret by remember { mutableStateOf(PreferencesManager.getSpotifyClientSecret(context)) }
    var aiProvider by remember { mutableStateOf(PreferencesManager.getAiProvider(context)) }
    var assistantName by remember { mutableStateOf(PreferencesManager.getAssistantName(context)) }
    var personality by remember { mutableStateOf(PreferencesManager.getPersonality(context)) }
    var tvIp by remember { mutableStateOf(PreferencesManager.getTvIp(context)) }
    var pcIp by remember { mutableStateOf(PreferencesManager.getPcIp(context)) }
    var phone1Name by remember { mutableStateOf(PreferencesManager.getRemotePhoneSlot(context, 1).name) }
    var phone1Ip by remember { mutableStateOf(PreferencesManager.getRemotePhoneSlot(context, 1).ip) }
    var phone2Name by remember { mutableStateOf(PreferencesManager.getRemotePhoneSlot(context, 2).name) }
    var phone2Ip by remember { mutableStateOf(PreferencesManager.getRemotePhoneSlot(context, 2).ip) }
    var phone3Name by remember { mutableStateOf(PreferencesManager.getRemotePhoneSlot(context, 3).name) }
    var phone3Ip by remember { mutableStateOf(PreferencesManager.getRemotePhoneSlot(context, 3).ip) }
    var remoteServerEnabled by remember { mutableStateOf(PreferencesManager.isRemoteServerEnabled(context)) }
    val routines = remember { PreferencesManager.getRoutines(context).toMutableStateList() }
    var newRoutineName by remember { mutableStateOf("") }
    var newRoutineTrigger by remember { mutableStateOf("") }
    var newActionType by remember { mutableStateOf("PLAY_SONG") }
    var newActionService by remember { mutableStateOf("spotify") }
    var newActionValue by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = JarvisBlue,
        unfocusedBorderColor = JarvisTextSecondary,
        focusedLabelColor = JarvisBlue,
        cursorColor = JarvisBlue
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Geri", tint = JarvisBlue)
            }
            Text(
                text = "Ayarlar",
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 26.sp),
                color = JarvisBlue
            )
        }

        Text(
            text = "Asistanın adı",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 24.dp, bottom = 8.dp)
        )
        OutlinedTextField(
            value = assistantName,
            onValueChange = { assistantName = it },
            placeholder = { Text("Jarvis") },
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Text(
            text = "Örneğin \"Tom\" yazarsan, arka planda \"Tom\" diyerek çağırman yeterli olur.",
            style = MaterialTheme.typography.labelSmall,
            color = JarvisTextSecondary,
            modifier = Modifier.padding(top = 4.dp)
        )

        Text(
            text = "Kişiliği",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 24.dp, bottom = 8.dp)
        )
        OutlinedTextField(
            value = personality,
            onValueChange = { personality = it },
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
            placeholder = { Text("Nasıl konuşsun, nasıl bir tavrı olsun...") }
        )

        Text(
            text = "Gemini API Anahtarı",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 24.dp, bottom = 8.dp)
        )
        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            placeholder = { Text("AIza...") }
        )
        Text(
            text = "Tek bu anahtar yeter, başka hiçbir anahtar gerekmez. Nasıl alınır:\n" +
                "1) Aşağıdaki düğmeye dokun, Google hesabınla giriş yap.\n" +
                "2) \"Create API key\" (API anahtarı oluştur) düğmesine dokun.\n" +
                "3) Çıkan AIza... ile başlayan anahtarı kopyalayıp yukarıya yapıştır ve en alttaki Kaydet'e bas.\n" +
                "Ücretsizdir, kart istemez.",
            style = MaterialTheme.typography.labelSmall,
            color = JarvisTextSecondary,
            modifier = Modifier.padding(top = 4.dp)
        )
        Row(modifier = Modifier.padding(top = 8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Button(
                onClick = {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://aistudio.google.com/apikey"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = JarvisBlue)
            ) { Text("Anahtar al", color = androidx.compose.ui.graphics.Color.Black) }
            Spacer(modifier = Modifier.width(8.dp))
            androidx.compose.material3.TextButton(
                enabled = apiKey.isNotBlank(),
                onClick = {
                    geminiTestResult = "Deneniyor..."
                    geminiScope.launch { geminiTestResult = com.jarvis.assistant.ai.GeminiClient.test(context, apiKey) }
                }
            ) { Text("Anahtarı test et", color = JarvisBlue) }
        }
        if (geminiTestResult.isNotBlank()) {
            Text(geminiTestResult, style = MaterialTheme.typography.labelSmall, color = JarvisTextSecondary)
        }

        androidx.compose.material3.TextButton(
            onClick = { showAdvancedProviders = !showAdvancedProviders },
            modifier = Modifier.padding(top = 20.dp)
        ) {
            Text(
                if (showAdvancedProviders) "▼ Yedek yapay zeka sağlayıcıları (gerekmez)" else "▶ Yedek yapay zeka sağlayıcıları (gerekmez)",
                color = JarvisBlue
            )
        }
        Text(
            text = "Gemini anahtarı tek başına yeterli. Çok yoğun kullanırsan, Gemini'nin ücretsiz günlük limiti dolunca devreye girecek yedekler eklemek istersen burayı aç.",
            style = MaterialTheme.typography.labelSmall,
            color = JarvisTextSecondary
        )
        if (showAdvancedProviders) {
        Text(
            text = "Groq API Anahtarı (alternatif, opsiyonel)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 24.dp, bottom = 8.dp)
        )
        OutlinedTextField(
            value = groqApiKey,
            onValueChange = { groqApiKey = it },
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            placeholder = { Text("gsk_...") }
        )
        Text(
            text = "console.groq.com/keys adresinden ücretsiz alabilirsin.",
            style = MaterialTheme.typography.labelSmall,
            color = JarvisTextSecondary,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )

        Text(
            text = "OpenRouter API Anahtarı (opsiyonel)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        OutlinedTextField(
            value = openRouterApiKey,
            onValueChange = { openRouterApiKey = it },
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            placeholder = { Text("sk-or-...") }
        )
        Text(
            text = "openrouter.ai/keys adresinden ücretsiz alabilirsin — birçok ücretsiz modele (görsel analiz dahil) tek anahtarla erişim sağlar.",
            style = MaterialTheme.typography.labelSmall,
            color = JarvisTextSecondary,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )

        Text(
            text = "GitHub Models Anahtarı (opsiyonel)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        OutlinedTextField(
            value = githubModelsApiKey,
            onValueChange = { githubModelsApiKey = it },
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            placeholder = { Text("github_pat_...") }
        )
        Text(
            text = "Ücretsiz, kart gerekmez. github.com/settings/personal-access-tokens/new adresinden \"Models: Read\" izinli bir token oluştur — GPT-4.1 mini çalışır, görsel analizi de destekler. Günlük limiti vardır.",
            style = MaterialTheme.typography.labelSmall,
            color = JarvisTextSecondary,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )

        Text(
            text = "NVIDIA API Anahtarı (opsiyonel)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        OutlinedTextField(
            value = nvidiaApiKey,
            onValueChange = { nvidiaApiKey = it },
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            placeholder = { Text("nvapi-...") }
        )
        Text(
            text = "build.nvidia.com adresinden ücretsiz hesap açıp API anahtarı al (nvapi- ile başlar). Ücretsiz başlangıç kredisi verir, sadece metin.",
            style = MaterialTheme.typography.labelSmall,
            color = JarvisTextSecondary,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )

        Text(
            text = "Ana Yapay Zeka",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Row {
            listOf("gemini" to "Gemini", "groq" to "Groq").forEach { (id, label) ->
                Button(
                    onClick = { aiProvider = id },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (aiProvider == id) JarvisOrange else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) { Text(label, color = if (aiProvider == id) androidx.compose.ui.graphics.Color.Black else MaterialTheme.colorScheme.onSurfaceVariant) }
                Spacer(modifier = Modifier.width(8.dp))
            }
        }
        Spacer(modifier = Modifier.width(4.dp))
        Row(modifier = Modifier.padding(top = 8.dp)) {
            listOf("openrouter" to "OpenRouter", "github" to "GitHub", "nvidia" to "NVIDIA").forEach { (id, label) ->
                Button(
                    onClick = { aiProvider = id },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (aiProvider == id) JarvisOrange else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) { Text(label, color = if (aiProvider == id) androidx.compose.ui.graphics.Color.Black else MaterialTheme.colorScheme.onSurfaceVariant) }
                Spacer(modifier = Modifier.width(8.dp))
            }
        }
        Text(
            text = "Hangisini seçersen o birincil olur. Girdiğin HER anahtar aktif olarak kullanılır — biri günlük limitine takılınca Jarvis otomatik olarak sıradaki dolu anahtara geçer (basit komutlarda hızlı sağlayıcılar, dosya/ekran analizi gibi ağır işlerde daha güçlü sağlayıcılar önceliklidir). Ne kadar çok anahtar girersen, gün boyu o kadar az sorun yaşarsın.",
            style = MaterialTheme.typography.labelSmall,
            color = JarvisTextSecondary,
            modifier = Modifier.padding(top = 4.dp)
        )
        val configuredCount = remember(groqApiKey, apiKey, openRouterApiKey, githubModelsApiKey, nvidiaApiKey) {
            listOf(apiKey, groqApiKey, openRouterApiKey, githubModelsApiKey, nvidiaApiKey).count { it.isNotBlank() }
        }
        Text(
            text = "Şu an $configuredCount / 5 sağlayıcı yapılandırılmış.",
            style = MaterialTheme.typography.labelSmall,
            color = if (configuredCount >= 2) JarvisBlue else JarvisOrange,
            modifier = Modifier.padding(top = 4.dp)
        )

        }

        Text(
            text = "Şarkı Çalma (opsiyonel)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 24.dp, bottom = 4.dp)
        )
        Text(
            text = "Bunları girmezsen \"bir şarkı aç\" dediğinde sadece ilgili uygulamada arama ekranı açılır, otomatik çalmaz.",
            style = MaterialTheme.typography.labelSmall,
            color = JarvisTextSecondary,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        OutlinedTextField(
            value = spotifyClientId,
            onValueChange = { spotifyClientId = it },
            colors = fieldColors,
            singleLine = true,
            placeholder = { Text("Spotify Client ID") },
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        )
        OutlinedTextField(
            value = spotifyClientSecret,
            onValueChange = { spotifyClientSecret = it },
            colors = fieldColors,
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            placeholder = { Text("Spotify Client Secret") },
            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
        )
        Text(
            text = "developer.spotify.com/dashboard adresinden ücretsiz bir uygulama oluşturup alabilirsin.",
            style = MaterialTheme.typography.labelSmall,
            color = JarvisTextSecondary,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        OutlinedTextField(
            value = youtubeApiKey,
            onValueChange = { youtubeApiKey = it },
            colors = fieldColors,
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            placeholder = { Text("YouTube Data API Anahtarı") },
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "console.cloud.google.com adresinden \"YouTube Data API v3\" için ücretsiz anahtar alabilirsin.",
            style = MaterialTheme.typography.labelSmall,
            color = JarvisTextSecondary,
            modifier = Modifier.padding(top = 4.dp)
        )

        Text(
            text = "Televizyon IP Adresi",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 24.dp, bottom = 8.dp)
        )
        OutlinedTextField(
            value = tvIp,
            onValueChange = { tvIp = it },
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            placeholder = { Text("192.168.1.50") }
        )
        Text(
            text = "TV'nin Ayarlar > Ağ menüsünden görebilirsin. İlk bağlantıda TV'de bir onay ekranı çıkacak.",
            style = MaterialTheme.typography.labelSmall,
            color = JarvisTextSecondary,
            modifier = Modifier.padding(top = 4.dp)
        )

        Text(
            text = "Bilgisayar IP Adresi",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 24.dp, bottom = 8.dp)
        )
        OutlinedTextField(
            value = pcIp,
            onValueChange = { pcIp = it },
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            placeholder = { Text("192.168.1.60") }
        )
        Text(
            text = "Bilgisayarında Jarvis Masaüstü uygulaması (JarvisMasaustu.exe) açık olmalı. Uygulamanın Ayarlar ekranında bilgisayarın IP adresi yazar; bu telefonun IP adresini de oradaki Telefonlar bölümüne eklemelisin.",
            style = MaterialTheme.typography.labelSmall,
            color = JarvisTextSecondary,
            modifier = Modifier.padding(top = 4.dp)
        )

        Text(
            text = "Diğer Telefonlar (en fazla 3)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 32.dp, bottom = 4.dp)
        )
        Text(
            text = "Her telefonda da bu uygulama kurulu olmalı ve Ayarlar'dan \"Bu cihazı uzaktan kontrole aç\" açılmalı. \"Samsung telefonda X aç\" gibi komutlarda bu isimleri kullanacaksın.",
            style = MaterialTheme.typography.labelSmall,
            color = JarvisTextSecondary,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        RemotePhoneRow(name = phone1Name, ip = phone1Ip, onNameChange = { phone1Name = it }, onIpChange = { phone1Ip = it }, fieldColors = fieldColors, label = "Telefon 1")
        RemotePhoneRow(name = phone2Name, ip = phone2Ip, onNameChange = { phone2Name = it }, onIpChange = { phone2Ip = it }, fieldColors = fieldColors, label = "Telefon 2")
        RemotePhoneRow(name = phone3Name, ip = phone3Ip, onNameChange = { phone3Name = it }, onIpChange = { phone3Ip = it }, fieldColors = fieldColors, label = "Telefon 3")

        Row(
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            modifier = Modifier.padding(top = 20.dp)
        ) {
            Switch(
                checked = remoteServerEnabled,
                onCheckedChange = { enabled ->
                    remoteServerEnabled = enabled
                    PreferencesManager.setRemoteServerEnabled(context, enabled)
                    val intent = Intent(context, RemoteCommandServerService::class.java)
                    if (enabled) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
                        else context.startService(intent)
                    } else {
                        intent.action = RemoteCommandServerService.ACTION_STOP
                        context.startService(intent)
                    }
                },
                colors = SwitchDefaults.colors(checkedThumbColor = JarvisOrange, checkedTrackColor = JarvisBlue)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Bu cihazı uzaktan kontrole aç",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Text(
            text = "Açarsan, yukarıdaki gibi bu cihazı BAŞKA bir Jarvis telefonundan kaydedip komut gönderebilirler (aynı Wi-Fi ağında).",
            style = MaterialTheme.typography.labelSmall,
            color = JarvisTextSecondary,
            modifier = Modifier.padding(top = 4.dp)
        )

        val myIp = remember { RemotePhoneController.localIp() }
        Text(
            text = if (myIp != null) "Bu telefonun IP adresi: $myIp  (diğer telefonda \"Telefon\" satırına bunu yaz)"
            else "IP adresi bulunamadı — Wi-Fi'ye bağlı olduğundan emin ol.",
            style = MaterialTheme.typography.labelMedium,
            color = JarvisBlue,
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            text = "İki telefon da AYNI Wi-Fi'de olmalı (misafir ağı/hotspot ve \"cihaz izolasyonu\" açık modemler engelleyebilir). Komut alan telefonda uygulamanın başka uygulamaların üzerinde açılabilmesi için aşağıdaki izni de ver.",
            style = MaterialTheme.typography.labelSmall,
            color = JarvisTextSecondary,
            modifier = Modifier.padding(top = 4.dp)
        )
        val canOverlay = android.provider.Settings.canDrawOverlays(context)
        Button(
            onClick = {
                context.startActivity(
                    Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:${context.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            },
            colors = ButtonDefaults.buttonColors(containerColor = JarvisBlue),
            modifier = Modifier.padding(top = 8.dp)
        ) { Text(if (canOverlay) "Üstte gösterme izni: AÇIK" else "Üstte gösterme iznini aç", color = androidx.compose.ui.graphics.Color.Black) }

        Text(
            text = "WhatsApp Mesaj Asistanı",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 32.dp, bottom = 4.dp)
        )
        Text(
            text = "WhatsApp'tan mesaj gelince \"Okumamı ister misin?\" diye sorar, okuduktan sonra \"Cevap göndermek ister misin?\" der ve söylediğini bildirimdeki Yanıtla ile gönderir. Bildirim erişimi izni gerekir. Jarvis uygulaması açıkken ya da arka plan dinleme açıkken çalışır.",
            style = MaterialTheme.typography.labelSmall,
            color = JarvisTextSecondary,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Switch(
                checked = whatsAppAssistant,
                onCheckedChange = { enabled ->
                    whatsAppAssistant = enabled
                    PreferencesManager.setWhatsAppAssistantEnabled(context, enabled)
                    val granted = androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
                    if (enabled && !granted) {
                        context.startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                },
                colors = SwitchDefaults.colors(checkedThumbColor = JarvisOrange, checkedTrackColor = JarvisBlue)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text("WhatsApp mesajlarını sesli sor", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
        }
        val listenerGranted = androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
        Text(
            text = if (listenerGranted) "Bildirim erişimi: AÇIK" else "Bildirim erişimi: KAPALI — anahtarı açınca açılan listeden Jarvis'e izin ver.",
            style = MaterialTheme.typography.labelSmall,
            color = if (listenerGranted) JarvisBlue else JarvisOrange,
            modifier = Modifier.padding(top = 4.dp)
        )

        Text(
            text = "Ekran Anlama",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 32.dp, bottom = 4.dp)
        )
        Text(
            text = "\"Ekranımda ne var\" gibi sorulara cevap verebilmesi için bir kerelik Erişilebilirlik izni gerekiyor (Android 11+). Sadece ekran görüntüsü alır, başka hiçbir şeye dokunmaz.",
            style = MaterialTheme.typography.labelSmall,
            color = JarvisTextSecondary,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Button(
            onClick = {
                context.startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS))
            },
            colors = ButtonDefaults.buttonColors(containerColor = JarvisBlue)
        ) {
            Text("Erişilebilirlik Ayarlarını Aç", color = androidx.compose.ui.graphics.Color.Black)
        }

        DailyCallSettingsSection()

        Text(
            text = "Özel Senaryolar",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 32.dp, bottom = 4.dp)
        )
        Text(
            text = "Bir tetikleyici cümle söylediğinde birden fazla şeyi birden yapsın — örn. \"çalışma ortamını ayarla\" dediğinde bir şarkı çalsın ve bir uygulama açsın.",
            style = MaterialTheme.typography.labelSmall,
            color = JarvisTextSecondary,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        routines.forEachIndexed { index, routine ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "\"${routine.trigger}\" -> ${routine.name}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = routine.actions.joinToString(" + ") {
                            when (it.type) {
                                "PLAY_SONG" -> "${if (it.service == "youtube") "YouTube" else "Spotify"}: ${it.value}"
                                "PC_OPEN_APP" -> "PC'de Aç: ${it.value}"
                                else -> "Aç: ${it.value}"
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = JarvisTextSecondary
                    )
                }
                IconButton(onClick = {
                    routines.removeAt(index)
                    PreferencesManager.setRoutines(context, routines.toList())
                }) {
                    Icon(Icons.Filled.Close, contentDescription = "Sil", tint = JarvisTextSecondary)
                }
            }
        }

        OutlinedTextField(
            value = newRoutineTrigger,
            onValueChange = { newRoutineTrigger = it },
            colors = fieldColors,
            singleLine = true,
            placeholder = { Text("Tetikleyici cümle, örn. çalışma ortamını ayarla") },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        )
        OutlinedTextField(
            value = newRoutineName,
            onValueChange = { newRoutineName = it },
            colors = fieldColors,
            singleLine = true,
            placeholder = { Text("Senaryo adı, örn. Çalışma Modu") },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        )

        Text(
            text = "Eylem",
            style = MaterialTheme.typography.labelSmall,
            color = JarvisTextSecondary,
            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
        )
        Row {
            Button(
                onClick = { newActionType = "PLAY_SONG" },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (newActionType == "PLAY_SONG") JarvisOrange else MaterialTheme.colorScheme.surfaceVariant
                )
            ) { Text("Şarkı Çal", color = if (newActionType == "PLAY_SONG") androidx.compose.ui.graphics.Color.Black else MaterialTheme.colorScheme.onSurfaceVariant) }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = { newActionType = "OPEN_APP" },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (newActionType == "OPEN_APP") JarvisOrange else MaterialTheme.colorScheme.surfaceVariant
                )
            ) { Text("Uygulama Aç", color = if (newActionType == "OPEN_APP") androidx.compose.ui.graphics.Color.Black else MaterialTheme.colorScheme.onSurfaceVariant) }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = { newActionType = "PC_OPEN_APP" },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (newActionType == "PC_OPEN_APP") JarvisOrange else MaterialTheme.colorScheme.surfaceVariant
                )
            ) { Text("PC'de Aç", color = if (newActionType == "PC_OPEN_APP") androidx.compose.ui.graphics.Color.Black else MaterialTheme.colorScheme.onSurfaceVariant) }
        }

        if (newActionType == "PLAY_SONG") {
            Row(modifier = Modifier.padding(top = 8.dp)) {
                Button(
                    onClick = { newActionService = "spotify" },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (newActionService == "spotify") JarvisBlue else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) { Text("Spotify", color = if (newActionService == "spotify") androidx.compose.ui.graphics.Color.Black else MaterialTheme.colorScheme.onSurfaceVariant) }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { newActionService = "youtube" },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (newActionService == "youtube") JarvisBlue else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) { Text("YouTube", color = if (newActionService == "youtube") androidx.compose.ui.graphics.Color.Black else MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }

        OutlinedTextField(
            value = newActionValue,
            onValueChange = { newActionValue = it },
            colors = fieldColors,
            singleLine = true,
            placeholder = { Text(if (newActionType == "PLAY_SONG") "Şarkı/sanatçı adı" else "Uygulama adı") },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        )

        Button(
            onClick = {
                if (newRoutineTrigger.isNotBlank() && newRoutineName.isNotBlank() && newActionValue.isNotBlank()) {
                    val action = RoutineAction(
                        type = newActionType,
                        value = newActionValue.trim(),
                        service = if (newActionType == "PLAY_SONG") newActionService else ""
                    )
                    routines.add(Routine(name = newRoutineName.trim(), trigger = newRoutineTrigger.trim(), actions = listOf(action)))
                    PreferencesManager.setRoutines(context, routines.toList())
                    newRoutineName = ""; newRoutineTrigger = ""; newActionValue = ""
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = JarvisBlue),
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
        ) {
            Text("Senaryo Ekle", color = androidx.compose.ui.graphics.Color.Black)
        }
        Text(
            text = "Birden fazla eylem eklemek istersen, aynı tetikleyici cümleyle ikinci bir senaryo daha eklemen yeterli — ikisi de aynı anda çalışır.",
            style = MaterialTheme.typography.labelSmall,
            color = JarvisTextSecondary,
            modifier = Modifier.padding(top = 4.dp)
        )

        PeopleSettingsSection(fieldColors)

        Button(
            onClick = {
                PreferencesManager.setAssistantName(context, assistantName.ifBlank { PreferencesManager.DEFAULT_NAME })
                PreferencesManager.setPersonality(context, personality.ifBlank { PreferencesManager.DEFAULT_PERSONALITY })
                PreferencesManager.setApiKey(context, apiKey)
                PreferencesManager.setGroqApiKey(context, groqApiKey)
                PreferencesManager.setOpenRouterApiKey(context, openRouterApiKey)
                PreferencesManager.setGithubModelsApiKey(context, githubModelsApiKey)
                PreferencesManager.setNvidiaApiKey(context, nvidiaApiKey)
                PreferencesManager.setAiProvider(context, aiProvider)
                PreferencesManager.setYoutubeApiKey(context, youtubeApiKey)
                PreferencesManager.setSpotifyClientId(context, spotifyClientId)
                PreferencesManager.setSpotifyClientSecret(context, spotifyClientSecret)
                PreferencesManager.setTvIp(context, tvIp)
                PreferencesManager.setPcIp(context, pcIp)
                PreferencesManager.setRemotePhoneSlot(context, 1, phone1Name, phone1Ip)
                PreferencesManager.setRemotePhoneSlot(context, 2, phone2Name, phone2Ip)
                PreferencesManager.setRemotePhoneSlot(context, 3, phone3Name, phone3Ip)
                saved = true
            },
            colors = ButtonDefaults.buttonColors(containerColor = JarvisOrange),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 32.dp)
        ) {
            Text("Kaydet", color = androidx.compose.ui.graphics.Color.Black)
        }

        if (saved) {
            Text(
                text = "Kaydedildi.",
                style = MaterialTheme.typography.bodyMedium,
                color = JarvisBlue,
                modifier = Modifier.padding(top = 12.dp)
            )
        }
    }
}

@Composable
private fun RemotePhoneRow(
    name: String,
    ip: String,
    onNameChange: (String) -> Unit,
    onIpChange: (String) -> Unit,
    fieldColors: androidx.compose.material3.TextFieldColors,
    label: String
) {
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                colors = fieldColors,
                singleLine = true,
                placeholder = { Text(label) },
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedTextField(
                value = ip,
                onValueChange = onIpChange,
                colors = fieldColors,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                placeholder = { Text("192.168.1.xx") },
                modifier = Modifier.weight(1f)
            )
        }
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            androidx.compose.material3.TextButton(
                enabled = ip.isNotBlank(),
                onClick = {
                    status = "Deneniyor..."
                    scope.launch { status = RemotePhoneController.ping(ip) }
                }
            ) { Text("Bağlantıyı test et", color = JarvisBlue) }
            if (status.isNotBlank()) {
                Text(status, style = MaterialTheme.typography.labelSmall, color = JarvisTextSecondary)
            }
        }
    }
}
