# Tugas Besar 1 - Android IF3210 Pengembangan Aplikasi Piranti Bergerak

Nimons360 adalah aplikasi Android native untuk membantu pengguna tetap terhubung dengan anggota family melalui pelacakan lokasi real-time, pengelolaan family, lokasi favorit, foto profil, notifikasi, dan deep link undangan family.

## Deskripsi Aplikasi

Nimons360 menyediakan fitur untuk membuat dan bergabung ke family, melihat lokasi anggota family pada peta, menyimpan lokasi favorit secara lokal, mengelola profil pengguna, serta membagikan link undangan family. Aplikasi menggunakan REST API dan WebSocket backend `https://mad.labpro.hmif.dev`.

## Library yang digunakan

- Kotlin Android Native
- Jetpack Compose
- XML View Binding
- Material Components/Material 3
- Navigation Compose
- Hilt Dependency Injection
- Retrofit
- OkHttp
- Gson
- Room/SQLite
- DataStore Preferences
- MapLibre Android SDK
- Coil
- Kotlin Coroutines, Flow, StateFlow
- Android Foreground Service
- BroadcastReceiver
- FileProvider

## Screenshot Aplikasi

Daftar screenshot:

| Fitur | Screenshot                            |
|:--|:--------------------------------------|
| Login | `screenshot/login.png`                |
| Home | `screenshot/home.png`                 |
| Map | `screenshot/map.png`                  |
| Profile | `screenshot/profile.png`              |
| Families | `screenshot/all-families.png`         |
| My Families | `screenshot/my-families.png`          |
| Family Detail | `screenshot/family-detail.png`        |
| Create Family | `screenshot/create-family.png`        |
| Join Family | `screenshot/join-family.png`          |
| Favorite Location | `screenshot/favorite-location.png`    |
| Share Family | `screenshot/share-family.png`          |
| Upload Profile Photo | `screenshot/upload-profile-photo.png` |                                   |
| Notification | `screenshot/notification.png`         |

## Cara Menjalankan

1. Clone repository.
2. Buka project di Android Studio.
3. Pastikan SDK Android 15/API 35 tersedia.
4. Pastikan konfigurasi `local.properties` menunjuk ke Android SDK lokal.
5. Jalankan aplikasi pada emulator/device Android API 30 atau lebih baru.

Build debug:

```powershell
.\gradlew.bat :app:assembleDebug
```

Compile Kotlin:

```powershell
.\gradlew.bat :app:compileDebugKotlin
```

## Pembagian Kerja Anggota

| Anggota Kelompok          | NIM      | Pembagian Kerja                                       |
|:--------------------------|:---------|:------------------------------------------------------|
| Albertus Christian Poandy | 13523077 | Map Extended, Responsive, OpenAPI                     |
| Grace Evelyn Simon        | 13523087 | Upload Profile Photo, Share Family, OWASP, Responsive |
| Ahmad Ibrahim             | 13523089 | Notification, Responsive                              |

## Jam Persiapan dan Pengerjaan

| Anggota Kelompok          | Jam Persiapan | Jam Pengerjaan | Total Jam |
|:--------------------------|:-------------:|:--------------:|:---------:|
| Albertus Christian Poandy |       5       |       35       |    40     |
| Grace Evelyn Simon        |       5       |       35       |    40     |
| Ahmad Ibrahim             |       5       |       35       |    40     |

## OWASP Mobile Top 10

### Praktik Keamanan yang Diterapkan

1. **Input validation pada form**

   Aplikasi melakukan validasi input pada beberapa flow utama sebelum data dikirim ke repository/API.

   Contoh implementasi:

    - Login menolak email/password kosong pada `AuthViewModel`.
    - Create family menolak nama family kosong pada `CreateFamilyViewModel`.
    - Edit profile menolak nama kosong pada `ProfileViewModel` dan bottom sheet edit profile.
    - Join family menolak family code kosong pada `FamilyDetailViewModel`.
    - Form lokasi favorit menolak nama kosong dan koordinat tidak valid pada `MapFragment`.
    - Deep link share family memvalidasi `familyId` dengan `toIntOrNull()` dan hanya menerima scheme/host `nimons360://family/...`.

2. **Penyimpanan data sensitif**

   Auth token disimpan menggunakan `DataStore Preferences` melalui `DataStoreManager`, tidak hardcoded pada source code. Token dibaca oleh `AuthInterceptor` untuk memasang header Authorization dan dihapus ketika session expired.

