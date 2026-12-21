package com.udin.dompetdigital.transaksi;

/**
 * Jenis transaksi yang tercatat pada tabel "transaksi".
 * TRANSFER = perpindahan dana antar dua rekening; TOPUP = pengisian saldo ke rekening tujuan.
 */
public enum JenisTransaksi {
    TRANSFER,
    TOPUP
}
