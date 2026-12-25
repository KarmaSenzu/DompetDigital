package com.udin.dompetdigital.notifikasi;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Mengelola koneksi Server-Sent Events (SSE) aktif per userId untuk notifikasi instan
 * tanpa menunggu polling atau pull-to-refresh di aplikasi mobile.
 */
@Service
public class NotifikasiSseService {

    private static final Logger log = LoggerFactory.getLogger(NotifikasiSseService.class);

    private final Map<Long, CopyOnWriteArrayList<SseEmitter>> emitterPerUser = new ConcurrentHashMap<>();

    /**
     * Mendaftarkan koneksi SSE baru untuk user yang sedang login dan langsung mengirim
     * event awal "terhubung" agar proxy/Cloudflare Tunnel tidak menahan header stream.
     */
    public SseEmitter daftar(Long userId) {
        SseEmitter emitter = new SseEmitter(0L);
        CopyOnWriteArrayList<SseEmitter> daftar = emitterPerUser.computeIfAbsent(
                userId, ignored -> new CopyOnWriteArrayList<>()
        );
        daftar.add(emitter);

        Runnable hapus = () -> hapusEmitter(userId, emitter);
        emitter.onCompletion(hapus);
        emitter.onTimeout(() -> {
            hapus.run();
            emitter.complete();
        });
        emitter.onError(ex -> hapus.run());

        try {
            emitter.send(SseEmitter.event()
                    .name("terhubung")
                    .data("ok", MediaType.TEXT_PLAIN));
        } catch (IOException | IllegalStateException ex) {
            hapus.run();
            emitter.completeWithError(ex);
        }

        return emitter;
    }

    /**
     * Mendorong notifikasi ke user penerima setelah transaksi database benar-benar commit.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void saatTransaksiCommit(NotifikasiTransaksiEvent event) {
        if (event == null || event.userId() == null || event.event() == null) {
            return;
        }
        kirimKeUser(event.userId(), "transaksi-masuk", event.event());
    }

    /**
     * Mengirim event bernama ke seluruh koneksi aktif milik user tertentu.
     */
    public void kirimKeUser(Long userId, String namaEvent, NotifikasiEvent payload) {
        CopyOnWriteArrayList<SseEmitter> daftar = emitterPerUser.get(userId);
        if (daftar == null || daftar.isEmpty()) {
            return;
        }

        for (SseEmitter emitter : List.copyOf(daftar)) {
            try {
                SseEmitter.SseEventBuilder builder = SseEmitter.event()
                        .name(namaEvent)
                        .data(payload, MediaType.APPLICATION_JSON);
                if (payload.transaksiId() != null) {
                    builder.id(String.valueOf(payload.transaksiId()));
                }
                emitter.send(builder);
            } catch (IOException | IllegalStateException ex) {
                log.debug("Menutup emitter SSE mati untuk userId={}: {}", userId, ex.getMessage());
                hapusEmitter(userId, emitter);
            }
        }
    }

    /**
     * Mengirim comment keepalive berkala setiap 25 detik agar koneksi SSE tetap terbuka
     * melewati reverse proxy (Nginx, Cloudflare Tunnel) dan mencegah timeout idle client.
     */
    @Scheduled(fixedDelay = 25_000)
    public void kirimHeartbeat() {
        if (emitterPerUser.isEmpty()) {
            return;
        }
        for (Map.Entry<Long, CopyOnWriteArrayList<SseEmitter>> entry : emitterPerUser.entrySet()) {
            Long userId = entry.getKey();
            for (SseEmitter emitter : List.copyOf(entry.getValue())) {
                try {
                    emitter.send(SseEmitter.event().comment("keepalive"));
                } catch (IOException | IllegalStateException ex) {
                    hapusEmitter(userId, emitter);
                }
            }
        }
    }

    int jumlahKoneksiUser(Long userId) {
        CopyOnWriteArrayList<SseEmitter> daftar = emitterPerUser.get(userId);
        return daftar != null ? daftar.size() : 0;
    }

    private void hapusEmitter(Long userId, SseEmitter emitter) {
        CopyOnWriteArrayList<SseEmitter> daftar = emitterPerUser.get(userId);
        if (daftar == null) {
            return;
        }
        daftar.remove(emitter);
        if (daftar.isEmpty()) {
            emitterPerUser.remove(userId, daftar);
        }
    }
}
