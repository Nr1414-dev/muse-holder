# Muse Holder — MVP

Aplikasi Android sederhana untuk menyimpan banyak akun Muse dalam 1 aplikasi.
Bahasa UI: Indonesia. Tema gelap, mengikuti tampilan di screenshot referensi
(tanpa menyalin data orang lain dari screenshot itu).

- **Nama app:** Muse Holder
- **Package:** `com.museholder.app`
- **Teknologi:** Kotlin, Gradle (Kotlin DSL), Jetpack Compose + Material3
- **minSdk 24, targetSdk 34, compileSdk 34**
- **Versi MVP:** 1.0.0-mvp (versionCode 1)
- **Versi v1.1:** 1.1.0 (versionCode 2) — perbaikan layar hitam WebView, lihat
  bagian "v1.1" di bawah.

## Fitur MVP — hanya ini

1. **List akun, maks 10 akun.** Tampil "X/10 akun" di atas list.
2. **Tambah Akun:** dialog isi Nama tampilan + Email. Disimpan lokal.
   Saat pertama dibuka, list berisi **2 akun CONTOH** yang jelas ditandai
   `CONTOH` dan bisa dihapus:
   - Muse Utama — muse.utama@contoh.id
   - Muse Kedua — muse.kedua@contoh.id
3. **Buka Akun:** membuka `WebViewActivity` ke https://muse.ai.
   WebView memakai direktori data terpisah per akun
   (`WebView.setDataDirectorySuffix`, API 28+) supaya sesi tiap akun
   terisolasi. Kalau WebView gagal / login ditolak Muse, tampil pesan
   jelas di dalam app, aplikasi tidak crash.
4. **Edit:** ubah nama / email akun yang ada.
5. **Hapus:** ada konfirmasi dulu, lalu akun + datanya dihapus.
6. **Refresh:** memuat ulang dari penyimpanan dan memperbarui waktu
   "terakhir" semua akun ke waktu sekarang. Ini **hanya penanda lokal** —
   MVP tidak mengecek status login / kuota asli ke muse.ai.
7. **Penyimpanan lokal persisten:** **DataStore Preferences + satu string
   JSON** (bukan Room). Alasan pilihan ini:
   - data kecil (maks 10 akun, hanya nama + email + waktu),
   - tidak butuh query rumit / relasi / migrasi skema,
   - tidak butuh annotation processing tambahan (KSP/Room), jadi build
     lebih ringan dan kecil kemungkinan gagal di GitHub Actions.
   Kalau nanti akun bertambah banyak atau butuh pencarian/filter, baru
   pindah ke Room.
8. **Jumlah pesan menunggu:** ditampilkan sebagai placeholder jujur
   (`— pesan menunggu (belum didukung di MVP)`). MVP **tidak** membaca
   notifikasi Muse.

**Privasi:** semua data akun hanya tersimpan di HP. Aplikasi ini tidak
mengirim data akun ke server mana pun, dan tidak ada analytics / pelacakan.

## Yang BUKAN MVP / rencana berikutnya

- Scraping kuota / sisa limit akun.
- Notifikasi "pesan menunggu agent" yang asli.
- Import Cookie / auto-login.
- Sinkronisasi antar perangkat / backup cloud.
- Grup chat antar akun (mode Paralel / Tinjauan / Estafet) — itu ada di
  aplikasi multi-agent yang Hadi pakai, bukan di MVP ini.

## Struktur proyek

```
muse-holder-mvp/
├── settings.gradle.kts
├── build.gradle.kts            # plugin AGP 8.5.2 / Kotlin 2.0.20
├── gradle.properties
├── gradlew / gradlew.bat
├── gradle/wrapper/             # gradle-wrapper.jar + .properties (Gradle 8.5)
├── .github/workflows/build-apk.yml
├── README.md
└── app/
    ├── build.gradle.kts        # Compose BOM 2024.09.00, DataStore, serialization
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml # MainActivity (launcher) + WebViewActivity
        ├── java/com/museholder/app/
        │   ├── MainActivity.kt          # UI utama Compose
        │   ├── model/Account.kt         # data class akun (@Serializable)
        │   ├── data/AccountRepository.kt# DataStore JSON + seed contoh + CRUD
        │   └── ui/
        │       ├── AccountViewModel.kt  # StateFlow list akun
        │       └── WebViewActivity.kt   # WebView muse.ai per akun
        └── res/values/                 # themes, colors, strings
```

