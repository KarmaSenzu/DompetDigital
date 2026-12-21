package com.udin.dompetdigital.transaksi;

import com.udin.dompetdigital.common.HalamanResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller untuk endpoint transaksi (/api/transaksi/**), wajib menyertakan Bearer token JWT.
 * Controller ini sengaja dibuat tipis: hanya validasi input (@Valid), ambil identitas pengirim dari token,
 * lalu menyerahkan seluruh proses bisnis ke TransaksiService.
 */
@RestController
@RequestMapping("/api/transaksi")
public class TransaksiController {

    private final TransaksiService transaksiService;

    public TransaksiController(TransaksiService transaksiService) {
        this.transaksiService = transaksiService;
    }

    /**
     * Endpoint POST /api/transaksi/transfer.
     * Alur: ambil email pengirim dari Authentication (diset JwtFilter) -> validasi TransferRequest (termasuk PIN 6-digit)
     * -> panggil TransaksiService.transfer() -> balas 201 Created dengan TransaksiResponse.
     */
    @PostMapping("/transfer")
    public ResponseEntity<TransaksiResponse> transfer(Authentication authentication,
                                                      @Valid @RequestBody TransferRequest request) {
        TransaksiResponse hasil = transaksiService.transfer(authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(hasil);
    }

    /**
     * Endpoint POST /api/transaksi/topup.
     * Simulasi isi saldo untuk akun yang sedang login -> balas 201 Created dengan TransaksiResponse.
     */
    @PostMapping("/topup")
    public ResponseEntity<TransaksiResponse> topUp(Authentication authentication,
                                                   @Valid @RequestBody TopUpRequest request) {
        TransaksiResponse hasil = transaksiService.topUp(authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(hasil);
    }

    /**
     * Endpoint GET /api/transaksi?page=0&amp;size=10.
     * Mengembalikan daftar riwayat transaksi milik user yang login (urut terbaru) beserta metadata pagination.
     */
    @GetMapping
    public ResponseEntity<HalamanResponse<RiwayatTransaksiResponse>> riwayat(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(transaksiService.riwayat(authentication.getName(), page, size));
    }
}
