package com.udin.dompetdigital.transaksi;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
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
     * Alur: ambil email pengirim dari Authentication (diset JwtFilter) -> validasi TransferRequest
     * -> panggil TransaksiService.transfer() -> balas 201 Created dengan TransaksiResponse.
     */
    @PostMapping("/transfer")
    public ResponseEntity<TransaksiResponse> transfer(Authentication authentication,
                                                      @Valid @RequestBody TransferRequest request) {
        TransaksiResponse hasil = transaksiService.transfer(authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(hasil);
    }
}
