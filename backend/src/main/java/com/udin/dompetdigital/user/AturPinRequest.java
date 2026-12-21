package com.udin.dompetdigital.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * DTO untuk mengatur PIN transaksi 6-digit PERTAMA KALI (PUT /api/users/pin).
 * Penggantian PIN selanjutnya wajib melalui verifikasi link email (POST /api/users/minta-ganti-pin).
 */
public record AturPinRequest(
        @NotBlank(message = "PIN wajib diisi")
        @Pattern(regexp = "\\d{6}", message = "PIN harus terdiri dari tepat 6 digit angka")
        String pin
) {}
