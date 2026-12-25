# Kontrak REST API — Dompet Digital

Dokumen ini adalah pegangan resmi antara **Backend (`backend/`)** dan **Frontend Mobile (`mobile/`)** agar pengembangan Android Kotlin tetap sinkron 100% dengan backend.

---

## 1. Base URL

| Lingkungan | Base URL | Catatan |
|---|---|---|
| Android Emulator | `http://10.0.2.2:8080` | `10.0.2.2` mengarah ke `localhost` komputer host |
| HP Fisik (Wi-Fi sama) | `http://<IP_LOKAL_KOMPUTER>:8080` | Set juga `APP_BASE_URL` di `.env` agar link email bisa diklik dari HP |
| Produksi / Server | `https://<domain-server>` | Wajib HTTPS di produksi |

---

## 2. Autentikasi (JWT Bearer)

- Endpoint di bawah `/api/auth/**` dan halaman web `/verifikasi/**` bersifat **publik** (tanpa JWT).
- Seluruh endpoint lain **wajib** mengirim header:
  ```http
  Authorization: Bearer <token>
  ```
- Token berlaku selama **1 jam** (`3600000` ms) dan menyimpan identitas `email` (`sub`).
- Simpan token di Android dengan **EncryptedSharedPreferences (Android Keystore)**.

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
  "waktu": "2026-12-21T12:30:00.123456"
}
```

- **Catatan Android (HTTP `401`):**
  - Endpoint terproteksi yang ditolak oleh `JwtFilter`/`SecurityConfig` membalas **`401 Unauthorized` dengan body kosong**. Periksa `response.code() == 401` sebelum mencoba parse body JSON `ApiError`.

---

## 4. Daftar Endpoint

### A. Autentikasi & Pemulihan Akun (`/api/auth` & `/verifikasi`)

#### 1) Register Akun Baru
- **Method & Path:** `POST /api/auth/register` (Publik)
- **Request Body:**
  ```json
  {
    "nama": "Udin",
    "email": "udin@example.com",
    "password": "password123"
  }
  ```
- **Response Sukses (`201 Created`):**
  ```json
  {
    "id": 1,
    "email": "udin@example.com",
    "nomorRekening": "8849271501"
  }
  ```
- **Error:** `400 Bad Request` (validasi), `409 Conflict` (email sudah terdaftar).

#### 2) Login
- **Method & Path:** `POST /api/auth/login` (Publik)
- **Request Body:** `{"email": "udin@example.com", "password": "password123"}`
- **Response Sukses (`200 OK`):** `{"token": "eyJhbGciOiJIUzI1NiJ9..."}`
- **Error:** `400 Bad Request`, `401 Unauthorized`.

#### 3) Lupa Password (Minta Link Reset via Email)
- **Method & Path:** `POST /api/auth/lupa-password` (Publik)
- **Request Body:** `{"email": "udin@example.com"}`
- **Response (`200 OK`):** `{"pesan": "Jika email terdaftar, link verifikasi reset password telah dikirim ke email tersebut"}`
- **Catatan:** Email berisi link ke `GET /verifikasi/reset-password?token=...` (berlaku 15 menit, sekali pakai).

#### 4) Reset Password via Token Email (JSON API)
- **Method & Path:** `POST /api/auth/reset-password` (Publik)
- **Request Body:** `{"token": "<token_dari_link_email>", "passwordBaru": "passwordBaru123"}`
- **Response (`200 OK`):** `{"pesan": "Password berhasil diubah"}`
- *(Halaman web browser tersedia di `GET/POST /verifikasi/reset-password?token=...`.)*

#### 5) Ganti PIN via Token Email (JSON API)
- **Method & Path:** `POST /api/auth/ganti-pin` (Publik)
- **Request Body:** `{"token": "<token_dari_link_email>", "pinBaru": "654321"}`
- **Response (`200 OK`):** `{"pesan": "PIN transaksi berhasil diubah"}`
- *(Halaman web browser tersedia di `GET/POST /verifikasi/ganti-pin?token=...`.)*

---

### B. Akun, Nomor Rekening & PIN (`/api/users`)

#### 6) Profil & Saldo Saya
- **Method & Path:** `GET /api/users/me` (Bearer token)
- **Response Sukses (`200 OK`):**
  ```json
  {
    "id": 1,
    "nama": "Udin",
    "email": "udin@example.com",
    "nomorRekening": "8849271501",
    "sudahAturPin": false,
    "saldo": 100000.00,
    "dibuatPada": "2026-12-18T04:40:12.345678"
  }
  ```

#### 7) Cek Pemilik Nomor Rekening Tujuan
- **Method & Path:** `GET /api/users/cek-rekening?nomor=8829384702` (Bearer token)
- **Response Sukses (`200 OK`):**
  ```json
  {
    "nomorRekening": "8829384702",
    "nama": "Budi"
  }
  ```
- **Privasi:** Tidak mengembalikan `email` ataupun `saldo` penerima.
- **Error:** `400 Bad Request` (format rekening salah atau rekening milik sendiri), `404 Not Found`.

#### 8) Atur PIN Pertama Kali
- **Method & Path:** `PUT /api/users/pin` (Bearer token)
- **Request Body:** `{"pin": "123456"}` (tepat 6 digit angka)
- **Response Sukses (`200 OK`):** `{"pesan": "PIN transaksi pertama kali berhasil diatur"}`
- **Error:** `403 Forbidden` jika PIN sudah pernah diatur sebelumnya (penggantian selanjutnya wajib lewat email).

#### 9) Minta Link Ganti PIN ke Email
- **Method & Path:** `POST /api/users/minta-ganti-pin` (Bearer token)
- **Response Sukses (`200 OK`):** `{"pesan": "Link verifikasi ganti PIN telah dikirim ke email Anda"}`
- **Error:** `400 Bad Request` jika user belum mengatur PIN pertama kali.

#### 10) Minta Link Ganti Password ke Email
- **Method & Path:** `POST /api/users/minta-ganti-password` (Bearer token)
- **Response Sukses (`200 OK`):** `{"pesan": "Link verifikasi ganti password telah dikirim ke email Anda"}`

---

### C. Transaksi, Top Up & Riwayat (`/api/transaksi`)

#### 11) Transfer Antar Rekening (Wajib PIN 6-Digit)
- **Method & Path:** `POST /api/transaksi/transfer` (Bearer token)
- **Request Body:**
  ```json
  {
    "nomorRekeningPenerima": "8829384702",
    "jumlah": 25000.00,
    "catatan": "Bayar makan siang",
    "pin": "123456"
  }
  ```
- **Response Sukses (`201 Created`):**
  ```json
  {
    "id": 10,
    "jenis": "TRANSFER",
    "nomorRekeningPengirim": "8849271501",
    "namaPengirim": "Udin",
    "nomorRekeningPenerima": "8829384702",
    "namaPenerima": "Budi",
    "jumlah": 25000.00,
    "catatan": "Bayar makan siang",
    "status": "BERHASIL",
    "dibuatPada": "2026-12-21T12:20:00.123456"
  }
  ```
- **Kemungkinan Error:**
  - `400 Bad Request` — validasi gagal, belum atur PIN, transfer ke rekening sendiri, jumlah `<= 0`, atau `"Saldo tidak mencukupi"`.
  - `401 Unauthorized` — token tidak valid atau `"PIN transaksi salah"`.
  - `404 Not Found` — `"Nomor rekening penerima tidak ditemukan"`.

#### 12) Buat Order Top Up Saldo via iPaymu Direct Payment (VA & QRIS)
- **Method & Path:** `POST /api/transaksi/topup` (Bearer token)
- **Aturan:** Saldo **tidak** langsung bertambah dari endpoint ini. Endpoint membuat transaksi langsung di iPaymu Sandbox (`POST /api/v2/payment/direct`) berstatus `PENDING` sehingga langsung tercatat di dashboard `sandbox.ipaymu.com` serta mengembalikan nomor Virtual Account atau QRIS string untuk ditampilkan di aplikasi. Saldo bertambah setelah webhook iPaymu (`POST /api/webhooks/ipaymu`) terverifikasi atau sinkronisasi status berhasil.
- **Request Body:**
  ```json
  {
    "jumlah": 100000,
    "catatan": "Top Up via Bank BNI",
    "metodePembayaran": "va",
    "channelPembayaran": "bni"
  }
  ```
- **Pilihan `metodePembayaran` & `channelPembayaran`:**
  - QRIS: `metodePembayaran: "qris"`, `channelPembayaran: "qris"` (default jika kosong)
  - Virtual Account: `metodePembayaran: "va"`, `channelPembayaran`: `"bni"`, `"mandiri"`, `"cimb"`, atau `"bag"`
- **Aturan:** `jumlah` wajib bilangan bulat Rupiah antara `10000` s.d. `10000000`.
- **Response Sukses (`201 Created`):**
  ```json
  {
    "id": 1,
    "orderId": "TOPUP-8849271501-1797910000000-4821",
    "gatewayTransactionId": "262659",
    "jumlah": 100000.00,
    "catatan": "Top Up via Bank BNI",
    "metodePembayaran": "VA - BNI",
    "channelPembayaran": "BNI",
    "kodePembayaran": "000067436230",
    "qrImageUrl": null,
    "kadaluarsaPada": "2026-12-25 16:22:41",
    "snapToken": "TOPUP-8849271501-1797910000000-4821",
    "redirectUrl": null,
    "status": "PENDING",
    "dibuatPada": "2026-12-24T16:10:00.123456",
    "diperbaruiPada": "2026-12-24T16:10:00.123456"
  }
  ```

#### 13) Daftar Order Top Up Saya
- **Method & Path:** `GET /api/transaksi/topup?page=0&size=10` (Bearer token)
- **Response (`200 OK`):** `HalamanResponse<TopUpOrderResponse>` berisi daftar order `PENDING`, `BERHASIL`, dan `GAGAL`.

#### 14) Cek & Sinkronisasi Status Order Top Up
- **Method & Path:** `GET /api/transaksi/topup/{orderId}` (Bearer token)
- **Fungsi:** Mengecek status order milik user login; jika masih `PENDING`, backend langsung menanyakan status ke iPaymu Sandbox (`/transaction` by `gatewayTransactionId` atau `/history` by `referenceId`) dan mengkreditkan saldo secara idempoten apabila sudah `Berhasil` (`status_code = 1`).
- **Response (`200 OK`):** `TopUpOrderResponse` dengan `status` terbaru.

#### 15) Webhook Notifikasi iPaymu (`notifyUrl` / Tes Notify)
- **Method & Path:** `POST /api/webhooks/ipaymu` (Publik, divalidasi lewat header `X-Signature` HMAC-SHA256 menggunakan `IPAYMU_VA`)
- **Fungsi:** Menerima notifikasi status pembayaran (`form-urlencoded` maupun JSON) dari server iPaymu, mengunci order dengan `FOR UPDATE`, menambah saldo user secara idempoten, dan mencatat buku besar `transaksi` (`jenis: TOPUP`).

#### 16) Riwayat Transaksi (Pagination)
- **Method & Path:** `GET /api/transaksi?page=0&size=10` (Bearer token)
- **Response Sukses (`200 OK`):**
  ```json
  {
    "data": [
      {
        "id": 10,
        "jenis": "TRANSFER",
        "arah": "KELUAR",
        "nomorRekeningPengirim": "8849271501",
        "namaPengirim": "Udin",
        "nomorRekeningPenerima": "8829384702",
        "namaPenerima": "Budi",
        "jumlah": 25000.00,
        "catatan": "Bayar makan siang",
        "status": "BERHASIL",
        "dibuatPada": "2026-12-21T12:20:00.123456"
      }
    ],
    "halaman": 0,
    "ukuran": 10,
    "totalData": 1,
    "totalHalaman": 1,
    "adaBerikutnya": false
  }
  ```
- **Catatan UI Mobile:** Untuk `jenis == "TOPUP"`, `arah` bernilai `"MASUK"`, `nomorRekeningPengirim` & `namaPengirim` bernilai `null`.
