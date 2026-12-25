package com.udin.dompetdigital.pembayaran;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO balasan order Top Up iPaymu Direct Payment untuk Postman &amp; aplikasi Android.
 * Menyediakan gatewayTransactionId (Trx ID di dashboard iPaymu), channelPembayaran (QRIS / BNI / Mandiri / dll),
 * kodePembayaran (Nomor Virtual Account atau string QRIS), qrImageUrl, dan kadaluarsaPada.
 */
public record TopUpOrderResponse(
        Long id,
        String orderId,
        String gatewayTransactionId,
        BigDecimal jumlah,
        String catatan,
        String metodePembayaran,
        String channelPembayaran,
        String kodePembayaran,
        String qrImageUrl,
        String kadaluarsaPada,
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
                order.getGatewayTransactionId(),
                order.getJumlah(),
                order.getCatatan(),
                order.getMetodePembayaran(),
                order.getChannelPembayaran(),
                order.getKodePembayaran(),
                order.getQrImageUrl(),
                order.getKadaluarsaPada(),
                order.getSnapToken(),
                order.getRedirectUrl(),
                order.getStatus(),
                order.getDibuatPada(),
                order.getDiperbaruiPada()
        );
    }
}
