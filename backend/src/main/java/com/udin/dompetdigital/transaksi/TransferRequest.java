package com.udin.dompetdigital.transaksi;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * DTO untuk menampung JSON body saat POST /api/transaksi/transfer.
 * Identitas tujuan memakai nomor rekening (bukan email demi menjaga privasi pengguna),
 * dan wajib menyertakan PIN transaksi 6-digit untuk otorisasi transfer.
 */
public record TransferRequest(
        @NotBlank(message = "Nomor rekening penerima wajib diisi")
        @Pattern(regexp = "\\d{10,20}", message = "Nomor rekening penerima harus 10 sampai 20 digit angka")
        String nomorRekeningPenerima,

        @NotNull(message = "Jumlah transfer wajib diisi")
        @DecimalMin(value = "0.01", message = "Jumlah transfer harus lebih dari 0")
        @Digits(integer = 17, fraction = 2, message = "Format jumlah maksimal 17 digit dan 2 desimal")
        BigDecimal jumlah,

        @Size(max = 255, message = "Catatan maksimal 255 karakter")
        String catatan,

        @NotBlank(message = "PIN transaksi wajib diisi")
        @Pattern(regexp = "\\d{6}", message = "PIN transaksi harus 6 digit angka")
        String pin
) {}
