# Kontrak REST API — Dompet Digital

Dokumen ini adalah pegangan resmi antara **Backend (`backend/`)** dan **Frontend Mobile (`mobile/`)** agar pengembangan Android Kotlin bisa berjalan paralel tanpa harus membaca source code Java.

---

## 1. Base URL

| Lingkungan | Base URL | Catatan |
|---|---|---|
| Android Emulator | `http://10.0.2.2:8080` | `10.0.2.2` mengarah ke `localhost` komputer host |
| HP Fisik (Wi-Fi sama) | `http://<IP_LOKAL_KOMPUTER>:8080` | Pastikan firewall macOS/Linux tidak memblokir port `8080` |
| Produksi / Server | `https://<domain-server>` | Wajib HTTPS di produksi |

---

## 2. Autentikasi (JWT Bearer)

- Endpoint di bawah `/api/auth/**` bersifat **publik** (tanpa token).
- Seluruh endpoint lain **wajib** mengirim header:
  ```http
  Authorization: Bearer <token>
  ```
- Token berlaku selama **1 jam** (`3600000` ms) dan menyimpan identitas `email` (`sub`).
- Simpan token secara aman di Android (**Android Keystore / EncryptedSharedPreferences / DataStore terenkripsi**), jangan di `SharedPreferences` biasa atau log (`Logcat`).

---

## 3. Format Error Standar (`ApiError`)

Seluruh error yang ditangani Controller / `GlobalExceptionHandler` memiliki bentuk JSON seragam:

```json
{
  "status": 400,
  "pesan": "Data input tidak valid",
  "errors": {
    "email": "Format email tidak valid",
    "password": "Password minimal 8 karakter dan maksimal 72 karakter"
  },
  "waktu": "2026-12-19T12:30:00.123456"
}
```

- `errors` berupa object key-value (`Map<String, String>`) berisi rincian per field saat validasi `@Valid` gagal (`400`), dan berupa object kosong `{}` untuk error bisnis/autentikasi lainnya.
- **Catatan Penting untuk Retrofit/Ktor di Android (HTTP `401`):**
  - Jika `POST /api/auth/login` salah email/password → status `401` dengan body JSON `ApiError`.
  - Jika token **tidak dikirim, salah, atau kedaluwarsa** pada endpoint terproteksi → `SecurityConfig` membalas status **`401 Unauthorized` dengan body kosong**. Pastikan client HTTP Android memeriksa `response.code == 401` **sebelum** mencoba parse body JSON `ApiError`, lalu arahkan user kembali ke layar Login.

---

## 4. Daftar Endpoint

### A. Autentikasi (`/api/auth`)

#### 1) Register Akun Baru
- **Method & Path:** `POST /api/auth/register`
- **Auth:** Tidak perlu
- **Request Body (`application/json`):**
  ```json
  {
    "nama": "Udin",
    "email": "udin@example.com",
    "password": "password123"
  }
  ```
- **Aturan Validasi:**
  - `nama`: wajib, tidak boleh hanya spasi, maksimal 100 karakter.
  - `email`: wajib, format email valid (otomatis di-trim & lowercase di server).
  - `password`: wajib, minimal 8 karakter, maksimal 72 karakter.
  - *Catatan:* Field selain `nama`, `email`, `password` (misal `saldo`) diabaikan server; saldo awal selalu `0.00`.
- **Response Sukses (`201 Created`):**
  ```json
  {
    "id": 1,
    "email": "udin@example.com"
  }
  ```
- **Kemungkinan Error:**
  - `400 Bad Request` — validasi input gagal (`errors` terisi) atau JSON rusak.
  - `409 Conflict` — `{"status": 409, "pesan": "Email sudah terdaftar", ...}`.

---

#### 2) Login
- **Method & Path:** `POST /api/auth/login`
- **Auth:** Tidak perlu
- **Request Body (`application/json`):**
  ```json
  {
    "email": "udin@example.com",
    "password": "password123"
  }
  ```
- **Aturan Validasi:**
  - `email`: wajib, format email valid.
  - `password`: wajib tidak kosong.
- **Response Sukses (`200 OK`):**
  ```json
  {
    "token": "eyJhbGciOiJIUzI1NiJ9..."
  }
  ```
- **Kemungkinan Error:**
  - `400 Bad Request` — input kosong/format email salah.
  - `401 Unauthorized` — `{"status": 401, "pesan": "Email atau password salah", ...}`.

