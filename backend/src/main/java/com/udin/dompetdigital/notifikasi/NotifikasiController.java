package com.udin.dompetdigital.notifikasi;

import com.udin.dompetdigital.common.ApiException;
import com.udin.dompetdigital.user.UserRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Locale;

/**
 * Endpoint Server-Sent Events (SSE) terproteksi JWT untuk mengirim notifikasi transaksi masuk secara instan.
 */
@RestController
@RequestMapping("/api/notifikasi")
public class NotifikasiController {

    private final UserRepository userRepository;
    private final NotifikasiSseService notifikasiSseService;

    public NotifikasiController(UserRepository userRepository, NotifikasiSseService notifikasiSseService) {
        this.userRepository = userRepository;
        this.notifikasiSseService = notifikasiSseService;
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamNotifikasi(Authentication authentication, HttpServletResponse response) {
        if (authentication == null || authentication.getName() == null || authentication.getName().isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "User tidak terautentikasi");
        }

        String email = authentication.getName().trim().toLowerCase(Locale.ROOT);
        Long userId = userRepository.findIdByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User tidak ditemukan"));

        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("X-Accel-Buffering", "no");

        return notifikasiSseService.daftar(userId);
    }
}