3. **Penggunaan koneksi aman**

   REST API menggunakan base URL HTTPS:

   ```text
   https://mad.labpro.hmif.dev/
   ```

   URL asset/profile image juga dinormalisasi ke domain HTTPS backend saat response mengembalikan path relatif.

4. **Error handling tanpa mengekspos informasi sensitif**

   Error dari layer repository dibungkus dalam `AppError` lalu dipetakan menjadi pesan pengguna melalui `toUserMessage`. Aplikasi menampilkan pesan umum seperti gagal memuat profil, gagal join family, atau koneksi offline, bukan stack trace atau detail exception.

### Analisis M4: Insufficient Input/Output Validation

Risiko:

- Input kosong atau format salah dapat menyebabkan request tidak valid.
- Deep link dari luar aplikasi dapat membawa `familyId` atau `code` yang tidak sesuai.
- Data dari API seperti `profileImageUrl` dapat berbentuk URL absolut atau path relatif.

Analisis aplikasi:

- Login, create family, edit profile, join family, dan form lokasi sudah memiliki validasi dasar di client.
- Deep link hanya diproses jika scheme `nimons360` dan host `family` sesuai.
- `familyId` dari deep link diparse menggunakan `toIntOrNull()`. Jika tidak valid, deep link diabaikan.
- `profileImageUrl` dinormalisasi sebelum digunakan. URL kosong tidak diproses dan UI fallback ke avatar inisial.
- Koordinat lokasi favorit diparse menggunakan `toDoubleOrNull()` sehingga input koordinat tidak valid tidak disimpan.

Perbaikan yang diterapkan:

- Menambahkan validasi deep link pada `MainActivity`.
- Menambahkan fallback avatar ketika URL foto profil kosong/gagal dimuat.
- Menolak operasi join/update/save ketika input wajib kosong.
- Menggunakan `Uri.Builder` untuk membentuk deep link share family agar query parameter di-escape dengan benar.

### Analisis M8: Security Misconfiguration

Risiko:

- Activity yang diekspos dapat dibuka dari aplikasi lain.
- Deep link custom scheme dapat disalahgunakan jika tidak dibatasi.
- Logging HTTP dapat membocorkan data sensitif.
- File kamera/foto dapat terekspos jika file URI dibagikan langsung.

Analisis aplikasi:

- `MainActivity` diekspor karena diperlukan untuk menerima deep link.
- Intent filter dibatasi hanya untuk link dengan scheme `nimons360` dan host `family`.
- `MainActivity` memparse ulang deep link sebelum navigasi sehingga tidak semua intent eksternal langsung dipercaya.
- `launchMode="singleTop"` digunakan agar deep link baru saat aplikasi sudah terbuka diproses melalui `onNewIntent()`, bukan membuat banyak instance activity.
- `HttpLoggingInterceptor` hanya aktif pada debug build dan header `Authorization` direduksi menggunakan `redactHeader("Authorization")`.
- File kamera dibagikan ke aplikasi kamera melalui `FileProvider`, bukan melalui path file langsung.

Perbaikan yang diterapkan:

- Menambahkan intent filter deep link yang spesifik untuk `nimons360://family/...`.
- Menambahkan validasi scheme/host/path pada `Intent.toFamilyDeepLink()`.
- Menambahkan `FileProvider` path untuk cache foto profile.
- Menggunakan HTTPS untuk Retrofit base URL.
- Menonaktifkan logging body HTTP pada release build.

### Analisis M9: Insecure Data Storage

Risiko:

- Auth token yang tersimpan lokal dapat menjadi target jika storage aplikasi bocor.
- Foto lokasi favorit dan file cache foto profile tersimpan pada filesystem aplikasi.
- Data lokasi favorit mengandung informasi lokasi pengguna.

Analisis aplikasi:

- Token disimpan di `DataStore Preferences` melalui application context.
- Token dihapus saat logout atau session expired.
- Lokasi favorit disimpan lokal menggunakan Room/SQLite.
- Foto lokasi favorit disimpan pada private app storage dan dihapus saat lokasi favorit dihapus.
- File cache kamera profile dibuat pada `cacheDir` dan dibagikan melalui `FileProvider`.
- Preferensi share location disimpan secara lokal dan digunakan untuk menghentikan pengiriman payload lokasi ke anggota family lain.

Perbaikan yang diterapkan:

- Menghapus token melalui `DataStoreManager.clearToken()` saat sign out/session expired.
- Menghapus file foto lokasi favorit ketika lokasi dihapus.
- Menggunakan app-specific storage untuk file foto.
- Menambahkan toggle privacy lokasi agar pengguna dapat menghentikan pengiriman lokasi ke family.