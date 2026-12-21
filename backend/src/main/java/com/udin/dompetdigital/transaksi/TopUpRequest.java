package com.udin.dompetdigital.transaksi;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * DTO untuk simulasi pengisian saldo (POST /api/transaksi/topup).
 * Dibatasi minimal Rp 10.000 dan maksimal Rp 10.000.000 per transaksi.
 */
public record TopUpRequest(
        @NotNull(message = "Jumlah top up wajib diisi")
        @DecimalMin(value = "10000.00", message = "Minimal top up adalah Rp 10.000")
        @DecimalMax(value = "10000000.00", message = "Maksimal top up per transaksi adalah Rp 10.000.000")
        @Digits(integer = 17, fraction = 2, message = "Format jumlah maksimal 17 digit dan 2 desimal")
        BigDecimal jumlah,

        @Size(max = 255, message = "Catatan maksimal 255 karakter")
        String catatan
) {}
