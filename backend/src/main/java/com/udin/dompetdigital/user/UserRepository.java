package com.udin.dompetdigital.user;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

/**
 * Penghubung ke tabel "users" di PostgreSQL (mirip query Eloquent di Laravel).
 * Dengan extends JpaRepository<User, Long>, Spring Data JPA otomatis membuatkan method dasar
 * seperti save(), findById(), findAll(), delete() tanpa perlu tulis SQL manual.
 * Dipanggil oleh: AuthController, UserController, JwtFilter, dan TransaksiService.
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

    /**
     * Mengambil hanya ID user berdasarkan email tanpa memuat entity User ke cache Hibernate.
     * Dipakai oleh: TransaksiService sebelum melakukan row-level locking agar urutan kunci deterministik (cegah deadlock).
     */
    @Query("SELECT u.id FROM User u WHERE u.email = :email")
    Optional<Long> findIdByEmail(@Param("email") String email);

    /**
     * Mengecek apakah nomor rekening sudah dipakai oleh akun lain saat generate rekening baru.
     */
    boolean existsByNomorRekening(String nomorRekening);

    /**
     * Mencari User berdasarkan nomor rekening (dipakai untuk pratinjau nama pemilik rekening di endpoint cek-rekening).
     */
    Optional<User> findByNomorRekening(String nomorRekening);

    /**
     * Mengambil hanya ID user berdasarkan nomor rekening untuk urutan locking yang deterministik saat transfer.
     */
    @Query("SELECT u.id FROM User u WHERE u.nomorRekening = :nomorRekening")
    Optional<Long> findIdByNomorRekening(@Param("nomorRekening") String nomorRekening);

    /**
     * Mengambil User sekaligus mengunci barisnya di PostgreSQL (SELECT ... FOR UPDATE) selama transaksi berjalan.
     * Dipakai oleh: TransaksiService.transfer() untuk mencegah race condition / double spending.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") Long id);
}