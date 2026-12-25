# Rehber Kalkanı

![Platform](https://img.shields.io/badge/Android-APK-3DDC84?logo=android&logoColor=white) [![Release](https://img.shields.io/github/v/release/yusufkenanalp2025-design/RehberKalkan?color=blue)](https://github.com/yusufkenanalp2025-design/RehberKalkan/releases/latest) [![Downloads](https://img.shields.io/github/downloads/yusufkenanalp2025-design/RehberKalkan/total?color=brightgreen)](https://github.com/yusufkenanalp2025-design/RehberKalkan/releases/latest) [![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

> İnternet izni olmayan, tamamen çevrimdışı çalışan gizlilik odaklı arama filtreleme (CallScreeningService) uygulaması. Rehberinizde kayıtlı olmayan bilinmeyen numaraları sessizce engeller.
>
> *Fully offline, privacy-first Android call screening app (CallScreeningService) with zero internet permission. Silently filters unknown callers not saved in your contacts.*

---

## Tek Tıkla İndir / Direct Download

| Dosya / File | Boyut / Size | İndirme / Download |
|---|---|---|
| `RehberKalkani-v1.0.apk` | 24.5 KB | **[İndir / Download](https://github.com/yusufkenanalp2025-design/RehberKalkan/releases/latest/download/RehberKalkani-v1.0.apk)** |

Tüm sürümler ve SHA-256 doğrulama özetleri için **[Releases (v1.0.0)](https://github.com/yusufkenanalp2025-design/RehberKalkan/releases/latest)** sayfasını ziyaret edebilirsiniz.

---

## Özellikler (TR)

- Sadece `READ_CONTACTS` ve `POST_NOTIFICATIONS` izinleri — **İnternet izni YOKTUR**
- Rehberde olmayan gelen aramaları otomatik algılama ve sessizce engelleme
- Tek dokunuşla korumayı açma/kapatma ve 1 saatlik geçici duraklatma
- Engellenen aramalar için yerel geçmiş kaydı ve sessiz bildirimler
- Ultra hafif (~25 KB) saf Java APK

## Features (EN)

- Only requires `READ_CONTACTS` and `POST_NOTIFICATIONS` — **NO Internet permission**
- Automatically screens and silently rejects unknown incoming calls
- One-tap toggle and 1-hour pause mode
- Local history log and silent notifications for blocked calls
- Ultra-lightweight (~25 KB) pure Java APK

---

## Kurulum (TR)

1. Yukarıdaki bağlantıdan `.apk` dosyasını telefonunuza indirin.
2. İndirilen dosyaya dokunun. Gerekirse **Bilinmeyen Uygulamaları Yükle** iznini açın.
3. Kurulumu tamamlayıp uygulamayı başlatın.

## Installation (EN)

1. Download the `.apk` file above onto your Android device.
2. Open the downloaded file and allow **Install unknown apps** if prompted.
3. Finish installation and launch the app.

## Kaynak Koddan Derleme / Build from Source

```powershell
# PowerShell (Android SDK + JDK gerektirir / requires Android SDK + JDK)
$env:KEYSTORE_PASSWORD = "your-keystore-password"
$env:KEY_PASSWORD = "your-key-password"
.\build.ps1
```

> **Güvenlik Notu / Security Note:** Hiçbir özel imza anahtarı (`.keystore` / `.jks`) veya parola bu depoda saklanmaz. / No private signing keys or passwords are stored in this repository.

---

## Lisans / License

[MIT License](LICENSE) — © 2026 [Yusuf Kenan Alp](https://github.com/yusufkenanalp2025-design)
