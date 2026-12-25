# Skema Arsitektur Dompet Digital

Dokumen ini menjadi pegangan struktur kode agar seluruh kontributor dan AI assistant tetap konsisten.

## 1. Struktur Monorepo

- `backend/` — Spring Boot 4.2.0, Java 21, Maven, PostgreSQL (Supabase Session Pooler), Spring Security + JWT (`jjwt 0.12.6`).
- `mobile/` — Kotlin Android native (mengkonsumsi REST API dari `backend/`).
- `docs/` — Dokumentasi arsitektur, kontrak endpoint, dan rencana progres.

## 2. Target Struktur Package Backend (`backend/src/main/java/com/udin/dompetdigital/`)

Seluruh package utama (`config/`, `auth/`, `user/`, `transaksi/`, `pembayaran/`, `verifikasi/`, `common/`) sudah diterapkan:

```text
com.udin.dompetdigital/
├── config/       # SecurityConfig, JwtFilter, JwtService
├── auth/         # AuthController, RegisterRequest, LoginRequest
├── user/         # User, UserRepository, UserController, UserResponse, CekRekeningResponse, AturPinRequest
├── transaksi/    # Transaksi, JenisTransaksi, StatusTransaksi, TransaksiRepository, TransaksiService, TransaksiController, TransferRequest, TransaksiResponse, RiwayatTransaksiResponse
├── pembayaran/   # PembayaranTopUp, StatusPembayaranTopUp, PembayaranTopUpRepository, IpaymuClient, PembayaranTopUpService, PembayaranTopUpController, IpaymuWebhookController, TopUpRequest, TopUpOrderResponse
├── verifikasi/   # TokenVerifikasi, JenisTokenVerifikasi, TokenVerifikasiRepository, EmailService, VerifikasiService, VerifikasiWebController, DTO verifikasi
└── common/       # ApiException, ApiError, HalamanResponse, GlobalExceptionHandler (@RestControllerAdvice)
```

## 3. Aturan Inti (Wajib Dijaga)

- **Uang selalu `BigDecimal`** (precision 19, scale 2) — dilarang memakai `double` atau `float`.
- **Jangan pernah expose Entity langsung** sebagai request body atau response API; wajib lewat DTO (`record`).
- **Logika bisnis tidak boleh di Controller** — operasi transfer & saldo harus di `@Service` dengan `@Transactional`.
- **Keamanan data:** jangan simpan/cetak password, token, atau secret ke log maupun Git. Tabel baru di PostgreSQL Supabase wajib mengaktifkan RLS tanpa policy.
- **Constructor injection:** tidak memakai `@Autowired` di field.
