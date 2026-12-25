# Task Plan — Dompet Digital

Dokumen memori kerja agar tujuan proyek tidak bergeser lintas sesi maupun lintas model AI.

## Tujuan Akhir

Membangun aplikasi **Dompet Digital Full Stack** berstandar portofolio perbankan:
1. **Backend (`backend/`)**: REST API Spring Boot yang aman, tervalidasi, transaksional (`@Transactional`), teruji unit/integration test, dan siap di-deploy dengan Docker.
2. **Frontend (`mobile/`)**: Aplikasi Android Kotlin yang dikerjakan melalui alur kolaborasi GitHub (branching + Pull Request ke `main`).

## Status Tahapan

- [x] Setup Spring Boot 4.2.0 + koneksi PostgreSQL Supabase (Session Pooler)
- [x] Register (BCrypt) & Login (JWT `jjwt 0.12.6`)
- [x] Proteksi endpoint dengan `JwtFilter` & `SecurityConfig` (stateless, 401 untuk unauthenticated)
- [x] Perbaikan keamanan DTO (`RegisterRequest`, `UserResponse`, `GET /api/users/me`, hapus `POST /api/users`)
- [x] Pemindahan secret ke `.env` + `.gitignore` + komentar alur di tiap file Java
- [x] Penataan repo menjadi monorepo (`backend/`, `mobile/`, `docs/`)
- [x] Refactor package backend menjadi *Package by Feature* (`config`, `auth`, `user`, `common`)
- [x] Validasi input (`spring-boot-starter-validation`) + `@RestControllerAdvice` + `LoginRequest` DTO
- [x] Cek keberadaan user di database pada `JwtFilter` (penguatan auth)
- [x] Entity `Transaksi` (aktifkan RLS di Supabase) + Service Transfer `@Transactional` + Locking anti-race condition
- [x] Endpoint riwayat transaksi milik user login (pagination)
- [x] Automated test (unit test service + integration test controller)
- [x] `Dockerfile` & `docker-compose.yml` + migrasi Flyway
- [x] Inisialisasi frontend `mobile/` (Kotlin Android Jetpack Compose + Retrofit + Keystore)
- [x] Backend Phase 2: Nomor Rekening unik, PIN Transaksi 6-digit (BCrypt), Cek Rekening, & Simulasi Top Up (`V2`)
- [x] Backend Verifikasi Email: Link ganti password & ganti PIN via Gmail SMTP + tabel `token_verifikasi` (`V3`)
- [x] Migrasi Payment Gateway ke iPaymu Sandbox Direct Payment (Bank Virtual Account & QRIS in-app + Webhook `X-Signature` HMAC-SHA256, `V5`)
- [x] Update `docs/api-contract.md` & `docs/architecture.md` untuk iPaymu Direct Payment (VA & QRIS)
- [x] Mobile Phase 2: Nomor Rekening, Layar PIN 6-digit, Cek Rekening, Pemilih Bank VA & QRIS iPaymu in-app, & Menu Ganti Password/PIN via Email
- [x] Polish Portofolio: UI `DompetKu` Navy-Gold, Cache `StateFlow` + SWR + `SaveableStateHolder`, `README.md` lengkap + Screenshot UI, & GitHub Actions CI (`ci.yml`)
