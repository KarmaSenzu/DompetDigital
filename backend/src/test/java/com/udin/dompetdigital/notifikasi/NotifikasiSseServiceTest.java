package com.udin.dompetdigital.notifikasi;

import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * Unit test untuk NotifikasiSseService: memastikan pendaftaran emitter per user,
 * pengiriman event transaksi masuk, serta heartbeat berjalan aman tanpa exception.
 */
class NotifikasiSseServiceTest {

    private final NotifikasiSseService service = new NotifikasiSseService();

    @Test
    void daftarDanKirimTransaksiMasuk_menjagaKoneksiPerUser() {
        SseEmitter emitter = service.daftar(10L);

        assertThat(emitter).isNotNull();
        assertThat(service.jumlahKoneksiUser(10L)).isEqualTo(1);

        NotifikasiTransaksiEvent event = new NotifikasiTransaksiEvent(
                10L,
                new NotifikasiEvent(
                        "TRANSFER_MASUK",
                        "Transfer Masuk!",
                        "Kamu menerima dana dari Udin",
                        99L,
                        new BigDecimal("25000.00")
                )
        );

        assertThatCode(() -> {
            service.saatTransaksiCommit(event);
            service.kirimHeartbeat();
        }).doesNotThrowAnyException();

        emitter.complete();
    }
}
