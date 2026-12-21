package com.udin.dompetdigital.pembayaran;

/**
 * Status siklus pembayaran Top Up melalui Payment Gateway Midtrans.
 * PENDING = order sudah dibuat di Midtrans Snap, menunggu pembayaran user (saldo belum bertambah).
 * BERHASIL = pembayaran sudah dikonfirmasi settlement/capture oleh Midtrans (saldo sudah ditambah & masuk buku besar).
 * GAGAL = pembayaran kedaluwarsa, dibatalkan, atau ditolak oleh Midtrans.
 */
public enum StatusPembayaranTopUp {
    PENDING,
    BERHASIL,
    GAGAL
}
