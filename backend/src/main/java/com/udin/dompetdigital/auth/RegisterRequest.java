package com.udin.dompetdigital.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO (Data Transfer Object) khusus untuk menampung JSON body saat POST /api/auth/register.
 * Fungsi: membatasi field yang boleh diisi klien (hanya nama, email, password) agar field sensitif
 * seperti "saldo" tidak bisa disuntikkan dari luar (mirip $fillable / FormRequest validated() di Laravel),
 * sekaligus memvalidasi format input sebelum menyentuh controller/database.
 * Dikirim dari: Postman/Android -> diterima oleh AuthController.register().
 */
public record RegisterRequest(
        @NotBlank(message = "Nama wajib diisi")
        @Size(max = 100, message = "Nama maksimal 100 karakter")
        String nama,

        @NotBlank(message = "Email wajib diisi")
        @Email(message = "Format email tidak valid")
        String email,

        @NotBlank(message = "Password wajib diisi")
        @Size(min = 8, max = 72, message = "Password minimal 8 karakter dan maksimal 72 karakter")
        String password
) {}