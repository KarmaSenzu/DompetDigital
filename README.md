# DompetKu — Dompet Digital Full Stack (Spring Boot + Kotlin Android)

![CI Status](https://github.com/KarmaSenzu/DompetDigital/actions/workflows/ci.yml/badge.svg)
![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.0-6DB33F?logo=springboot&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Supabase%20%2B%20Flyway-4169E1?logo=postgresql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Ready-2496ED?logo=docker&logoColor=white)

**DompetKu** adalah aplikasi dompet digital *end-to-end* yang dirancang mengikuti standar rekayasa perangkat lunak perbankan dan fintech: transaksi atomik (`@Transactional`), *pessimistic locking* anti *race condition*, presisi moneter `BigDecimal(19, 2)`, autentikasi JWT + Android Keystore, verifikasi email sekali pakai, serta integrasi Payment Gateway **iPaymu Sandbox Direct Payment** (Virtual Account Bank & QRIS).

---

## Tampilan Aplikasi Mobile (`DompetKu` Navy & Gold UI)

<table>
  <tr>
    <th width="20%">Splash Screen</th>
    <th width="20%">Masuk Akun</th>
    <th width="20%">Dashboard Saldo</th>
    <th width="20%">Top Up VA & QRIS</th>
    <th width="20%">Transfer & Favorit</th>
  </tr>
  <tr>
    <td align="center"><img src="docs/images/splash.png" alt="Splash Screen DompetKu" /></td>
    <td align="center"><img src="docs/images/login.png" alt="Layar Login DompetKu" /></td>
    <td align="center"><img src="docs/images/dashboard.png" alt="Dashboard DompetKu" /></td>
    <td align="center"><img src="docs/images/topup.png" alt="Top Up VA dan QRIS" /></td>
    <td align="center"><img src="docs/images/transfer.png" alt="Transfer dan Favorit" /></td>
  </tr>
</table>

---

## Arsitektur Sistem

```mermaid
flowchart LR
    Android["Android App (Kotlin + Compose)<br/>Keystore AES256-GCM • StateFlow SWR Cache"] -->|REST JSON + Bearer JWT| API["Spring Boot 4.2.0 API (Java 21)<br/>SecurityConfig • JwtFilter • @RestControllerAdvice"]
    API -->|"@Transactional + FOR UPDATE"| DB[("PostgreSQL (Supabase)<br/>Flyway V1–V5 • RLS Aktif")]
    API -->|"HMAC-SHA256 Signed Request"| iPaymu["iPaymu Sandbox API v2<br/>Direct Payment VA & QRIS"]
    iPaymu -->|"Webhook X-Signature (HMAC-SHA256)"| API
    API -->|"SMTP TLS Link Sekali Pakai"| Gmail["Gmail SMTP<br/>Reset Password & Ganti PIN"]
```

---

## Fitur Utama & Standar Rekayasa

### 1. Backend (`backend/` — Spring Boot 4.2.0 & Java 21)
- **Autentikasi & Keamanan Stateless:** Registrasi (`BCrypt`), Login (`JWT jjwt 0.12.6`), validasi keberadaan user aktif di `JwtFilter`, serta *DTO boundary* ketat memakai Java `record` (entity tidak pernah diekspos ke API).
- **Nomor Rekening Unik & PIN 6-Digit:** Generator nomor rekening acak prefiks `88xxxxxxxx`, lookup nama pemilik rekening yang menjaga privasi (`GET /api/users/cek-rekening` tanpa mengekspos email/saldo), dan verifikasi PIN `BCrypt` untuk setiap transfer.
- **Transfer Atomik Anti Race-Condition:** Mengunci baris akun pengirim dan penerima dengan urutan ID konsisten (`LockModeType.PESSIMISTIC_WRITE` / `FOR UPDATE`) di dalam `@Transactional` agar bebas *double-spend* maupun *deadlock*. Seluruh nominal memakai `BigDecimal(19, 2)`.
- **Top Up iPaymu Sandbox Direct Payment:** Mendukung **Bank BNI, Mandiri, CIMB Niaga, Bank BAG Virtual Account**, dan **QRIS** langsung dari aplikasi. Saldo **hanya** bertambah secara idempoten (dilindungi kolom `referensi_order_id UNIQUE`) setelah verifikasi header `X-Signature` HMAC-SHA256 webhook atau sinkronisasi status ke API iPaymu.
- **Verifikasi Email Sekali Pakai:** Pengiriman token `SHA-256` berbatas waktu (15 menit) via Gmail SMTP untuk alur lupa password (`/verifikasi/reset-password`) dan ganti PIN (`/verifikasi/ganti-pin`).
- **Migrasi Database & Keamanan Supabase:** Skema dikelola oleh **Flyway** (`V1` s.d. `V5`, `ddl-auto=validate`), dengan Row Level Security (RLS) aktif pada seluruh tabel PostgreSQL di Supabase.
- **Automated Testing:** 21 unit test & integration test MockMvc memakai H2 in-memory (mode PostgreSQL) sehingga `./mvnw test` berjalan mandiri tanpa menyentuh database produksi maupun kredensial eksternal.

### 2. Mobile Android (`mobile/` — Kotlin & Jetpack Compose)
- **Desain Luxury Navy & Gold (`DompetKu`):** Header lengkung Navy dengan aksen pita emas & ornamen batik, kartu rekening dengan *hide/show* saldo & tombol salin instan, input nominal Top Up kustom + grid kartu koin, serta tampilan QRIS (di-render lokal via ZXing) dan Nomor VA di dalam aplikasi.
- **Penyimpanan Aman:** Token JWT disimpan di `EncryptedSharedPreferences` berenkripsi `AES256-GCM` melalui Android Keystore.
- **Optimasi Performa (*Single Source of Truth*):** `DompetRepository` mengelola cache `StateFlow` berpola *Stale-While-Revalidate* (TTL 30 detik) + *write-through* saat mutasi, dipadukan `rememberSaveableStateHolder()` dan `PullToRefreshBox` agar perpindahan tab terasa instan tanpa *flicker* loading.
- **Penerima Favorit Lokal:** Simpan, hapus, dan cari daftar rekening tujuan favorit di perangkat (`PenerimaFavoritManager`).

---

## Struktur Repository

```text
DompetDigital/
├── .github/workflows/
│   └── ci.yml                  # GitHub Actions CI: Maven test + Android Gradle build
├── backend/
│   ├── src/main/java/com/udin/dompetdigital/
│   │   ├── auth/               # Register & Login DTO/Controller
│   │   ├── common/             # ApiException, ApiError, HalamanResponse, GlobalExceptionHandler
│   │   ├── config/             # SecurityConfig, JwtFilter, JwtService
│   │   ├── pembayaran/         # IpaymuClient, IpaymuWebhookController, PembayaranTopUpService
│   │   ├── transaksi/          # Transaksi entity, Transfer @Transactional + Locking, Riwayat
│   │   ├── user/               # User entity, Nomor Rekening, Cek Rekening, Atur PIN
│   │   └── verifikasi/         # TokenVerifikasi, EmailService, VerifikasiWebController
│   ├── src/main/resources/db/migration/
│   │   └── V1..V5              # Migrasi Flyway bertahap
│   ├── src/test/               # Unit & Integration Tests (H2 PostgreSQL mode)
│   ├── .env.example            # Template environment variables
│   └── Dockerfile              # Multi-stage build JRE 21 Alpine (non-root user)
├── mobile/                     # Aplikasi Android Native (Kotlin 2.0 + Compose Material 3)
├── docs/
│   ├── api-contract.md         # Kontrak REST API lengkap Backend <-> Mobile
│   ├── architecture.md         # Konvensi arsitektur & struktur package
│   ├── task_plan.md            # Log progres tahapan pengembangan
│   └── images/                 # Aset screenshot UI untuk dokumentasi
└── docker-compose.yml          # Orkestrasi container backend
```

---

## Ringkasan Endpoint API

| Method | Endpoint | Auth | Fungsi |
|---|---|---|---|
| `POST` | `/api/auth/register` | Publik | Daftar akun baru + buat nomor rekening unik (`88xxxxxxxx`) |
| `POST` | `/api/auth/login` | Publik | Login dan terbitkan JWT Bearer token (berlaku 1 jam) |
| `POST` | `/api/auth/lupa-password` | Publik | Kirim link verifikasi reset password ke email |
| `GET` | `/api/users/me` | JWT | Ambil profil, nomor rekening, status PIN, & saldo saat ini |
| `GET` | `/api/users/cek-rekening?nomor=` | JWT | Cek nama pemilik rekening tujuan sebelum transfer |
| `PUT` | `/api/users/pin` | JWT | Atur PIN transaksi 6-digit pertama kali |
| `POST` | `/api/users/minta-ganti-pin` | JWT | Kirim link verifikasi ubah PIN ke email |
| `POST` | `/api/users/minta-ganti-password` | JWT | Kirim link verifikasi ubah password ke email |
| `POST` | `/api/transaksi/topup` | JWT | Buat transaksi Direct Payment iPaymu (Bank VA / QRIS) |
| `GET` | `/api/transaksi/topup` | JWT | Daftar order Top Up milik user login |
| `GET` | `/api/transaksi/topup/{orderId}` | JWT | Cek & sinkronisasi status pembayaran Top Up ke iPaymu |
| `POST` | `/api/webhooks/ipaymu` | `X-Signature` | Webhook callback iPaymu (HMAC-SHA256 + `FOR UPDATE`) |
| `POST` | `/api/transaksi/transfer` | JWT + PIN | Transfer saldo atomik antar nomor rekening |
| `GET` | `/api/transaksi?page=&size=` | JWT | Riwayat mutasi (`TOPUP` & `TRANSFER`) dengan pagination |

Dokumentasi request/response JSON selengkapnya tersedia di [docs/api-contract.md](docs/api-contract.md).

---

## Cara Menjalankan di Lokal

### Prasyarat
- **JDK 21**, **Android SDK** (untuk mobile), dan **Docker** (opsional).
- Database **PostgreSQL** (misalnya Supabase via Session Pooler IPv4).
- Akun **iPaymu Sandbox** (`va` & `apiKey`) untuk menguji Top Up VA & QRIS.

### 1. Setup & Jalankan Backend

```bash
cd backend
cp .env.example .env
```

Isi `backend/.env` dengan kredensial lokal kamu:
```properties
DB_URL=jdbc:postgresql://<HOST_SESSION_POOLER>:5432/postgres
DB_USERNAME=postgres.<KODE_PROJECT_SUPABASE>
DB_PASSWORD=<PASSWORD_DATABASE>
JWT_SECRET=<TEKS_ACAK_MINIMAL_32_KARAKTER>
JWT_EXPIRATION_MS=3600000

APP_BASE_URL=http://localhost:8080
MAIL_SENDER_NAME=Dompet Digital
MAIL_USERNAME=<EMAIL_GMAIL_PENGIRIM@gmail.com>
MAIL_PASSWORD=<APP_PASSWORD_GMAIL_16_KARAKTER>

IPAYMU_VA=<VA_SANDBOX_IPAYMU>
IPAYMU_API_KEY=<API_KEY_SANDBOX_IPAYMU>
# Opsional saat lokal: isi URL publik ngrok jika ingin menerima webhook notifyUrl langsung
IPAYMU_CALLBACK_BASE_URL=
```

Jalankan server atau automated test:
```bash
# Menjalankan 21 automated tests (H2 in-memory, tidak perlu .env)
./mvnw test

# Menjalankan server Spring Boot di port 8080
./mvnw spring-boot:run
```

Atau jalankan backend menggunakan Docker dari root repository:
```bash
docker compose up --build -d
```

### 2. Jalankan Aplikasi Android

Konfigurasi default [mobile/app/build.gradle.kts](mobile/app/build.gradle.kts) mengarah ke `http://10.0.2.2:8080/` untuk Android Emulator.

```bash
cd mobile
./gradlew testDebugUnitTest assembleDebug

# Pastikan emulator sudah menyala, lalu install APK:
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.udin.dompetdigital/.MainActivity
```

---

## Dokumentasi Terkait
- [Kontrak REST API](docs/api-contract.md)
- [Skema Arsitektur & Aturan Kode](docs/architecture.md)
- [Rencana & Status Pengembangan](docs/task_plan.md)
