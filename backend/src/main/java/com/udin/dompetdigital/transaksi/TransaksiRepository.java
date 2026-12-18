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
     * JOIN FETCH memuat relasi pengirim &amp; penerima sekaligus dalam 1 query untuk menghindari masalah N+1 query.
     * countQuery dipisah agar Hibernate menghitung total baris tanpa ikut melakukan JOIN FETCH.
     */
    @Query(
            value = "SELECT t FROM Transaksi t JOIN FETCH t.pengirim JOIN FETCH t.penerima "
                    + "WHERE t.pengirim.id = :userId OR t.penerima.id = :userId",
            countQuery = "SELECT COUNT(t) FROM Transaksi t WHERE t.pengirim.id = :userId OR t.penerima.id = :userId"
    )
    Page<Transaksi> findRiwayatByUserId(@Param("userId") Long userId, Pageable pageable);
}
