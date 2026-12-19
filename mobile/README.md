# Dompet Digital — Mobile (Kotlin Android)

Folder ini disiapkan untuk aplikasi frontend Android native (Kotlin).

## Dokumen Wajib Baca Sebelum Ngoding

- Kontrak seluruh endpoint, format JSON, validasi, dan kode error backend ada di: **`../docs/api-contract.md`**.
- Skema arsitektur monorepo & aturan umum proyek ada di: **`../docs/architecture.md`**.

## Panduan Kolaborator

1. Pastikan selalu sinkron dari `main` lalu buat branch baru dengan prefix `feat/mobile-...`:
   ```bash
   git checkout main
   git pull origin main
   git checkout -b feat/mobile-init-project
   ```
2. Inisialisasi proyek Android Studio di dalam folder `mobile/` ini.
3. Simpan token JWT di Android Keystore / EncryptedSharedPreferences (jangan hardcode URL/secret sensitif yang akan di-push).
4. Jika butuh endpoint baru atau perubahan API dari backend, catat di GitHub Issue / diskusikan ke jalur backend (`backend/`), jangan mengedit kode Java di branch `feat/mobile-*`.
5. Setelah selesai per fitur, buka Pull Request ke branch `main`.
