package com.udin.dompetdigital;

import com.jayway.jsonpath.JsonPath;
import com.udin.dompetdigital.transaksi.TransaksiRepository;
import com.udin.dompetdigital.user.User;
import com.udin.dompetdigital.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration test end-to-end dengan MockMvc, Spring Security, JwtFilter, dan database H2 in-memory.
 * Menguji alur HTTP asli: Register (nomor rekening otomatis), Atur PIN, Cek Rekening, Top Up, Transfer pakai rekening+PIN, dan Riwayat.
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

    @BeforeEach
    void bersihkanData() {
        transaksiRepository.deleteAll();
        userRepository.deleteAll();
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
    void alurTopUpPinCekRekeningTransferDanRiwayat_berhasilEndToEnd() throws Exception {
        String tokenUdin = daftarDanLogin("Udin", "udin@example.com", "password123");
        String tokenBudi = daftarDanLogin("Budi", "budi@example.com", "password123");

        String rekeningBudi = userRepository.findByEmail("budi@example.com").orElseThrow().getNomorRekening();

        // 1. Cek rekening Budi (harus tampil nama tanpa email/saldo)
        mockMvc.perform(get("/api/users/cek-rekening")
                        .param("nomor", rekeningBudi)
                        .header("Authorization", "Bearer " + tokenUdin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nomorRekening").value(rekeningBudi))
                .andExpect(jsonPath("$.nama").value("Budi"))
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.saldo").doesNotExist());

        // 2. Udin Top Up saldo 100.000
        mockMvc.perform(post("/api/transaksi/topup")
                        .header("Authorization", "Bearer " + tokenUdin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "jumlah": 100000.00,
                                  "catatan": "Top up awal"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.jenis").value("TOPUP"))
                .andExpect(jsonPath("$.jumlah").value(100000.00));

        // 3. Transfer sebelum atur PIN harus ditolak 400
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

        // 4. Udin atur PIN 6-digit
        mockMvc.perform(put("/api/users/pin")
                        .header("Authorization", "Bearer " + tokenUdin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "pin": "123456"
                                }
                                """))
                .andExpect(status().isOk());

        // 5. Transfer dengan PIN salah harus 401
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

        // 6. Transfer dengan PIN benar berhasil 201 dan tidak membocorkan email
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

        // 7. Riwayat Udin ada 2 (TRANSFER KELUAR dan TOPUP MASUK), riwayat Budi ada 1 (TRANSFER MASUK)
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
