package com.udin.dompetdigital.transaksi;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO item riwayat transaksi dari sudut pandang user yang sedang login.
 * Selain detail transfer, menyertakan field "arah" (MASUK / KELUAR) agar UI mobile mudah membedakan
 * uang masuk dan uang keluar.
 * Dibuat oleh: TransaksiService.riwayat() -> dikirim lewat TransaksiController sebagai JSON.
 */
public record RiwayatTransaksiResponse(
        Long id,
        String arah,
        String emailPengirim,
        String namaPengirim,
        String emailPenerima,
        String namaPenerima,
        BigDecimal jumlah,
        String catatan,
        StatusTransaksi status,
        LocalDateTime dibuatPada
) {
    /**
     * Mengonversi Entity Transaksi menjadi RiwayatTransaksiResponse berdasarkan ID user yang sedang login.
     */
    public static RiwayatTransaksiResponse dari(Transaksi transaksi, Long userId) {
        String arah = transaksi.getPengirim().getId().equals(userId) ? "KELUAR" : "MASUK";
        return new RiwayatTransaksiResponse(
                transaksi.getId(),
                arah,
                transaksi.getPengirim().getEmail(),
                transaksi.getPengirim().getNama(),
                transaksi.getPenerima().getEmail(),
                transaksi.getPenerima().getNama(),
                transaksi.getJumlah(),
                transaksi.getCatatan(),
                transaksi.getStatus(),
                transaksi.getDibuatPada()
        );
    }
}
