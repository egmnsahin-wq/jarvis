# Jarvis — Kişisel Sesli Asistan (Android)

Tablet ve telefonda çalışan, tamamen ücretsiz araçlarla yapılmış Jarvis tarzı sesli asistan.

## Özellikler
- 🎙️ **Push-to-talk** ses girişi (Android'in yerleşik SpeechRecognizer'ı — ücretsiz)
- 🔊 **Doğal sesli çıkış** (cihazın Google TTS motoru, en yüksek kaliteli Türkçe ses otomatik seçilir)
- 🧠 **Akıllı sohbet / soru-cevap** (Gemini API — ücretsiz kota)
- ☀️ **Hava durumu** (Open-Meteo — key gerektirmez, tamamen ücretsiz)
- ⏰ **Saat, alarm, sayaç** (cihazın kendi Saat uygulamasına entegre)
- 📞 **Telefon kontrolü**: rehberden arama, SMS gönderme, uygulama açma
- 🏠 **Ev otomasyonu altyapısı**: henüz bir platform seçilmedi, webhook tabanlı genel bir yapı hazır (Home Assistant / Tuya / Google Home ile kolayca doldurulabilir)
- 🎨 Koyu tema, mavi/turuncu vurgulu Iron-Man esintili arayüz, animasyonlu ses halkası

## Kurulum

### 1. Projeyi Android Studio'da aç
`File > Open` ile bu klasörü (`JarvisAssistant`) seç. Gradle sync otomatik başlayacaktır (ilk açılışta internet gerekir, Gradle dosyalarını indirir).

### 2. Gemini API key ekle
1. https://aistudio.google.com/app/apikey adresinden ücretsiz bir API key al.
2. Proje kök dizinindeki `local.properties.example` dosyasını `local.properties` olarak kopyala (aynı klasöre).
3. İçindeki `GEMINI_API_KEY=` satırına kendi key'ini yapıştır.
4. `sdk.dir=` satırını kendi Android SDK yoluna göre düzenle (Android Studio genelde bunu otomatik ekler, elle eklemen gerekmeyebilir).

> `local.properties` git'e eklenmez / paylaşılmaz — key'in güvende kalır.

### 3. Çalıştır
Bir tablet/telefon bağla (veya emülatör aç) ve ▶️ Run'a bas. İlk açılışta mikrofon, telefon, SMS, rehber, konum ve bildirim izinleri istenecek — Jarvis'in ilgili özellikleri çalışması için hepsini onayla.

## Kod Yapısı
```
app/src/main/java/com/jarvis/assistant/
├── MainActivity.kt              # Giriş noktası, izin yönetimi
├── ui/
│   ├── theme/                   # Renkler, tipografi, Compose teması
│   ├── components/VoiceRing.kt  # Animasyonlu ses halkası
│   └── screens/HomeScreen.kt    # Ana ekran
├── data/JarvisViewModel.kt      # Durum yönetimi, akışı bağlar
├── speech/
│   ├── SpeechRecognizerManager.kt  # Ses -> metin (STT)
│   └── TextToSpeechManager.kt      # Metin -> ses (TTS)
├── ai/GeminiClient.kt           # Açık uçlu sohbet için Gemini API
└── commands/
    ├── CommandProcessor.kt      # Gelen metni doğru komuta yönlendirir
    ├── WeatherService.kt        # Open-Meteo hava durumu
    ├── PhoneController.kt       # Arama / SMS / uygulama açma
    ├── AlarmController.kt       # Alarm / sayaç (Saat uygulamasına devrediyor)
    └── SmartHomeController.kt   # Ev otomasyonu altyapısı (webhook tabanlı)
```

## Nasıl Genişletilir?

### Yeni sesli komut eklemek
`CommandProcessor.process()` içine yeni bir `text.contains("...")` bloğu eklemen yeterli. Sırası önemli: en spesifik komutlar Gemini fallback'inden önce gelmeli.

### Ev otomasyonunu bağlamak
Bir platform seçtiğinde (`Home Assistant`, `Tuya`, `Google Home`/IFTTT vb.), `SmartHomeController.registerDevice(...)` ile cihazları webhook URL'leriyle kaydet. Örnek:
```kotlin
SmartHomeController.registerDevice(
    SmartHomeController.Device(
        name = "salon lambası",
        onUrl = "http://homeassistant.local:8123/api/webhook/salon_on",
        offUrl = "http://homeassistant.local:8123/api/webhook/salon_off"
    )
)
```
Home Assistant seçersen, doğrudan REST API + access token kullanan özel bir istemciye geçmek daha güçlü olur — istersen bir sonraki adımda onu da ekleyebiliriz.

