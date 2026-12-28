# Namaz

Türkiye odaklı Android uygulaması: namaz vakitleri, sesli hatırlatma, ibadet takibi, dualar ve dini günler. Kotlin ve Jetpack Compose ile yazıldı (minSdk 26, targetSdk 36). Güncel sürüm: **0.2.0 (deneme)**.

## Özellikler

| Bölüm | İçerik |
| --- | --- |
| Ana Sayfa | Şehre göre günün vakitleri ve kalan süre, günlük özet, rutinler, İyilik Çarkı |
| Dini Günler | 2026 ve 2027 takvimi, yaklaşan gün, ilgili dua ve hatırlatma |
| Hatırlatıcı | Vakit bazında bildirim, önceden haber verme, sesli okuma, dini gün, ibadet günlüğü ve kişisel rutin hatırlatmaları |
| İbadet | Beş vakit takibi, haftalık/aylık geçmiş, tespih, Kur’an ezberi (10 sure), dua kütüphanesi, namaz provası, abdest rehberi |
| Ayarlar | Sade kullanım, tanıtım, bildirim sesi |

**Sade kullanım:** Yaşlı kullanıcılar için büyük düğmeli, sesli ekran. Sesli komutlar yapay zekâ kullanmaz; Android’in konuşma tanıması metne çevirir, `VoiceCommands.kt` anahtar kelimelere bakar. Türkçe TTS ve Google uygulaması gerekir.

Namaz kayıtları, zikir sayıları ve rutinler yalnızca cihazda saklanır.

## Derleme

JDK 17+, Android SDK 36 ve Gradle 8.9+ gerekir (depoda Gradle wrapper yoktur).

```bash
gradle :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions, `main`, `feature/**` ve `fix/**` dallarına her gönderimde testleri çalıştırır ve APK’yı `namaz-debug-apk` adıyla 14 gün saklar.

## Vakit bildirimleri nasıl çalışır?

- Vakitler AlAdhan API’sinden (method 13, Diyanet **hesaplama yöntemi**) alınır ve şehir + tarih ile önbelleğe yazılır. Resmî Diyanet vakitleri değildir.
- Bugün ve yarın için alarm kurulur. WorkManager 12 saatte bir, ayrıca Yatsı alarmı planı yeniler. Ağ yoksa önbellekteki vakitler kullanılır.
- Yeniden başlatma, güncelleme ve saat değişikliğinde alarmlar internet beklenmeden önbellekten geri kurulur; ağ gelince yenilenir. İki günden uzun süre internetsiz kalınırsa yeni alarm kurulamaz.
- “Alarmlar ve hatırlatıcılar” izni varsa alarm tam dakikasında çalışır, yoksa birkaç dakika gecikebilir.
- `PrayerAnnouncementService` vakti iki kez sesli okur, en geç 45 saniyede kapanır. Telefon sessizdeyse veya görüşme varsa normal bildirim gelir.
- Xiaomi, Huawei, Oppo, Vivo ve Samsung’un pil kısıtları için `DeviceReliability.kt` izinleri denetler, marka ayar ekranını açar ve bildirimlerin gerçekten zamanında gelip gelmediğini ölçer (`AlarmHealth`). Marka ekran adresleri cihazda doğrulanmadı.

## Yayından önce kalanlar

- [ ] Gerçek cihaz testi: vakit bildirimi (Doze, yeniden başlatma, internetsiz), marka ayar ekranları, küçük ekran, büyük yazı boyutu, gece yarısı geçişi
- [ ] Vakitleri resmî Diyanet vakitleriyle karşılaştır, gerekirse kaynağı değiştir; “pilot veri” ibarelerini kaldır
- [ ] 2027 Kadir Gecesi, Hicri Yılbaşı, Aşure, Mevlid ve yıl sonu kandillerini resmî Diyanet listesiyle karşılaştır ([#1](https://github.com/caglar-yildiz/Namaz/issues/1)); 2028 tarihlerini ekle
- [ ] İmzalı sürüm derlemesi (AAB), sürüm numarası ve gizlilik politikası
- [ ] Google Play için `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` gerekçesi (zamanlı namaz hatırlatması)
- [ ] “Hafif kısa ton” için özgün ses dosyası; şu an sistem sesiyle aynı

## Fikirler

Kur’an Dinle, Cami Bul, ana ekran widget’ı, ilçe seçimi, yedekleme ve dışa aktarma.
