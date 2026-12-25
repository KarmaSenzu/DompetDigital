package com.udin.dompetdigital.notifikasi;

import java.math.BigDecimal;

/**
 * Payload event Server-Sent Events (SSE) yang dikirim real-time ke perangkat penerima
 * saat transfer masuk atau top up selesai diverifikasi.
 */
public record NotifikasiEvent(
        String jenis,
        String judul,
        String pesan,
        Long transaksiId,
        BigDecimal jumlah
) {
}
