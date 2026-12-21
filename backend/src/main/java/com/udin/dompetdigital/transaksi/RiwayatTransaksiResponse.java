package com.udin.dompetdigital.transaksi;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO item riwayat transaksi dari sudut pandang user yang sedang login.
 * Menyertakan jenis (TRANSFER / TOPUP) dan arah (MASUK / KELUAR) tanpa mengekspos email pihak lain.
 */
public record RiwayatTransaksiResponse(
        Long id,
        JenisTransaksi jenis,
        String arah,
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
     * Mengonversi Entity Transaksi menjadi RiwayatTransaksiResponse berdasarkan ID user yang sedang login.
     */
    public static RiwayatTransaksiResponse dari(Transaksi transaksi, Long userId) {
        boolean adalahPengirim = transaksi.getPengirim() != null
                && transaksi.getPengirim().getId().equals(userId);
        String arah = adalahPengirim ? "KELUAR" : "MASUK";
        return new RiwayatTransaksiResponse(
                transaksi.getId(),
                transaksi.getJenis(),
                arah,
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
