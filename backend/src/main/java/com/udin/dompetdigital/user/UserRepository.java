package com.udin.dompetdigital.user;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

/**
 * Penghubung ke tabel "users" di PostgreSQL (mirip query Eloquent di Laravel).
 * Dengan extends JpaRepository<User, Long>, Spring Data JPA otomatis membuatkan method dasar
 * seperti save(), findById(), findAll(), delete() tanpa perlu tulis SQL manual.
 * Dipanggil oleh: AuthController (register & login) dan UserController (profilSaya).
 */
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Spring otomatis menerjemahkan nama method ini menjadi query:
     * SELECT * FROM users WHERE email = ?
     * Mengembalikan Optional agar kita wajib mengecek apakah user ada atau kosong (menghindari NullPointerException).
     */
    Optional<User> findByEmail(String email);

    /**
     * Mengecek apakah email terdaftar di tabel "users" tanpa memuat seluruh data user (lebih ringan dari findByEmail).
     * Dipakai oleh: JwtFilter untuk memastikan pemilik token JWT masih ada di database.
     */
    boolean existsByEmail(String email);
}