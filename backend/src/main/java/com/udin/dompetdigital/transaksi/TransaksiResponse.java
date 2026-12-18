package com.udin.dompetdigital.transaksi;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO balasan API setelah transfer berhasil dilakukan.
 * Fungsi: menampilkan detail ringkas transaksi tanpa membocorkan seluruh object Entity User (terutama password &amp; saldo lawan).
 * Dibuat oleh: TransaksiService.transfer() -> dikirim lewat TransaksiController sebagai JSON 201 Created.
 */
public record TransaksiResponse(
        Long id,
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
     * Mengonversi Entity Transaksi menjadi DTO TransaksiResponse yang aman dikirim ke klien.
     */
    public static TransaksiResponse dari(Transaksi transaksi) {
        return new TransaksiResponse(
                transaksi.getId(),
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