### Daha da doğal ses (opsiyonel, ileride)
Şu an cihazın yerleşik Google TTS'i kullanılıyor (tamamen ücretsiz, sınırsız). Daha da insansı ses istersen Google Cloud Text-to-Speech'in WaveNet/Neural2 sesleri var ama aylık ücretsiz kotası sınırlı (ilk ~1 milyon karakter/ay ücretsiz) — `TextToSpeechManager`'ı Cloud TTS REST çağrısıyla değiştirerek eklenebilir.

## Bilinen Sınırlamalar / Notlar
- Push-to-talk kullanıldığı için sürekli dinleme ("Jarvis" diyerek uyandırma) yok — istersen sonra `RECORD_AUDIO` + arka plan servisiyle wake-word desteği ekleyebiliriz.
- SMS gönderimi Android 6+'da runtime izin ister; bazı cihazlarda varsayılan SMS uygulaması olmayan cihazlarda kısıtlı çalışabilir.
- Konum, hava durumu için `getLastKnownLocation` kullanıyor (basit/pilsiz); daha hassas konum için `FusedLocationProviderClient` eklenebilir.
- Ev otomasyonu şu an "boş" — cihaz eklemeden komut verirsen Jarvis bunu söyler.

## Haber paneli (el hareketi + dokunma + ses)
- Ana ekranda sol üstteki gazete simgesi ya da "haberleri göster" ile açılır.
- **El hareketi** (panelde el simgesi → kamera izni): açık el sağdan sola = sonraki, soldan sağa = önceki,
  işaret parmağını kameraya yaklaştır = detay, geri çek = listeye dön. Ön/arka kamera düğmesi vardır.
- **Dokunma**: kartları kaydır, karta dokun = detay, arama kutusu ve konu çipleri.
- **Ses**: "sonraki", "önceki", "detay", "3. haber", "oku", "ekonomi haberlerini ara", "kapat".
- El modeli ilk kullanımda internetten indirilir (veya `app/src/main/assets/hand_landmarker.task` olarak koyabilirsin).

## v24 değişiklikleri
- **WhatsApp mesaj asistanı** (Ayarlar'dan aç + Bildirim erişimi izni): gelen mesajda "okumamı ister misin?" → okur → "cevap göndermek ister misin?" → söylediğini bildirimdeki Yanıtla ile yollar.
- **Ücretsiz limit**: tüm sağlayıcıların limiti dolarsa "ücretsiz kullanım limitime takıldım, sonra tekrar konuşmak isterim" der.
- **Konuşma geçmişi** diske kaydedilir (300 mesaj), yapay zekaya son 60 mesaj/14 bin karakter gider.
- Mistral/Cerebras yerine **GitHub Models** ve **NVIDIA NIM** eklendi.
- Eşleştirme: HTTP engeli (cleartext) kaldırıldı, IP gösterimi ve "Bağlantıyı test et" eklendi.
- Mikrofon: ses tanıma servisi görünürlüğü, izin kontrolleri ve hata döngüsü düzeltildi.

## v25 değişiklikleri
- **Tek Gemini anahtarı yeter**: Ayarlar'da adım adım "Anahtar al" rehberi ve "Anahtarı test et" düğmesi var; diğer sağlayıcılar "Yedek" bölümüne taşındı (kapalı gelir).
- **Gemini model adı otomatik**: Google eski modelleri kapattığı için model sabit değil; çalışanı bulur, limit/404'te sıradakine geçer, gerekirse Google'ın model listesinden seçer.
- **Yapay zeka önce**: her cümle önce yapay zekaya gider (doğal dil); internet/anahtar yoksa kural tabanlı komutlar yedek çalışır.
- **Doğal ve değişken cevaplar**; hata olunca yapay zeka hatayı kendi cümleleriyle sade anlatır. "Durumunu kontrol et" diyince kendi kendini tarar.
- **WhatsApp'ta "X'e şunu yaz"**: Erişilebilirlik izni açıksa Gönder tuşuna kendisi basar.

## v26: Windows sürümü
`windows/` klasöründe Jarvis Masaüstü uygulaması var (Python/tkinter). GitHub Actions "Build Windows" çalışması `JarvisMasaustu.exe` üretir. Ayrıntı: `windows/README.md`.
Not: telefondaki "bilgisayar komutları" önceden olmayan `jarvis_pc_agent.py` dosyasını bekliyordu; artık Masaüstü uygulaması bu protokolü (port 8766) karşılıyor.

## v27: HUD arayüzü + canlı kamera
- Ana ekran yenilendi: parçacıklı orb, dinleme dalgası paneli, sohbet paneli, dosya paneli, üstte pil/RAM/bağlantı/saat çubuğu, altta 4 butonlu bar.
- Tablet (yatay, 840dp+): 3 sütunlu düzen. Telefon/dikey: orb ortada, kamera sürüklenebilir küçük pencere, sohbet ve dosya alttan açılan kartlar.
- Canlı kamera: panelden soru yaz (boş bırakırsan "ne görüyorsun?") veya "Jarvis, kameradan bak, bu ne?" de. Tek kare çekilir, mevcut vision hattına (Gemini/OpenRouter/GitHub) gider.
- Dosya panelinde "Fotoğraf" seçeneği: galeriden fotoğraf seçip analiz ettirir.
- Yeni dosyalar: ui/components/HudKit.kt, ParticleOrb.kt, LiveCameraPanel.kt, commands/CameraAskController.kt

## v28
- **Sesli okuma temizliği:** emoji, yüz ifadeleri (:) ;) <3), markdown işaretleri, bağlantılar ve kod blokları artık sesli okunmuyor (speech/SpeechSanitizer.kt). Ekranda yazı aynen kalır.
- **Sürekli sohbet:** ana ekrandaki "Sürekli sohbet" anahtarı açıkken cevap bitince mikrofon kendiliğinden açılır. "Dur", "yeter", "sohbeti bitir" ya da iki kez ses duyulmaması kapatır. Konuşurken mikrofona basarsan Jarvis susar.
- **Gemini sayacı:** üst çubukta bugünkü başarılı Gemini isteği sayısı (yıldız simgesi). Günlük sayım Pasifik saatine göre sıfırlanır, Google'ın kota sıfırlamasıyla aynı.
- **Kamera:** panelde Oku / Çevir / Anlat düğmeleri.
- **Kod yazma:** "Jarvis, python ile ... yapan kod yaz". Kod Download/Jarvis klasörüne doğru uzantıyla kaydedilir, panoya kopyalanır, sohbet panelinde gösterilir; sesli olarak yalnızca açıklama okunur. "Bunu şöyle değiştir" dersen önceki kodu günceller.
- **Dosya analizi:** PDF (ilk 4 sayfa, vision ile), Word (.docx) ve fotoğraflar da okunur.
- **Hızlı erişim:** bildirim paneli düğmesi (Jarvis), ana ekran widget'ı (Jarvis) ve uygulama simgesine uzun basınca "Dinle" kısayolu; üçü de uygulamayı açıp hemen dinletir.

