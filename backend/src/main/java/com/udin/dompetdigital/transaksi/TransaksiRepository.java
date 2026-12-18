package com.udin.dompetdigital.transaksi;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Penghubung ke tabel "transaksi" di PostgreSQL (mirip Eloquent Transaksi di Laravel).
 * Dipanggil oleh: TransaksiService untuk menyimpan catatan transfer (dan nanti query riwayat transaksi).
 */
public interface TransaksiRepository extends JpaRepository<Transaksi, Long> {
}
