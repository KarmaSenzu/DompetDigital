package com.udin.dompetdigital.verifikasi;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * Repository JPA untuk tabel "token_verifikasi".
 * Dipakai oleh: VerifikasiService untuk mencari token berdasarkan SHA-256 hash dan menonaktifkan token lama.
 */
public interface TokenVerifikasiRepository extends JpaRepository<TokenVerifikasi, Long> {

    /**
     * Mencari token sekaligus memuat User pemiliknya dalam 1 query (JOIN FETCH).
     */
    @Query("SELECT t FROM TokenVerifikasi t JOIN FETCH t.user WHERE t.tokenHash = :tokenHash")
    Optional<TokenVerifikasi> findByTokenHashWithUser(@Param("tokenHash") String tokenHash);

    /**
     * Menonaktifkan semua token lama yang belum terpakai untuk user dan jenis tertentu
     * sebelum menerbitkan link baru.
     */
    @Modifying
    @Query("UPDATE TokenVerifikasi t SET t.sudahDipakai = true "
            + "WHERE t.user.id = :userId AND t.jenis = :jenis AND t.sudahDipakai = false")
    void nonaktifkanTokenLama(@Param("userId") Long userId, @Param("jenis") JenisTokenVerifikasi jenis);
}
