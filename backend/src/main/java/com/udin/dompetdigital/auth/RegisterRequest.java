package com.udin.dompetdigital.auth;

/**
 * DTO (Data Transfer Object) khusus untuk menampung JSON body saat POST /api/auth/register.
 * Fungsi: membatasi field yang boleh diisi klien (hanya nama, email, password) agar field sensitif
 * seperti "saldo" tidak bisa disuntikkan dari luar (mirip $fillable / FormRequest validated() di Laravel).
 * Dikirim dari: Postman/Android -> diterima oleh AuthController.register().
 */
public record RegisterRequest(
        String nama,
        String email,
        String password
) {}