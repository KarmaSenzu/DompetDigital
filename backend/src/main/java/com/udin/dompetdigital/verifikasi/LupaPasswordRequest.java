package com.udin.dompetdigital.verifikasi;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * DTO permintaan kirim link reset password ke email (POST /api/auth/lupa-password).
 */
public record LupaPasswordRequest(
        @NotBlank(message = "Email wajib diisi")
        @Email(message = "Format email tidak valid")
        String email
) {}
