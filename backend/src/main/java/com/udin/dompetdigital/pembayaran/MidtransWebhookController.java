package com.udin.dompetdigital.pembayaran;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Controller publik penerima Webhook HTTP Notification dari server Midtrans (/api/webhooks/midtrans).
 * Dibebaskan dari JWT di SecurityConfig karena dipanggil langsung oleh server Midtrans;
 * keamanannya dijaga melalui verifikasi SHA-512 signature_key di PembayaranTopUpService.
 */
@RestController
@RequestMapping("/api/webhooks")
public class MidtransWebhookController {

    private final PembayaranTopUpService pembayaranTopUpService;

    public MidtransWebhookController(PembayaranTopUpService pembayaranTopUpService) {
        this.pembayaranTopUpService = pembayaranTopUpService;
    }

    @PostMapping("/midtrans")
    public ResponseEntity<Map<String, String>> notifikasiMidtrans(@RequestBody MidtransWebhookPayload payload) {
        pembayaranTopUpService.tanganiWebhook(payload);
        return ResponseEntity.ok(Map.of("pesan", "OK"));
    }
}
