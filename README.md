# Dompet Digital (Full Stack Monorepo)

Aplikasi dompet digital sederhana sebagai proyek portofolio backend & full stack.

## Struktur Repository

```text
DompetDigital/
├── backend/    # REST API Backend (Java 21 + Spring Boot 4.2.0 + PostgreSQL)
├── mobile/     # Aplikasi Android Native (Kotlin) — dikerjakan di jalur kolaborator
└── docs/       # Skema arsitektur, kontrak API, dan rencana kerja (task_plan.md)
```

## Menjalankan Backend Secara Lokal

1. Masuk ke folder `backend/`:
   ```bash
   cd backend
   ```
2. Salin `.env.example` menjadi `.env` lalu isi kredensial PostgreSQL & `JWT_SECRET`:
   ```bash
   cp .env.example .env
   ```
3. Jalankan aplikasi:
   ```bash
   ./mvnw spring-boot:run
   ```
   *(Di IntelliJ IDEA: klik kanan `backend/pom.xml` → **Add as Maven Project**, lalu jalankan `DompetDigitalApplication`.)*

## Menjalankan via Docker (dari root repository)

Pastikan `backend/.env` sudah terisi, lalu jalankan:
```bash
docker compose up --build -d
```

## Skema Database (Flyway)

Migrasi database dikelola oleh Flyway di `backend/src/main/resources/db/migration/` (`ddl-auto=validate`). Setiap menambah tabel baru di migrasi, aktifkan RLS tanpa policy di Supabase Dashboard.

## Alur Kolaborasi GitHub

- `main` → branch stabil (siap dijalankan & deploy). Tidak push langsung untuk fitur baru.
- `feat/backend-<nama>` → branch pengembangan REST API Spring Boot.
- `feat/mobile-<nama>` → branch pengembangan frontend Android Kotlin.
- `docs/<nama>` / `chore/<nama>` → pembaruan dokumentasi, konfigurasi, atau struktur repo.
- Gunakan Conventional Commits (`feat:`, `fix:`, `docs:`, `refactor:`, `chore:`) dan buka Pull Request ke `main`.