---

### B. Profil & Saldo (`/api/users`)

#### 3) Profil & Saldo Saya
- **Method & Path:** `GET /api/users/me`
- **Auth:** Wajib `Authorization: Bearer <token>`
- **Response Sukses (`200 OK`):**
  ```json
  {
    "id": 1,
    "nama": "Udin",
    "email": "udin@example.com",
    "saldo": 100000.00,
    "dibuatPada": "2026-12-18T04:40:12.345678"
  }
  ```
- **Catatan Android:** Tipe `saldo` mewakili nilai uang desimal 2 angka di belakang koma (`BigDecimal` di backend); gunakan `BigDecimal` di Kotlin (jangan `Double`/`Float`) untuk tampilan/perhitungan agar presisi.
- **Kemungkinan Error:**
  - `401 Unauthorized` — token tidak ada/tidak valid/expired (body kosong) atau user tidak ditemukan (`ApiError`).

---

### C. Transaksi & Riwayat (`/api/transaksi`)

#### 4) Transfer Antar Akun
- **Method & Path:** `POST /api/transaksi/transfer`
- **Auth:** Wajib `Authorization: Bearer <token>`
- **Request Body (`application/json`):**
  ```json
  {
    "emailPenerima": "budi@example.com",
    "jumlah": 25000.00,
    "catatan": "Bayar makan siang"
  }
  ```
- **Aturan Validasi & Bisnis:**
  - `emailPenerima`: wajib, format email valid. Tidak boleh sama dengan email pengirim.
  - `jumlah`: wajib, minimal `0.01`, maksimal 17 digit bulat & 2 angka desimal.
  - `catatan`: opsional (boleh `null` atau tidak dikirim), maksimal 255 karakter.
- **Response Sukses (`201 Created`):**
  ```json
  {
    "id": 10,
    "emailPengirim": "udin@example.com",
    "namaPengirim": "Udin",
    "emailPenerima": "budi@example.com",
    "namaPenerima": "Budi",
    "jumlah": 25000.00,
    "catatan": "Bayar makan siang",
    "status": "BERHASIL",
    "dibuatPada": "2026-12-18T09:20:00.123456"
  }
  ```
- **Kemungkinan Error:**
  - `400 Bad Request` — validasi field gagal, transfer ke akun sendiri, jumlah `<= 0`, atau `"Saldo tidak mencukupi"`.
  - `401 Unauthorized` — token tidak ada/tidak valid/expired.
  - `404 Not Found` — `"Akun penerima tidak ditemukan"`.

---

#### 5) Riwayat Transaksi (Pagination)
- **Method & Path:** `GET /api/transaksi`
- **Auth:** Wajib `Authorization: Bearer <token>`
- **Query Parameter:**
  - `page` (opsional, default `0`, minimal `0`) — nomor halaman berbasis 0.
  - `size` (opsional, default `10`, rentang `1` s.d. `50`) — jumlah item per halaman.
  - Contoh: `GET /api/transaksi?page=0&size=10`
- **Urutan Data:** Terbaru lebih dulu (`dibuatPada DESC, id DESC`).
- **Response Sukses (`200 OK`):**
  ```json
  {
    "data": [
      {
        "id": 10,
        "arah": "KELUAR",
        "emailPengirim": "udin@example.com",
        "namaPengirim": "Udin",
        "emailPenerima": "budi@example.com",
        "namaPenerima": "Budi",
        "jumlah": 25000.00,
        "catatan": "Bayar makan siang",
        "status": "BERHASIL",
        "dibuatPada": "2026-12-18T09:20:00.123456"
      }
    ],
    "halaman": 0,
    "ukuran": 10,
    "totalData": 1,
    "totalHalaman": 1,
    "adaBerikutnya": false
  }
  ```
- **Catatan UI Mobile:**
  - `arah` bernilai `"KELUAR"` (jika user login = pengirim) atau `"MASUK"` (jika user login = penerima).
  - Gunakan `adaBerikutnya` untuk menentukan apakah tombol/scroll *Load More* masih perlu mengambil `page + 1`.
- **Kemungkinan Error:**
  - `400 Bad Request` — `page < 0`, `size < 1`, `size > 50`, atau format parameter bukan angka (misal `?page=abc`).
  - `401 Unauthorized` — token tidak ada/tidak valid/expired.
