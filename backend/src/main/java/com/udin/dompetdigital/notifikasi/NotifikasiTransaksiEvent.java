package com.udin.dompetdigital.notifikasi;

/**
 * Domain event internal Spring yang diterbitkan saat transaksi saldo masuk berhasil.
 * Diproses oleh NotifikasiSseService pada fase AFTER_COMMIT agar client selalu menerima
 * data saldo dan riwayat terbaru yang sudah tersimpan permanen di database.
 */
public record NotifikasiTransaksiEvent(
        Long userId,
        NotifikasiEvent event
) {
}
