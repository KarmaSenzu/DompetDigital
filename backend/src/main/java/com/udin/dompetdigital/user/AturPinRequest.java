package com.udin.dompetdigital.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * DTO untuk mengatur atau mengubah PIN transaksi 6-digit (PUT /api/users/pin).
 * Jika user belum pernah mengatur PIN, cukup kirim field "pin".
 * Jika user sudah memiliki PIN dan ingin menggantinya, wajib menyertakan "pinLama".
 */
public record AturPinRequest(
        @NotBlank(message = "PIN wajib diisi")
        @Pattern(regexp = "\\d{6}", message = "PIN harus terdiri dari tepat 6 digit angka")
        String pin,

        String pinLama
) {}
