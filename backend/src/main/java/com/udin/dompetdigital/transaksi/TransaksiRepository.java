package com.udin.dompetdigital.transaksi;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Penghubung ke tabel "transaksi" di PostgreSQL (mirip Eloquent Transaksi di Laravel).
 * Dipanggil oleh: TransaksiService untuk menyimpan catatan transfer dan mengambil riwayat transaksi per user.
 */
public interface TransaksiRepository extends JpaRepository<Transaksi, Long> {

    /**
     * Mengambil riwayat transaksi milik user tertentu (baik sebagai pengirim maupun penerima) dengan pagination.
     * Memakai LEFT JOIN FETCH untuk pengirim karena transaksi TOPUP tidak memiliki pengirim (pengirim_id = NULL).
     * countQuery dipisah agar Hibernate menghitung total baris tanpa ikut melakukan JOIN FETCH.
     */
    @Query(
            value = "SELECT t FROM Transaksi t LEFT JOIN FETCH t.pengirim JOIN FETCH t.penerima "
                    + "WHERE t.penerima.id = :userId OR (t.pengirim IS NOT NULL AND t.pengirim.id = :userId)",
            countQuery = "SELECT COUNT(t) FROM Transaksi t WHERE t.penerima.id = :userId OR (t.pengirim IS NOT NULL AND t.pengirim.id = :userId)"
    )
    Page<Transaksi> findRiwayatByUserId(@Param("userId") Long userId, Pageable pageable);
}
