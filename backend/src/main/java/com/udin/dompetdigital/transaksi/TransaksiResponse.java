package com.udin.dompetdigital.transaksi;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO balasan API setelah transaksi (transfer atau top up) berhasil dilakukan.
 * Memakai nomorRekening dan nama tanpa mengekspos email maupun password/saldo pihak lain.
 */
public record TransaksiResponse(
        Long id,
        JenisTransaksi jenis,
        String nomorRekeningPengirim,
        String namaPengirim,
        String nomorRekeningPenerima,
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
                transaksi.getJenis(),
                transaksi.getPengirim() != null ? transaksi.getPengirim().getNomorRekening() : null,
                transaksi.getPengirim() != null ? transaksi.getPengirim().getNama() : null,
                transaksi.getPenerima().getNomorRekening(),
                transaksi.getPenerima().getNama(),
                transaksi.getJumlah(),
                transaksi.getCatatan(),
                transaksi.getStatus(),
                transaksi.getDibuatPada()
        );
    }
}
