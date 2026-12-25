package com.udin.dompetdigital.pembayaran;

import com.udin.dompetdigital.common.HalamanResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller endpoint Top Up melalui Payment Gateway iPaymu (/api/transaksi/topup/**).
 * Wajib membawa Bearer token JWT. Saldo tidak langsung bertambah dari request ini,
 * melainkan setelah pembayaran diselesaikan di iPaymu dan terverifikasi.
 */
@RestController
@RequestMapping("/api/transaksi/topup")
public class PembayaranTopUpController {

    private final PembayaranTopUpService pembayaranTopUpService;

    public PembayaranTopUpController(PembayaranTopUpService pembayaranTopUpService) {
        this.pembayaranTopUpService = pembayaranTopUpService;
    }

    /**
     * Endpoint POST /api/transaksi/topup.
     * Membuat transaksi iPaymu Direct Payment (Virtual Account atau QRIS) dan mengembalikan
     * nomor VA / string QRIS serta TransactionId iPaymu (201 Created).
     */
    @PostMapping
    public ResponseEntity<TopUpOrderResponse> buatOrder(Authentication authentication,
                                                        @Valid @RequestBody TopUpRequest request) {
        TopUpOrderResponse hasil = pembayaranTopUpService.buatOrderTopUp(authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(hasil);
    }

    /**
     * Endpoint GET /api/transaksi/topup?page=0&amp;size=10.
     * Mengembalikan daftar pesanan Top Up (termasuk PENDING / GAGAL / BERHASIL) milik user login.
     */
    @GetMapping
    public ResponseEntity<HalamanResponse<TopUpOrderResponse>> daftarOrder(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(pembayaranTopUpService.daftarOrder(authentication.getName(), page, size));
    }

    /**
     * Endpoint GET /api/transaksi/topup/{orderId}.
     * Mengecek &amp; menyinkronkan status order Top Up milik user ke server iPaymu Sandbox.
     */
    @GetMapping("/{orderId}")
    public ResponseEntity<TopUpOrderResponse> cekStatus(Authentication authentication,
                                                        @PathVariable String orderId) {
        return ResponseEntity.ok(pembayaranTopUpService.cekDanSinkronStatus(authentication.getName(), orderId));
    }
}
