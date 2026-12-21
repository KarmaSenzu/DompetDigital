package com.udin.dompetdigital.user;

/**
 * DTO balasan pratinjau pemilik nomor rekening tujuan sebelum transfer dieksekusi.
 * Hanya mengekspos nomorRekening dan nama pemilik — tidak pernah mengirim email atau saldo demi privasi.
 * Dipakai oleh: UserController.cekRekening().
 */
public record CekRekeningResponse(
        String nomorRekening,
        String nama
) {}
