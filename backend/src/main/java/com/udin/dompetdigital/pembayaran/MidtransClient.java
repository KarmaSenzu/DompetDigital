package com.udin.dompetdigital.pembayaran;

import com.udin.dompetdigital.common.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;

/**
 * Client HTTP untuk berkomunikasi dengan Midtrans Sandbox Snap API dan Status API menggunakan RestClient.
 * Seluruh pemanggilan memakai Basic Auth dengan MIDTRANS_SERVER_KEY dari .env.
 * Catatan keamanan: jangan pernah mencetak serverKey atau snapToken ke log.
 */
@Component
public class MidtransClient {

    public record SnapOrder(String snapToken, String redirectUrl) {}

    public record MidtransStatus(
            String transactionStatus,
            String fraudStatus,
            String paymentType,
            String grossAmount
    ) {}

    private static final ParameterizedTypeReference<Map<String, Object>> MAP_TYPE =
            new ParameterizedTypeReference<>() {};

    private final RestClient restClient;
    private final String serverKey;
    private final String snapUrl;
    private final String apiUrl;
    private final String appBaseUrl;

    public MidtransClient(
            @Value("${midtrans.server-key:}") String serverKey,
            @Value("${midtrans.snap-url:https://app.sandbox.midtrans.com/snap/v1/transactions}") String snapUrl,
            @Value("${midtrans.api-url:https://api.sandbox.midtrans.com}") String apiUrl,
            @Value("${app.base-url:http://localhost:8080}") String appBaseUrl) {
        this.restClient = RestClient.create();
        this.serverKey = serverKey;
        this.snapUrl = snapUrl;
        this.apiUrl = apiUrl.endsWith("/") ? apiUrl.substring(0, apiUrl.length() - 1) : apiUrl;
        this.appBaseUrl = appBaseUrl.endsWith("/") ? appBaseUrl.substring(0, appBaseUrl.length() - 1) : appBaseUrl;
    }

    /**
     * Membuat transaksi Snap di Midtrans untuk memperoleh snapToken dan redirectUrl halaman pembayaran.
     */
    public SnapOrder buatSnapTransaksi(String orderId, long grossAmount, String namaUser, String emailUser) {
        pastikanServerKeyTersedia();

        Map<String, Object> body = Map.of(
                "transaction_details", Map.of(
                        "order_id", orderId,
                        "gross_amount", grossAmount
                ),
                "item_details", List.of(Map.of(
                        "id", "TOPUP-SALDO",
                        "price", grossAmount,
                        "quantity", 1,
                        "name", "Top Up Saldo Dompet Digital"
                )),
                "customer_details", Map.of(
                        "first_name", namaUser,
                        "email", emailUser
                ),
                "callbacks", Map.of(
                        "finish", appBaseUrl + "/verifikasi/topup-selesai"
                )
        );

        try {
            Map<String, Object> respon = restClient.post()
                    .uri(snapUrl)
                    .header(HttpHeaders.AUTHORIZATION, buatBasicAuth())
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(MAP_TYPE);

            String token = respon != null ? asString(respon.get("token")) : null;
            String redirectUrl = respon != null ? asString(respon.get("redirect_url")) : null;
            if (token == null || redirectUrl == null) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Respon Midtrans Snap tidak lengkap");
            }
            return new SnapOrder(token, redirectUrl);
        } catch (ApiException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "Gagal menghubungi Midtrans Sandbox. Periksa koneksi dan MIDTRANS_SERVER_KEY di .env");
        }
    }

    /**
     * Menanyakan status transaksi langsung ke server Midtrans (GET /v2/{orderId}/status).
     * Mengembalikan null jika user belum memilih metode pembayaran di halaman Snap (Midtrans membalas 404).
     */
    public MidtransStatus cekStatusTransaksi(String orderId) {
        pastikanServerKeyTersedia();

        try {
            Map<String, Object> respon = restClient.get()
                    .uri(apiUrl + "/v2/{orderId}/status", orderId)
                    .header(HttpHeaders.AUTHORIZATION, buatBasicAuth())
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(MAP_TYPE);

            if (respon == null) {
                return null;
            }
            String statusCode = asString(respon.get("status_code"));
            if ("404".equals(statusCode)) {
                return null;
            }
            return new MidtransStatus(
                    asString(respon.get("transaction_status")),
                    asString(respon.get("fraud_status")),
                    asString(respon.get("payment_type")),
                    asString(respon.get("gross_amount"))
            );
        } catch (HttpClientErrorException.NotFound ex) {
            return null;
        } catch (RestClientException ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "Gagal memeriksa status transaksi ke Midtrans Sandbox");
        }
    }

    private void pastikanServerKeyTersedia() {
        if (serverKey == null || serverKey.isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Payment gateway Midtrans belum dikonfigurasi. Isi MIDTRANS_SERVER_KEY di .env");
        }
    }

    private String buatBasicAuth() {
        String encoded = Base64.getEncoder()
                .encodeToString((serverKey + ":").getBytes(StandardCharsets.UTF_8));
        return "Basic " + encoded;
    }

    private String asString(Object value) {
        return value != null ? value.toString() : null;
    }
}
