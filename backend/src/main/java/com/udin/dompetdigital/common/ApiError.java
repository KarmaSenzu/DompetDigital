package com.udin.dompetdigital.common;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * DTO standar untuk seluruh response error API agar format JSON seragam bagi klien (Postman &amp; Android).
 * Fungsi: memastikan pesan error selalu memiliki struktur tetap {status, pesan, errors, waktu}.
 * Dipakai oleh: GlobalExceptionHandler -&gt; dikirim sebagai JSON response ke klien.
 */
public record ApiError(
        int status,
        String pesan,
        Map<String, String> errors,
        LocalDateTime waktu
) {
    /**
     * Helper untuk membuat ApiError tanpa rincian error per-field (errors diisi Map kosong).
     */
    public static ApiError dari(int status, String pesan) {
        return new ApiError(status, pesan, Map.of(), LocalDateTime.now());
    }

    /**
     * Helper untuk membuat ApiError dengan rincian error per-field (khusus error validasi input).
     */
    public static ApiError validasi(int status, String pesan, Map<String, String> errors) {
        return new ApiError(status, pesan, errors, LocalDateTime.now());
    }
}