## Cara build

### Opsi A — via GitHub Actions (cara yang direkomendasikan, karena mesin ini tidak punya Android SDK)

1. Buat repo GitHub baru (misal `muse-holder-mvp`), push seluruh isi folder ini.
2. Buka tab **Actions** di repo — workflow `Build APK (debug)` jalan otomatis
   setiap push ke `main` (atau jalankan manual via **Run workflow**).
3. Setelah selesai, unduh artifact **`muse-holder-debug-apk`** — di dalamnya ada
   `app-debug.apk`.
4. Kirim APK ke HP (misal lewat chat / Drive), buka file-nya di HP, izinkan
   "Install dari sumber tidak dikenal" kalau diminta, lalu install.

> Catatan jujur (diperbarui 5 Des 2026 23:09 WIB): **APK tetap belum
> berhasil di-build, termasuk setelah retry.** Toolchain-nya sekarang SUDAH
> terpasang di VM ini (JDK 17 Temurin di `~/jdk`, Android SDK di
> `~/Android/Sdk`, Gradle 8.5 di `~/gradle`), tapi build Gradle gagal karena
> sandbox memblokir koneksi TCP loopback dari proses Java — detail lengkap
> di bagian "Build lokal di VM ini" di bawah, termasuk retry 23:09 WIB
> setelah Hadi membuka Muse (blokir TIDAK terangkat). Jadi build pertama
> tetap harus lewat GitHub Actions seperti di atas (atau Android Studio di
> komputer yang sudah terpasang SDK). Jangan menganggap APK sudah ada
> sebelum workflow GitHub Actions itu hijau.

### Opsi B — lokal di Android Studio

1. Buka folder ini di Android Studio (Hedgehog atau lebih baru).
2. Biarkan Gradle sync selesai (butuh internet untuk mengunduh dependency).
3. Jalankan **Run ▶** ke emulator / HP, atau **Build → Build App Bundle(s) /
   APK(s) → Build APK(s)** untuk APK debug.

### Opsi C — lokal via command line (butuh JDK 17 + Android SDK)

