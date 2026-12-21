package com.udin.dompetdigital.pembayaran;

/**
 * Payload notifikasi webhook HTTP POST yang dikirim server Midtrans ke POST /api/webhooks/midtrans.
 * Nama field memakai snake_case persis sesuai JSON resmi Midtrans agar dapat dideserialisasi langsung.
 */
public record MidtransWebhookPayload(
        String order_id,
        String status_code,
        String gross_amount,
        String transaction_status,
        String fraud_status,
        String payment_type,
        String signature_key
) {}
