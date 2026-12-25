package com.udin.dompetdigital.pembayaran;

import com.udin.dompetdigital.common.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Client HTTP untuk berkomunikasi dengan iPaymu API v2 Sandbox menggunakan RestClient.
 * Menggunakan endpoint Direct Payment (/payment/direct) agar user dapat memilih Virtual Account Bank
 * atau QRIS langsung dari aplikasi dan transaksi langsung tercatat di dashboard iPaymu Sandbox.
 */
@Component
public class IpaymuClient {

    public record DirectPaymentOrder(
            String transactionId,
            String sessionId,
            String via,
            String channel,
            String paymentNo,
            String paymentName,
            String qrString,
            String qrImage,
            String redirectUrl,
            String expired
    ) {}

    public record IpaymuTransactionStatus(
            Integer statusCode,
            String statusDesc,
            String via,
            String channel,
            String amount,
            String transactionId
    ) {}

    private static final Logger LOG = LoggerFactory.getLogger(IpaymuClient.class);
    private static final ParameterizedTypeReference<Map<String, Object>> MAP_TYPE =
            new ParameterizedTypeReference<>() {};
    private static final TypeReference<Map<String, Object>> JACKSON_MAP_TYPE = new TypeReference<>() {};
    private static final JsonMapper JSON_MAPPER = JsonMapper.shared();
    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final ZoneId ZONA_WIB = ZoneId.of("Asia/Jakarta");
    private static final String SANDBOX_LOCAL_CALLBACK_PLACEHOLDER = "https://sandbox-callback.example.com";
    private static final String DEFAULT_BUYER_PHONE = "081234567890";

    private final RestClient restClient;
    private final String va;
    private final String apiKey;
    private final String baseUrl;
    private final String callbackBaseUrl;

    public IpaymuClient(
            @Value("${ipaymu.va:}") String va,
            @Value("${ipaymu.api-key:}") String apiKey,
            @Value("${ipaymu.base-url:https://sandbox.ipaymu.com/api/v2}") String baseUrl,
            @Value("${app.base-url:http://localhost:8080}") String appBaseUrl,
            @Value("${ipaymu.callback-base-url:}") String ipaymuCallbackBaseUrl) {
        this.restClient = RestClient.create();
        this.va = va != null ? va.trim() : "";
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.baseUrl = hapusSlashAkhir(baseUrl);
        String targetCallback = (ipaymuCallbackBaseUrl != null && !ipaymuCallbackBaseUrl.isBlank())
                ? ipaymuCallbackBaseUrl
                : appBaseUrl;
        this.callbackBaseUrl = hapusSlashAkhir(targetCallback);
    }

    /**
     * Membuat transaksi iPaymu Direct Payment (/payment/direct) untuk Virtual Account (va) atau QRIS (qris).
     * Mengembalikan TransactionId (langsung muncul di dashboard Sandbox), nomor VA atau QRIS string/image, dan batas waktu.
     */
    public DirectPaymentOrder buatDirectPayment(
            String orderId,
            long grossAmount,
            String namaUser,
            String emailUser,
            String paymentMethod,
            String paymentChannel) {

        pastikanKredensialTersedia();
        String baseCallback = tentukanCallbackBaseUrl();

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", namaUser);
        body.put("phone", DEFAULT_BUYER_PHONE);
        body.put("email", emailUser);
        body.put("amount", grossAmount);
        body.put("notifyUrl", baseCallback + "/api/webhooks/ipaymu");
        body.put("referenceId", orderId);
        body.put("paymentMethod", paymentMethod);
        body.put("paymentChannel", paymentChannel);

        try {
            Map<String, Object> respon = kirimPostSigned("/payment/direct", body);
            Map<String, Object> data = ambilDataMap(respon);
            if (data == null || data.isEmpty()) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Respon iPaymu Direct Payment tidak lengkap");
            }

            String transactionId = ambilStringPertama(data, "TransactionId", "transactionId");
            String sessionId = ambilStringPertama(data, "SessionId", "SessionID", "sessionId");
            String via = ambilStringPertama(data, "Via", "via");
            String channel = ambilStringPertama(data, "Channel", "channel");
            String paymentNo = ambilStringPertama(data, "PaymentNo", "paymentNo");
            String paymentName = ambilStringPertama(data, "PaymentName", "paymentName");
            String qrString = ambilStringPertama(data, "QrString", "qrString");
            String qrImage = ambilStringPertama(data, "QrImage", "qrImage");
            String redirectUrl = ambilStringPertama(data, "Url", "url", "QrTemplate", "qrTemplate");
            String expired = ambilStringPertama(data, "Expired", "expired");

            if ((paymentNo == null || paymentNo.isBlank()) && (qrString == null || qrString.isBlank())) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Kode pembayaran iPaymu tidak tersedia pada respon");
            }

