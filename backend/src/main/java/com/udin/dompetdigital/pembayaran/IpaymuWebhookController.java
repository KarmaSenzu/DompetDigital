package com.udin.dompetdigital.pembayaran;

import com.udin.dompetdigital.common.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Controller publik penerima Webhook / Callback HTTP POST (notifyUrl) dari server iPaymu (/api/webhooks/ipaymu).
 * Dibebaskan dari JWT di SecurityConfig karena dipanggil langsung oleh server iPaymu;
 * keamanannya dijaga melalui verifikasi header X-Signature HMAC-SHA256 di PembayaranTopUpService.
 */
@RestController
@RequestMapping("/api/webhooks")
public class IpaymuWebhookController {

    private static final JsonMapper JSON_MAPPER = JsonMapper.shared();
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};

    private final PembayaranTopUpService pembayaranTopUpService;

    public IpaymuWebhookController(PembayaranTopUpService pembayaranTopUpService) {
        this.pembayaranTopUpService = pembayaranTopUpService;
    }

    /**
     * Endpoint POST /api/webhooks/ipaymu.
     * Menerima callback iPaymu baik dalam format application/x-www-form-urlencoded maupun application/json.
     */
    @PostMapping("/ipaymu")
    public ResponseEntity<Map<String, String>> notifikasiIpaymu(HttpServletRequest request) throws IOException {
        String signatureHeader = request.getHeader("X-Signature");
        if (signatureHeader == null || signatureHeader.isBlank()) {
            signatureHeader = request.getHeader("signature");
        }

        String contentType = request.getContentType();
        boolean adalahJson = contentType != null
                && contentType.toLowerCase().contains(MediaType.APPLICATION_JSON_VALUE);

        if (adalahJson) {
            byte[] bodyBytes = request.getInputStream().readAllBytes();
            String rawJson = new String(bodyBytes, StandardCharsets.UTF_8);
            Map<String, Object> bodyMap;
            try {
                bodyMap = bodyBytes.length > 0
                        ? JSON_MAPPER.readValue(bodyBytes, MAP_TYPE)
                        : Map.of();
            } catch (JacksonException ex) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Format JSON webhook iPaymu tidak valid");
            }
            pembayaranTopUpService.tanganiWebhook(bodyMap, rawJson, signatureHeader, false);
        } else {
            Map<String, Object> formMap = new LinkedHashMap<>();
            request.getParameterMap().forEach((key, values) -> {
                if (values != null && values.length > 0) {
                    formMap.put(key, values[0]);
                }
            });
            pembayaranTopUpService.tanganiWebhook(formMap, null, signatureHeader, true);
        }

        return ResponseEntity.ok(Map.of("pesan", "OK"));
    }
}