## v29
- **Kayıtsız arayanı rehbere kaydet:** "Son arayan kayıtsız numarayı Ahmet diye kaydet". Arama geçmişindeki rehberde olmayan en son numarayı bulur, rehbere ekler ve numarayı söyler. Yeni izin: Kişiler (yazma).
- **Video biriktir ve gönder:** YouTube/Instagram/TikTok'ta Paylaş > "Jarvis'e kaydet" bağlantıyı listeye ekler (uygulamadan çıkmadan). "Kaydettiğim videoları Ali'ye gönder" bekleyenleri tek WhatsApp mesajında yollar (en fazla 15, gerisi sıradaki gönderime kalır). "Kaç video biriktirdim", "video listesini temizle" de çalışır.
- **Harcama defteri:** "Markette 250 lira harcadım" kaydeder, "bu hafta ne kadar harcadım" kategorilere göre özet verir. Veriler yalnızca cihazda durur.
- **Masa modu:** ana ekrandaki anahtar; tam ekran büyük saat, pil/bağlantı bilgisi, ekran açık kalır, orba dokununca Jarvis dinler, saate dokununca çıkılır.

## Jarvis Seni Arasın (v30)

Ayarlar > "Jarvis Seni Arasın" bölümünden açılır. Seçtiğin saatlerde telefon iPhone tarzı bir
"gelen arama" ekranıyla çalar (kilit ekranında da açılır).

- **Kabul Et:** Jarvis seçtiğin konuları (hava durumu, takvim, yapılacaklar ve hatırlatıcılar, haberler,
  dolar/euro, pil) doğal bir konuşmayla anlatır, sonra seni dinler ve söylediklerine cevap verir
  (uygulamadaki tüm sesli komutlar çalışır).
- Konuşmayı bitirmek için "tamam", "sağ ol", "görüşürüz", "hayır" gibi bir şey söylediğinde Jarvis
  "Kapatıyorum, başka söylemek istediğin bir şey var mı?" diye sorar. "Hayır" ya da sessizlik olursa kapatır,
  başka bir şey söylersen devam eder. Kırmızı Kapat düğmesi hemen kapatır.
- **Reddet:** aramayı kapatır. **Anımsat:** 10 dakika sonra tekrar arar. **Mesaj:** özeti bildirim olarak gönderir.
- Kimse açmazsa 40 saniye sonra "Cevapsız arama" bildirimi bırakır.
- Gerçek bir şebeke araması değildir, uygulamanın kendi ekranıdır; bu yüzden tamamen ücretsizdir.
- İlk kullanımda Ayarlar'daki üç izin satırını (diğer uygulamaların üzerinde göster, tam ekran bildirim,
  tam zamanında alarm) açman gerekir. "Şimdi test et" düğmesiyle denenebilir.