            return new DirectPaymentOrder(
                    transactionId,
                    sessionId != null ? sessionId : orderId,
                    via,
                    channel,
                    paymentNo,
                    paymentName,
                    qrString,
                    qrImage,
                    redirectUrl,
                    expired
            );
        } catch (ApiException ex) {
            throw ex;
        } catch (RestClientResponseException ex) {
            String pesanIpaymu = ekstrakPesanError(ex);
            LOG.warn("Gagal membuat direct payment iPaymu ({}): {}", ex.getStatusCode().value(), pesanIpaymu);
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "iPaymu menolak order (" + ex.getStatusCode().value() + "): " + pesanIpaymu);
        } catch (RestClientException ex) {
            LOG.warn("Gagal menghubungi server iPaymu: {}", ex.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "Gagal menghubungi iPaymu Sandbox. Periksa koneksi internet dan IPAYMU_VA / IPAYMU_API_KEY di .env");
        }
    }

    /**
     * Mengecek status transaksi langsung ke server iPaymu.
     * Memprioritaskan /transaction jika gatewayTransactionId (TransactionId numerik) tersedia,
     * dan fallback ke /history berdasarkan referenceId.
     */
    public IpaymuTransactionStatus cekStatusTransaksi(String orderId, String gatewayTransactionId) {
        pastikanKredensialTersedia();

        if (gatewayTransactionId != null && gatewayTransactionId.trim().matches("\\d+")) {
            try {
                Map<String, Object> body = Map.of("transactionId", Long.parseLong(gatewayTransactionId.trim()));
                Map<String, Object> respon = kirimPostSigned("/transaction", body);
                Map<String, Object> data = ambilDataMap(respon);
                if (data != null && !data.isEmpty()) {
                    return petakanStatusTransaksi(data);
                }
            } catch (HttpClientErrorException.NotFound | HttpClientErrorException.BadRequest ex) {
                // Fallback ke /history by referenceId
            } catch (RestClientResponseException ex) {
                String pesanIpaymu = ekstrakPesanError(ex);
                LOG.warn("Gagal memeriksa /transaction iPaymu ({}): {}", ex.getStatusCode().value(), pesanIpaymu);
                throw new ApiException(HttpStatus.BAD_GATEWAY,
                        "Gagal memeriksa status transaksi ke iPaymu (" + ex.getStatusCode().value() + "): " + pesanIpaymu);
            } catch (RestClientException ex) {
                throw new ApiException(HttpStatus.BAD_GATEWAY,
                        "Gagal memeriksa status transaksi ke iPaymu Sandbox");
            }
        }

        return cekViaHistory(orderId);
    }

    private IpaymuTransactionStatus cekViaHistory(String orderId) {
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("referenceId", orderId);
            body.put("limit", 20);

            Map<String, Object> respon = kirimPostSigned("/history", body);
            Map<String, Object> data = ambilDataMap(respon);
            if (data == null) {
                return null;
            }
            Object daftarObj = data.get("Transaction") != null ? data.get("Transaction") : data.get("transaction");
            if (!(daftarObj instanceof List<?> daftar) || daftar.isEmpty()) {
                return null;
            }

            for (Object entry : daftar) {
                if (!(entry instanceof Map<?, ?> rawMap)) {
                    continue;
                }
                Map<String, Object> item = konversiKeMapString(rawMap);
                String refId = ambilStringPertama(item, "ReferenceId", "referenceId", "reference_id");
                if (refId != null && refId.trim().equalsIgnoreCase(orderId.trim())) {
                    return petakanStatusTransaksi(item);
                }
            }
            return null;
        } catch (HttpClientErrorException.NotFound ex) {
            return null;
        } catch (RestClientResponseException ex) {
            String pesanIpaymu = ekstrakPesanError(ex);
            LOG.warn("Gagal memeriksa /history iPaymu ({}): {}", ex.getStatusCode().value(), pesanIpaymu);
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "Gagal memeriksa status transaksi ke iPaymu (" + ex.getStatusCode().value() + "): " + pesanIpaymu);
        } catch (RestClientException ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "Gagal memeriksa status transaksi ke iPaymu Sandbox");
        }
    }

    private String tentukanCallbackBaseUrl() {
        boolean lokal = adalahHostLokal(callbackBaseUrl);
        if (!lokal) {
            return callbackBaseUrl;
        }
        if (baseUrl.toLowerCase(Locale.ROOT).contains("sandbox.ipaymu.com")) {
            LOG.warn("APP_BASE_URL masih localhost ({}). iPaymu menolak URL localhost; "
                    + "menggunakan placeholder callback Sandbox sementara (gunakan Cek Status Pembayaran atau isi IPAYMU_CALLBACK_BASE_URL dengan URL ngrok).",
                    callbackBaseUrl);
            return SANDBOX_LOCAL_CALLBACK_PLACEHOLDER;
        }
        throw new ApiException(HttpStatus.BAD_REQUEST,
                "IPAYMU_CALLBACK_BASE_URL / APP_BASE_URL wajib berupa URL publik http(s) untuk mode produksi");
    }

    private boolean adalahHostLokal(String url) {
        if (url == null || url.isBlank()) {
            return true;
        }
        try {
            String host = URI.create(url).getHost();
            if (host == null) {
                return true;
            }
            String lower = host.toLowerCase(Locale.ROOT);
            return "localhost".equals(lower)
                    || "127.0.0.1".equals(lower)
                    || "10.0.2.2".equals(lower)
                    || "0.0.0.0".equals(lower);
        } catch (IllegalArgumentException ex) {
            return true;
        }
    }

    private IpaymuTransactionStatus petakanStatusTransaksi(Map<String, Object> data) {
        Integer statusCode = asInteger(ambilNilaiPertama(data, "Status", "status", "status_code"));
        String statusDesc = ambilStringPertama(data, "StatusDesc", "statusDesc", "status_desc", "PaidStatus", "status");
        String via = ambilStringPertama(data, "Via", "via", "PaymentMethod", "paymentMethod");
        String channel = ambilStringPertama(data, "Channel", "channel", "PaymentChannel", "paymentChannel");
        String amount = ambilStringPertama(data, "SubTotal", "Amount", "amount", "Total", "total");
        String transactionId = ambilStringPertama(data, "TransactionId", "transactionId", "trx_id");
        return new IpaymuTransactionStatus(statusCode, statusDesc, via, channel, amount, transactionId);
    }

    private Map<String, Object> kirimPostSigned(String path, Map<String, Object> body) {
        String jsonBody;
        try {
            jsonBody = JSON_MAPPER.writeValueAsString(body);
        } catch (JacksonException ex) {
            throw new IllegalStateException("Gagal membuat JSON request iPaymu", ex);
        }

        String timestamp = ZonedDateTime.now(ZONA_WIB).format(TIMESTAMP_FORMAT);
        String bodyHash = sha256Hex(jsonBody);
        String stringToSign = "POST:" + va + ":" + bodyHash + ":" + apiKey;
        String signature = hmacSha256Hex(stringToSign, apiKey);

        return restClient.post()
                .uri(baseUrl + path)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .header("va", va)
                .header("signature", signature)
                .header("timestamp", timestamp)
                .body(jsonBody)
                .retrieve()
                .body(MAP_TYPE);
    }

    private String ekstrakPesanError(RestClientResponseException ex) {
        String body = ex.getResponseBodyAsString();
        if (body == null || body.isBlank()) {
            return ex.getStatusText();
        }
        try {
            Map<String, Object> parsed = JSON_MAPPER.readValue(body, JACKSON_MAP_TYPE);
            String msg = ambilStringPertama(parsed, "Message", "message", "error");
            if (msg != null && !msg.isBlank()) {
                return msg;
            }
        } catch (JacksonException ignored) {
            // Kembalikan teks status HTTP bila body bukan JSON
        }
        return body;
    }

    /**
     * Menghitung HMAC-SHA256 dalam format lowercase hexadecimal.
     * Dipakai oleh IpaymuClient untuk request signature (key = apiKey)
     * dan PembayaranTopUpService untuk verifikasi X-Signature callback (key = va).
     */
    static String hmacSha256Hex(String data, String secretKey) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hasil = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(hasil.length * 2);
            for (byte b : hasil) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException | InvalidKeyException ex) {
            throw new IllegalStateException("Gagal menghitung HMAC-SHA256", ex);
        }
    }

    static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Algoritma SHA-256 tidak tersedia", ex);
        }
    }

    private void pastikanKredensialTersedia() {
        if (va.isBlank() || apiKey.isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Payment gateway iPaymu belum dikonfigurasi. Isi IPAYMU_VA dan IPAYMU_API_KEY di .env");
        }
    }

    private Map<String, Object> ambilDataMap(Map<String, Object> respon) {
        if (respon == null) {
            return null;
        }
        Object raw = respon.get("Data") != null ? respon.get("Data") : respon.get("data");
        if (!(raw instanceof Map<?, ?> map)) {
            return null;
        }
        return konversiKeMapString(map);
    }

    private Map<String, Object> konversiKeMapString(Map<?, ?> map) {
        Map<String, Object> hasil = new LinkedHashMap<>();
        map.forEach((k, v) -> hasil.put(String.valueOf(k), v));
        return hasil;
    }

    private Object ambilNilaiPertama(Map<String, Object> map, String... keys) {
        for (String key : keys) {
            if (map.containsKey(key) && map.get(key) != null) {
                return map.get(key);
            }
        }
        return null;
    }

    private String ambilStringPertama(Map<String, Object> map, String... keys) {
        Object val = ambilNilaiPertama(map, keys);
        return val != null ? String.valueOf(val) : null;
    }

    private Integer asInteger(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number num) {
            return num.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private String hapusSlashAkhir(String url) {
        if (url == null) {
            return "";
        }
        String trimmed = url.trim();
        return trimmed.endsWith("/") ? trimmed.substring(0, trimmed.length() - 1) : trimmed;
    }
}
