package com.udin.dompetdigital.common;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * DTO standar pembungkus hasil pagination agar struktur JSON stabil dan mudah dikonsumsi Android/Postman.
 * Menghindari warning Spring Data saat men-serialisasi PageImpl secara langsung.
 * Dipakai oleh: TransaksiController.riwayat() (dan fitur pagination lain di masa depan).
 */
public record HalamanResponse<T>(
        List<T> data,
        int halaman,
        int ukuran,
        long totalData,
        int totalHalaman,
        boolean adaBerikutnya
) {
    /**
     * Mengonversi objek Page&lt;T&gt; bawaan Spring Data menjadi HalamanResponse&lt;T&gt;.
     */
    public static <T> HalamanResponse<T> dari(Page<T> page) {
        return new HalamanResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.hasNext()
        );
    }
}
