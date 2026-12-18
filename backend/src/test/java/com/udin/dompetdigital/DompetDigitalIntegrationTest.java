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

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration test end-to-end dengan MockMvc, Spring Security, JwtFilter, dan database H2 in-memory.
 * Menguji alur HTTP asli mulai dari request masuk, validasi DTO, JWT auth, hingga transaksi database.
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
    void register_mengabaikanSaldoCurangDanMenolakInputTidakValid() throws Exception {
        // 1. Input invalid harus ditolak 400 oleh @Valid + GlobalExceptionHandler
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

        // 2. Register normal meskipun disusupi "saldo": 9999999, saldo di DB tetap 0.00
        mockMvc.perform(post("/api/auth/register")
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
                .andExpect(jsonPath("$.email").value("udin@example.com"));

        User tersimpan = userRepository.findByEmail("udin@example.com").orElseThrow();
        assertThat(tersimpan.getSaldo()).isEqualByComparingTo("0.00");

        // 3. Register ulang email yang sama harus 409 Conflict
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
        // Tanpa token harus 401
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/transaksi"))
                .andExpect(status().isUnauthorized());

        String token = daftarDanLogin("Udin", "udin@example.com", "password123");

        // Dengan Bearer token harus 200 dan tidak membocorkan password
        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("udin@example.com"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void alurTransferDanRiwayat_berhasilUpdateSaldoDanTampilDiKeduaAkun() throws Exception {
        String tokenUdin = daftarDanLogin("Udin", "udin@example.com", "password123");
        String tokenBudi = daftarDanLogin("Budi", "budi@example.com", "password123");

        // Isi saldo awal Udin di database test
        User udin = userRepository.findByEmail("udin@example.com").orElseThrow();
        udin.setSaldo(new BigDecimal("100000.00"));
        userRepository.save(udin);

        // Udin transfer 25.000 ke Budi
        mockMvc.perform(post("/api/transaksi/transfer")
                        .header("Authorization", "Bearer " + tokenUdin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "emailPenerima": "budi@example.com",
                                  "jumlah": 25000.00,
                                  "catatan": "Makan siang"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("BERHASIL"))
                .andExpect(jsonPath("$.jumlah").value(25000.00));

        // Cek saldo terbaru kedua akun
        assertThat(userRepository.findByEmail("udin@example.com").orElseThrow().getSaldo())
                .isEqualByComparingTo("75000.00");
        assertThat(userRepository.findByEmail("budi@example.com").orElseThrow().getSaldo())
                .isEqualByComparingTo("25000.00");

        // Riwayat versi Udin harus KELUAR, versi Budi harus MASUK
        mockMvc.perform(get("/api/transaksi")
                        .header("Authorization", "Bearer " + tokenUdin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalData").value(1))
                .andExpect(jsonPath("$.data[0].arah").value("KELUAR"))
                .andExpect(jsonPath("$.data[0].catatan").value("Makan siang"));

        mockMvc.perform(get("/api/transaksi")
                        .header("Authorization", "Bearer " + tokenBudi))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalData").value(1))
                .andExpect(jsonPath("$.data[0].arah").value("MASUK"));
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
