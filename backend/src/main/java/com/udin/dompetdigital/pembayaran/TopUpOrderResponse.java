package com.udin.dompetdigital.pembayaran;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO balasan order Top Up Midtrans Snap untuk Postman &amp; aplikasi Android.
 */
public record TopUpOrderResponse(
        Long id,
        String orderId,
        BigDecimal jumlah,
        String catatan,
        String metodePembayaran,
        String snapToken,
        String redirectUrl,
        StatusPembayaranTopUp status,
        LocalDateTime dibuatPada,
        LocalDateTime diperbaruiPada
) {
    public static TopUpOrderResponse dari(PembayaranTopUp order) {
        return new TopUpOrderResponse(
                order.getId(),
                order.getOrderId(),
                order.getJumlah(),
                order.getCatatan(),
                order.getMetodePembayaran(),
                order.getSnapToken(),
                order.getRedirectUrl(),
                order.getStatus(),
                order.getDibuatPada(),
                order.getDiperbaruiPada()
        );
    }
}
