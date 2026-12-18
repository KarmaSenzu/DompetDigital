package com.udin.dompetdigital.transaksi;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * DTO untuk menampung JSON body saat POST /api/transaksi/transfer.
 * Fungsi: memvalidasi email penerima, nominal transfer (BigDecimal, wajib > 0 dan maksimal 2 angka di belakang koma),
 * serta catatan opsional sebelum diproses oleh TransaksiService.
 * Dikirim dari: Postman/Android -> diterima TransaksiController.transfer() -> diproses TransaksiService.
 */
public record TransferRequest(
        @NotBlank(message = "Email penerima wajib diisi")
        @Email(message = "Format email penerima tidak valid")
        String emailPenerima,

        @NotNull(message = "Jumlah transfer wajib diisi")
        @DecimalMin(value = "0.01", message = "Jumlah transfer harus lebih dari 0")
        @Digits(integer = 17, fraction = 2, message = "Format jumlah maksimal 17 digit dan 2 desimal")
        BigDecimal jumlah,

        @Size(max = 255, message = "Catatan maksimal 255 karakter")
        String catatan
) {}
