package com.udin.dompetdigital.verifikasi;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO JSON untuk mengganti password memakai token verifikasi dari link email (POST /api/auth/reset-password).
 */
public record ResetPasswordRequest(
        @NotBlank(message = "Token verifikasi wajib diisi")
        String token,

        @NotBlank(message = "Password baru wajib diisi")
        @Size(min = 8, max = 72, message = "Password baru minimal 8 karakter dan maksimal 72 karakter")
        String passwordBaru
) {}
