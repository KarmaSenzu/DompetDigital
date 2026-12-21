package com.udin.dompetdigital;

import com.jayway.jsonpath.JsonPath;
import com.udin.dompetdigital.pembayaran.MidtransClient;
import com.udin.dompetdigital.pembayaran.PembayaranTopUpRepository;
import com.udin.dompetdigital.transaksi.TransaksiRepository;
import com.udin.dompetdigital.user.User;
import com.udin.dompetdigital.user.UserRepository;
import com.udin.dompetdigital.verifikasi.TokenVerifikasiRepository;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration test end-to-end dengan MockMvc, Spring Security, JwtFilter, dan database H2 in-memory.
 * JavaMailSender &amp; MidtransClient di-mock agar tidak menghubungi SMTP/Midtrans eksternal saat test.
 */
@SpringBootTest
@AutoConfigureMockMvc
class DompetDigitalIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TransaksiRepository transaksiRepository;

    @Autowired
    private PembayaranTopUpRepository pembayaranTopUpRepository;

    @Autowired
    private TokenVerifikasiRepository tokenVerifikasiRepository;

    @Value("${midtrans.server-key}")
    private String midtransServerKey;

    @MockitoBean
    private JavaMailSender javaMailSender;

    @MockitoBean
    private MidtransClient midtransClient;

    @BeforeEach
    void bersihkanData() {
        tokenVerifikasiRepository.deleteAll();
        transaksiRepository.deleteAll();
        pembayaranTopUpRepository.deleteAll();
        userRepository.deleteAll();
        reset(javaMailSender, midtransClient);
        when(javaMailSender.createMimeMessage())
                .thenAnswer(inv -> new MimeMessage(Session.getInstance(new Properties())));
        when(midtransClient.buatSnapTransaksi(anyString(), anyLong(), anyString(), anyString()))
                .thenAnswer(inv -> {
                    String orderId = inv.getArgument(0);
                    return new MidtransClient.SnapOrder(
                            "snap-" + orderId,
                            "https://app.sandbox.midtrans.com/snap/v2/vtweb/snap-" + orderId
                    );
                });
    }

    @Test
    void register_membuatNomorRekeningUnik_mengabaikanSaldoCurang_danMenolakInputTidakValid() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nama": "",
                                  "email": "bukan-email",
                                  "password": "123"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.nama").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());

        MvcResult hasilRegister = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nama": "Udin",
                                  "email": "udin@example.com",
                                  "password": "password123",
                                  "saldo": 9999999
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("udin@example.com"))
                .andExpect(jsonPath("$.nomorRekening").exists())
                .andReturn();

        String nomorRekening = JsonPath.read(hasilRegister.getResponse().getContentAsString(), "$.nomorRekening");
        assertThat(nomorRekening).matches("^88\\d{8}$");

        User tersimpan = userRepository.findByEmail("udin@example.com").orElseThrow();
        assertThat(tersimpan.getSaldo()).isEqualByComparingTo("0.00");
        assertThat(tersimpan.getNomorRekening()).isEqualTo(nomorRekening);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nama": "Udin Duplikat",
                                  "email": "UDIN@example.com",
                                  "password": "password123"
                                }
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void endpointTerproteksi_tanpaTokenDitolak401_denganTokenBerhasil() throws Exception {
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/transaksi"))
                .andExpect(status().isUnauthorized());

        String token = daftarDanLogin("Udin", "udin@example.com", "password123");

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("udin@example.com"))
                .andExpect(jsonPath("$.nomorRekening").exists())
                .andExpect(jsonPath("$.sudahAturPin").value(false))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.pinHash").doesNotExist());
    }

    @Test
    void alurMidtransTopUpWebhookPinCekRekeningTransferDanRiwayat_berhasilEndToEnd() throws Exception {
        String tokenUdin = daftarDanLogin("Udin", "udin@example.com", "password123");
        String tokenBudi = daftarDanLogin("Budi", "budi@example.com", "password123");

        String rekeningBudi = userRepository.findByEmail("budi@example.com").orElseThrow().getNomorRekening();

        mockMvc.perform(get("/api/users/cek-rekening")
                        .param("nomor", rekeningBudi)
                        .header("Authorization", "Bearer " + tokenUdin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nomorRekening").value(rekeningBudi))
                .andExpect(jsonPath("$.nama").value("Budi"))
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.saldo").doesNotExist());

        // 1. Buat order Top Up Midtrans -> status PENDING, saldo tetap 0.00
        MvcResult hasilOrder = mockMvc.perform(post("/api/transaksi/topup")
                        .header("Authorization", "Bearer " + tokenUdin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "jumlah": 100000,
                                  "catatan": "Top up awal"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.snapToken").exists())
                .andExpect(jsonPath("$.redirectUrl").exists())
                .andReturn();

        String orderId = JsonPath.read(hasilOrder.getResponse().getContentAsString(), "$.orderId");
        assertThat(userRepository.findByEmail("udin@example.com").orElseThrow().getSaldo())
                .isEqualByComparingTo("0.00");

        // 2. Webhook dengan signature palsu ditolak 401
        mockMvc.perform(post("/api/webhooks/midtrans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "order_id": "%s",
                                  "status_code": "200",
                                  "gross_amount": "100000.00",
                                  "transaction_status": "settlement",
                                  "fraud_status": "accept",
                                  "payment_type": "bank_transfer",
                                  "signature_key": "palsu"
                                }
                                """.formatted(orderId)))
                .andExpect(status().isUnauthorized());

        assertThat(userRepository.findByEmail("udin@example.com").orElseThrow().getSaldo())
                .isEqualByComparingTo("0.00");

        // 3. Webhook Midtrans dengan signature SHA-512 valid menambah saldo jadi 100.000
        String validSignature = sha512(orderId + "200" + "100000.00" + midtransServerKey);
        String webhookJson = """
                {
                  "order_id": "%s",
                  "status_code": "200",
                  "gross_amount": "100000.00",
                  "transaction_status": "settlement",
                  "fraud_status": "accept",
                  "payment_type": "bank_transfer",
                  "signature_key": "%s"
                }
                """.formatted(orderId, validSignature);

        mockMvc.perform(post("/api/webhooks/midtrans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(webhookJson))
                .andExpect(status().isOk());

        // Webhook duplikat kedua kalinya tetap 200 OK tetapi saldo tidak boleh bertambah ganda
        mockMvc.perform(post("/api/webhooks/midtrans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(webhookJson))
                .andExpect(status().isOk());

        assertThat(userRepository.findByEmail("udin@example.com").orElseThrow().getSaldo())
                .isEqualByComparingTo("100000.00");

        // Cek status order dari endpoint terproteksi -> BERHASIL
        mockMvc.perform(get("/api/transaksi/topup/{orderId}", orderId)
                        .header("Authorization", "Bearer " + tokenUdin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BERHASIL"))
                .andExpect(jsonPath("$.metodePembayaran").value("bank_transfer"));

        // 4. Transfer sebelum atur PIN harus ditolak 400
        mockMvc.perform(post("/api/transaksi/transfer")
                        .header("Authorization", "Bearer " + tokenUdin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nomorRekeningPenerima": "%s",
                                  "jumlah": 25000.00,
                                  "pin": "123456"
                                }
                                """.formatted(rekeningBudi)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/users/pin")
                        .header("Authorization", "Bearer " + tokenUdin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "pin": "123456"
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/users/pin")
                        .header("Authorization", "Bearer " + tokenUdin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "pin": "654321"
                                }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/transaksi/transfer")
                        .header("Authorization", "Bearer " + tokenUdin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nomorRekeningPenerima": "%s",
                                  "jumlah": 25000.00,
                                  "pin": "654321"
                                }
                                """.formatted(rekeningBudi)))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/transaksi/transfer")
                        .header("Authorization", "Bearer " + tokenUdin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nomorRekeningPenerima": "%s",
                                  "jumlah": 25000.00,
                                  "catatan": "Makan siang",
                                  "pin": "123456"
                                }
                                """.formatted(rekeningBudi)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.jenis").value("TRANSFER"))
                .andExpect(jsonPath("$.status").value("BERHASIL"))
                .andExpect(jsonPath("$.nomorRekeningPenerima").value(rekeningBudi))
                .andExpect(jsonPath("$.emailPenerima").doesNotExist());

        assertThat(userRepository.findByEmail("udin@example.com").orElseThrow().getSaldo())
                .isEqualByComparingTo("75000.00");
        assertThat(userRepository.findByEmail("budi@example.com").orElseThrow().getSaldo())
                .isEqualByComparingTo("25000.00");

        mockMvc.perform(get("/api/transaksi")
                        .header("Authorization", "Bearer " + tokenUdin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalData").value(2))
                .andExpect(jsonPath("$.data[0].arah").value("KELUAR"))
                .andExpect(jsonPath("$.data[0].jenis").value("TRANSFER"))
                .andExpect(jsonPath("$.data[1].arah").value("MASUK"))
                .andExpect(jsonPath("$.data[1].jenis").value("TOPUP"));

        mockMvc.perform(get("/api/transaksi")
                        .header("Authorization", "Bearer " + tokenBudi))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalData").value(1))
                .andExpect(jsonPath("$.data[0].arah").value("MASUK"))
                .andExpect(jsonPath("$.data[0].emailPengirim").doesNotExist());
    }

    @Test
    void verifikasiEmail_gantiPasswordDanGantiPin_mengirimLinkDanSekaliPakai() throws Exception {
        String tokenUdin = daftarDanLogin("Udin", "udin@example.com", "password123");

        mockMvc.perform(put("/api/users/pin")
                        .header("Authorization", "Bearer " + tokenUdin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "pin": "111111"
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/users/minta-ganti-pin")
                        .header("Authorization", "Bearer " + tokenUdin))
                .andExpect(status().isOk());

        String tokenPin = ambilTokenDariEmail("/verifikasi/ganti-pin?token=");

        mockMvc.perform(get("/verifikasi/ganti-pin").param("token", tokenPin))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Buat PIN Baru")));

        mockMvc.perform(post("/verifikasi/ganti-pin")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("token", tokenPin)
                        .param("pinBaru", "654321")
                        .param("konfirmasiPin", "654321"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("PIN Berhasil Diubah")));

        mockMvc.perform(post("/api/auth/ganti-pin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "token": "%s",
                                  "pinBaru": "999999"
                                }
                                """.formatted(tokenPin)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/auth/lupa-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "udin@example.com"
                                }
                                """))
                .andExpect(status().isOk());

        String tokenPassword = ambilTokenDariEmail("/verifikasi/reset-password?token=");

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "token": "%s",
                                  "passwordBaru": "passwordBaru99"
                                }
                                """.formatted(tokenPassword)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "udin@example.com",
                                  "password": "password123"
                                }
                                """))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "udin@example.com",
                                  "password": "passwordBaru99"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists());
    }

    private String sha512(String raw) throws Exception {
        byte[] hash = MessageDigest.getInstance("SHA-512").digest(raw.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(hash);
    }

    private String ambilTokenDariEmail(String prefixPath) throws Exception {
        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(javaMailSender, atLeastOnce()).send(captor.capture());
        String bodyTerakhir = captor.getAllValues().getLast().getContent().toString();
        assertThat(bodyTerakhir).contains(prefixPath);
        int start = bodyTerakhir.indexOf(prefixPath) + prefixPath.length();
        int end = start;
        while (end < bodyTerakhir.length()) {
            char c = bodyTerakhir.charAt(end);
            if (Character.isWhitespace(c) || c == '"' || c == '<') break;
            end++;
        }
        return bodyTerakhir.substring(start, end);
    }

    private String daftarDanLogin(String nama, String email, String password) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nama": "%s",
                                  "email": "%s",
                                  "password": "%s"
                                }
                                """.formatted(nama, email, password)))
                .andExpect(status().isCreated());

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "%s"
                                }
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();

        return JsonPath.read(loginResult.getResponse().getContentAsString(), "$.token");
    }
}
