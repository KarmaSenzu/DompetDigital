package com.udin.dompetdigital.transaksi;

/**
 * Status pencatatan transaksi transfer di tabel "transaksi".
 * Disimpan sebagai teks (EnumType.STRING) di PostgreSQL agar mudah dibaca langsung di database.
 */
public enum StatusTransaksi {
    BERHASIL,
    GAGAL
}
