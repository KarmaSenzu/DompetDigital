package com.udin.dompetdigital.common;

import org.springframework.http.HttpStatus;

/**
 * RuntimeException khusus aturan bisnis/aplikasi (misalnya saldo tidak cukup, target tidak ditemukan).
 * Dibuat agar layer @Service cukup melempar exception tanpa harus mengurus HTTP ResponseEntity.
 * Ditangkap oleh: GlobalExceptionHandler -> diubah menjadi JSON ApiError dengan HttpStatus yang sesuai.
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String pesan) {
        super(pesan);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
