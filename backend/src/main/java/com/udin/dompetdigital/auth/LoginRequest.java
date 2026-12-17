package com.udin.dompetdigital.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * DTO (Data Transfer Object) untuk menampung JSON body saat POST /api/auth/login.
 * Fungsi: menggantikan Map&lt;String, String&gt; agar input login bisa divalidasi otomatis oleh Spring Validation
 * sebelum masuk ke logika AuthController.login().
 * Dikirim dari: Postman/Android -&gt; diterima oleh AuthController.login().
 */
public record LoginRequest(
        @NotBlank(message = "Email wajib diisi")
        @Email(message = "Format email tidak valid")
        String email,

        @NotBlank(message = "Password wajib diisi")
        String password
) {}
