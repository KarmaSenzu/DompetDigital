package com.udin.dompetdigital.verifikasi;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * DTO JSON untuk mengganti PIN 6-digit memakai token verifikasi dari link email (POST /api/auth/ganti-pin).
 */
public record GantiPinVerifikasiRequest(
        @NotBlank(message = "Token verifikasi wajib diisi")
        String token,

        @NotBlank(message = "PIN baru wajib diisi")
        @Pattern(regexp = "\\d{6}", message = "PIN baru harus terdiri dari tepat 6 digit angka")
        String pinBaru
) {}