```bash
export ANDROID_HOME=$HOME/Android/Sdk   # sesuaikan dengan lokasi SDK Anda
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

## Build lokal di VM ini (percobaan 5 Des 2026 — GAGAL, blocker lingkungan)

Percobaan build langsung di VM ini sudah dilakukan (bukan cuma via GitHub
Actions), dan **APK tetap belum berhasil di-build**. Ini catatannya supaya
tidak ada yang mengulang langkah yang sama tanpa tahu penyebabnya.

**Toolchain yang berhasil dipasang (persisten di home, tetap ada):**
- JDK 17 Temurin 17.0.21.1 — `~/jdk/jdk-17.0.21.1+2`
  (`apt-get update` macet >7 menit di mirror, dibatalkan; JDK dipasang
  lewat tarball Adoptium langsung).
- Android SDK — `~/Android/Sdk`: `cmdline-tools/latest`, `platform-tools`
  37.0.3, `platforms;android-34` (ext7 r03), `build-tools;34.0.0`,
  file lisensi `licenses/android-sdk-license` sudah ditulis.
  `sdkmanager` sendiri TIDAK bisa dipakai di VM ini: gagal fetch repository
  (`NoSuchElementException` di `HttpURLConnection.doTunneling0` — JVM tidak
  bisa melewati proxy egress), jadi paket SDK diunduh manual via `curl`
  dari `dl.google.com` dan di-unzip ke tempatnya.
- Gradle 8.5 — `~/gradle/gradle-8.5` (diunduh via `curl` dari
  `services.gradle.org`, bukan lewat wrapper, supaya tidak tergantung
  download jaringan oleh Java).

**Percobaan build (keduanya gagal di langkah yang sama):**
1. `./gradlew assembleDebug` (mode daemon) — gagal dalam ~6 detik:
   `DaemonConnectionException: Could not receive a message from the daemon`,
   penyebab `IllegalArgumentException: Unexpected type tag 109 found`.
2. `gradle assembleDebug --no-daemon --max-workers=1` — gagal sama persis
   (Gradle 8.5 tetap men-fork "single-use daemon"; port berbeda, error sama).

**Penyebab (terbukti, bukan dugaan):** Gradle butuh komunikasi TCP loopback
(127.0.0.1) antara client JVM dan daemon JVM. Di VM ini, koneksi TCP dari
proses Java **dicegat oleh sandbox**: program Java yang membuka socket ke
127.0.0.1 menerima balasan teks `muse: Other TCP connections is turned off
for this assistant. To allow it, ask the user to open Muse` — huruf
pertamanya `m` (byte 109), persis "type tag 109" di error Gradle. Tes
kontrol: koneksi TCP loopback Python→Python antar proses berbeda **berhasil
normal**, dan byte biner (termasuk 0x6D) sampai utuh — jadi loopback-nya
sehat, yang diblokir khusus koneksi TCP dari proses Java. Log daemon
membuktikan daemon-nya sendiri hidup dan mendengarkan dengan normal, tapi
client tidak pernah tersambung (tidak ada satu pun koneksi masuk di log
daemon).

**Artinya:** build Gradle **tidak bisa jalan di VM ini** selama blokir TCP
untuk proses Java itu aktif, apa pun pengaturan heap/worker-nya (RAM juga
sempit: ~479 MB tersedia saat percobaan). Ini bukan masalah kode, versi
AGP, atau `build.gradle.kts` — proyeknya tidak diubah selama percobaan.

**Yang masih bisa dilakukan:**
- Build lewat **GitHub Actions** (Opsi A di atas) — itu jalur yang jalan.
- Atau: pesan dari sandbox itu sendiri menyarankan "ask the user to open
  Muse" untuk mengizinkan koneksi TCP — kalau Hadi membuka Muse dan
  mengizinkannya, ada kemungkinan blokir ini terangkat dan build lokal bisa
  dicoba lagi. Belum diuji.

### Retry 5 Des 2026 23:09 WIB — GAGAL, blokir TIDAK terangkat

Hadi menjawab "Ya" dan membuka aplikasi Muse di HP, lalu build dicoba
lagi sekali dari proyek ini. Toolchain diverifikasi masih lengkap
(JDK 17.0.21.1, SDK android-34 + build-tools 34.0.0, Gradle 8.5).

- `./gradlew assembleDebug --no-daemon --max-workers=1` — gagal dalam
  ~1,5 detik, bahkan sebelum daemon: wrapper mencoba mengunduh
  `gradle-8.5-bin.zip` dan kena `javax.net.ssl.SSLException: Unsupported or
  unrecognized SSL message` (koneksi HTTPS dari proses Java juga dicegat
  dan dibalas bukan-TLS). Distribusi wrapper memang belum ter-cache di
  `~/.gradle/wrapper/dists/`.
- `gradle assembleDebug --no-daemon --max-workers=1` (binari Gradle 8.5
  yang sudah terpasang di `~/gradle/gradle-8.5`, tanpa wrapper) — gagal
  dalam ~7,7 detik dengan error **yang sama persis seperti sebelumnya**:
  `DaemonConnectionException: Could not receive a message from the daemon`,
  `Caused by: java.lang.IllegalArgumentException: Unexpected type tag 109
  found`, `Could not read message from '/127.0.0.1:45505'`.

**Kesimpulan retry:** membuka aplikasi Muse di HP **tidak mengangkat
blokir TCP untuk proses Java di VM ini**. Error daemon loopback-nya identik,
jadi tidak ada gunanya mengulang build lokal lagi sampai ada perubahan
infrastruktur/sandbox yang nyata. Tidak ada file
`app/build/outputs/apk/debug/app-debug.apk` di disk. Jalur yang tersisa
untuk mendapatkan APK: **GitHub Actions** (Opsi A) atau Android Studio di
komputer lain.

## Cara pakai (di HP)

1. Buka **Muse Holder**.
2. Dua akun CONTOH tampil di list — hapus keduanya kalau sudah tidak perlu
   (ketuk **Hapus** → konfirmasi).
3. Ketuk **+ Tambah Akun**, isi Nama tampilan (misal "Muse Utama") dan Email,
   ketuk **Simpan**. Maksimal 10 akun.
4. Ketuk **Buka** di kartu akun → WebView membuka https://muse.ai.
   Login manual di dalam WebView seperti di browser biasa. Ada bar
   progress di bawah header, tombol **Reload**, dan tombol **Buka di
   Browser** — kalau WebView tetap blank atau login ditolak, ketuk
   **Buka di Browser** untuk login lewat browser HP.
5. **Edit** untuk mengubah nama/email, **Hapus** untuk menghapus akun,
   **Refresh** untuk memperbarui waktu "terakhir" di kartu.

## Batasan yang diketahui (MVP)

- **Isolasi WebView per proses:** `WebView.setDataDirectorySuffix()` hanya
  boleh dipanggil sekali per proses dengan suffix yang sama. Kalau di satu
  kali jalan aplikasi Anda membuka akun A lalu akun B, pemanggilan kedua
  akan ditangkap (`IllegalStateException`) dan WebView tetap dibuka dengan
  suffix pertama — aplikasi tidak crash, tapi isolasi penuh paling andal
  kalau aplikasi ditutup total sebelum membuka akun lain. Ini batasan
  Android WebView, bukan bug yang disembunyikan.
- **Login di WebView bisa ditolak Muse.** Kalau itu terjadi, MVP menampilkan
  pesan kesalahan yang jelas dan tombol "Coba lagi" / "Kembali". Tidak ada
  fallback import Cookie di MVP (itu rencana berikutnya).
- **Status "Aktif" di kartu adalah penanda lokal**, bukan hasil pengecekan
  ke server Muse. Sama untuk waktu "terakhir" — diperbarui saat akun dibuka
  atau saat Refresh ditekan.
- **Tidak ada grup chat antar akun** di MVP ini.
- Akun CONTOH memakai domain `@contoh.id` yang sengaja palsu — jangan
  dipakai untuk login, hapus saja dan ganti dengan akun asli Anda.

## Hasil akhir — APK sudah ada (5 Des 2026 ~23:45 WIB)

- Repo: https://github.com/Nr1414-dev/muse-holder (branch main, commit terakhir 1110bdf)
- Workflow GitHub Actions "Build APK (debug)", run ID **47543559968** — **HIJAU** (2m36s, semua step ✓ termasuk Build debug APK dan Upload APK).
- Perbaikan CI yang dibutuhkan sampai hijau (3 putaran): (1) hapus `android-actions/setup-android@v3` — paket `tools` sudah tidak ada di Google; (2) pakai path lengkap `sdkmanager` (`$ANDROID_HOME/cmdline-tools/latest/bin`); (3) naikkan Gradle wrapper 8.5 → 8.7 (AGP 8.5.2 butuh Gradle 8.7 minimum).
- Build lokal di VM ini TETAP tidak bisa (Gradle butuh TCP loopback Java yang dicegat sandbox) — lihat bagian "Build lokal di VM ini".
- **File APK final: `apk-dari-github/NR.apk`** (10 MB, SHA-256 `d6b13b869c8b0a618ee96e6567c9c0499f8f80a3c09d5a6411fe61b51546d48c`, terverifikasi sebagai Android package). Nama file sesuai permintaan Hadi: "NR" saja — hanya hasil download yang di-rename, isi app tidak diubah.
- Cara install: kirim file `NR.apk` ke HP, buka file-nya, izinkan "Install dari sumber tidak dikenal" kalau diminta, install.

## v1.1 — perbaikan layar hitam WebView (5 Des 2026 23:56 WIB)

**Kenapa v1.0 blank:** waktu Hadi ketuk Buka di akun "Muse Utama", header
muncul tapi sisa layar hitam polos. Penyebabnya (dicek dari kode, bukan
dugaan): `WebViewActivity` v1.0 tidak punya `WebChromeClient`, User-Agent
masih default WebView, dan tidak ada pesan error / tombol keluar saat
halaman gagal — jadi muse.ai (web app modern) tidak ke-render dan layar
tetap hitam. Internet Hadi saat itu juga sangat lambat (0,21 KB/dtk di
status bar), jadi loading bundle JS muse.ai makin lama.

**Yang diubah di v1.1** (hanya `WebViewActivity.kt` + naik versi):
- Tambah `WebChromeClient`: progress loading beneran
  (`LinearProgressIndicator` di bawah header + `onProgressChanged`),
  `onConsoleMessage` hanya ke logcat (tidak spam ke UI).
- `WebViewClient` lengkap: `onPageStarted` (reset loading + error),
  `onPageFinished`, `onReceivedError` DAN `onReceivedHttpError` — kalau
  gagal, tampil URL yang gagal + kode error, bukan layar hitam.
- User-Agent jadi Chrome Android asli:
  `Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML,
  like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36`.
- Settings: `mixedContentMode = MIXED_CONTENT_ALWAYS_ALLOW`,
  `cacheMode = LOAD_DEFAULT`, `setSupportMultipleWindows(true)` +
  `javaScriptCanOpenWindowsAutomatically = true` (login OAuth yang buka
  jendela baru diteruskan ke WebView utama).
- Layout: Box WebView sekarang pakai `weight(1f)` di dalam Column supaya
  benar-benar mengisi sisa layar (v1.0 pakai `fillMaxSize` tanpa weight).
- Tombol aksi selalu terlihat di bawah header: **Reload**, **Buka di
  Browser**, **Kembali**.
- **"Buka di Browser"** (baru, fallback utama): membuka URL yang sedang
  dibuka lewat Intent `ACTION_VIEW` ke browser sistem HP. Kalau WebView
  tetap blank / login ditolak Muse, pakai tombol ini — login lewat browser
  sistem adalah jalur yang paling bisa diandalkan.

**Hasil build v1.1:**
- Repo: https://github.com/Nr1414-dev/muse-holder (branch main, commit
  `a9a5ab3` — "v1.1: fix blank WebView — WebChromeClient, Chrome UA,
  browser fallback")
- Workflow GitHub Actions "Build APK (debug)", run ID **47544675906** —
  **HIJAU di percobaan pertama** (semua step ✓). Satu-satunya catatan
  hanyalah warning deprecation Node.js 20 / setup-java v4 dari GitHub —
  tidak menghambat build, tidak perlu diperbaiki sekarang.
- **File APK final: `apk-dari-github/NR.apk`** (10 MB, SHA-256
  `f390b61fa7b101021afc3a319b464af2d878605ab3620d541cc986ff498943f9`,
  terverifikasi sebagai Android package). Nama file tetap `NR.apk`
  sesuai permintaan Hadi — file v1.0 yang lama ditimpa. Hanya hasil
  download yang di-rename, isi app tidak diubah dan tidak ada rebuild
  ulang buat ganti nama.
- Cara install sama seperti v1.0: kirim `NR.apk` ke HP, install, hapus
  2 akun CONTOH kalau belum, tambah akun asli.

**Catatan jujur:** v1.1 memperbaiki render WebView dan memberi jalan
keluar lewat browser, tapi tidak menjamin login Muse selalu lolos di
WebView — login Meta/Google memang sering menolak WebView tertanam. Kalau
di WebView tetap tidak bisa login, itulah gunanya tombol "Buka di
Browser".
