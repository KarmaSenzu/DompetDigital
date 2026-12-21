package com.udin.dompetdigital.pembayaran;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * DTO permintaan membuat transaksi pembayaran Top Up melalui Midtrans Snap (POST /api/transaksi/topup).
 * Midtrans IDR mewajibkan nominal bulat Rupiah (tanpa sen), dibatasi Rp 10.000 s.d. Rp 10.000.000.
 */
public record TopUpRequest(
        @NotNull(message = "Jumlah top up wajib diisi")
        @DecimalMin(value = "10000", message = "Minimal top up adalah Rp 10.000")
        @DecimalMax(value = "10000000", message = "Maksimal top up per transaksi adalah Rp 10.000.000")
        @Digits(integer = 17, fraction = 0, message = "Nominal top up harus bilangan bulat Rupiah")
        BigDecimal jumlah,

        @Size(max = 255, message = "Catatan maksimal 255 karakter")
        String catatan
) {}
