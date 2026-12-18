package com.udin.dompetdigital.transaksi;

import com.udin.dompetdigital.common.ApiException;
import com.udin.dompetdigital.common.HalamanResponse;
import com.udin.dompetdigital.user.User;
import com.udin.dompetdigital.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit test untuk TransaksiService memakai Mockito (tanpa database &amp; server sungguhan).
 * Tujuan: menguji seluruh aturan bisnis transfer dan riwayat transaksi secara cepat dan terisolasi.
 */
@ExtendWith(MockitoExtension.class)
class TransaksiServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private TransaksiRepository transaksiRepository;

    private TransaksiService transaksiService;

    @BeforeEach
    void setUp() {
        transaksiService = new TransaksiService(userRepository, transaksiRepository);
    }

    @Test
    void transferBerhasil_mengubahSaldoDanMengunciIdSecaraBerurutan() {
        // Skenario: user ID 5 transfer ke user ID 2 -> lock harus tetap mulai dari ID 2 lalu ID 5 (cegah deadlock)
        User pengirim = buatUser(5L, "Udin", "udin@mail.com", new BigDecimal("100000.00"));
        User penerima = buatUser(2L, "Budi", "budi@mail.com", new BigDecimal("20000.00"));

        when(userRepository.findIdByEmail("udin@mail.com")).thenReturn(Optional.of(5L));
        when(userRepository.findIdByEmail("budi@mail.com")).thenReturn(Optional.of(2L));
        when(userRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(penerima));
        when(userRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(pengirim));
        when(transaksiRepository.save(any(Transaksi.class))).thenAnswer(invocation -> {
            Transaksi t = invocation.getArgument(0);
            ReflectionTestUtils.setField(t, "id", 10L);
            return t;
        });

        TransferRequest request = new TransferRequest("  BUDI@mail.com ", new BigDecimal("25000.00"), " Bayar kopi ");
        TransaksiResponse hasil = transaksiService.transfer("udin@mail.com", request);

        assertThat(pengirim.getSaldo()).isEqualByComparingTo("75000.00");
        assertThat(penerima.getSaldo()).isEqualByComparingTo("45000.00");
        assertThat(hasil.id()).isEqualTo(10L);
        assertThat(hasil.status()).isEqualTo(StatusTransaksi.BERHASIL);
        assertThat(hasil.catatan()).isEqualTo("Bayar kopi");
        assertThat(hasil.emailPenerima()).isEqualTo("budi@mail.com");

        InOrder urutanLock = inOrder(userRepository);
        urutanLock.verify(userRepository).findByIdForUpdate(2L);
        urutanLock.verify(userRepository).findByIdForUpdate(5L);
    }

    @Test
    void transferKeDiriSendiri_ditolakBadRequest() {
        TransferRequest request = new TransferRequest("Udin@mail.com", new BigDecimal("10000.00"), null);

        assertThatThrownBy(() -> transaksiService.transfer("udin@mail.com", request))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));

        verify(transaksiRepository, never()).save(any());
    }

    @Test
    void transferSaldoKurang_ditolakBadRequestDanTidakMenyimpanTransaksi() {
        User pengirim = buatUser(1L, "Udin", "udin@mail.com", new BigDecimal("10000.00"));
        User penerima = buatUser(2L, "Budi", "budi@mail.com", new BigDecimal("0.00"));

        when(userRepository.findIdByEmail("udin@mail.com")).thenReturn(Optional.of(1L));
        when(userRepository.findIdByEmail("budi@mail.com")).thenReturn(Optional.of(2L));
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(pengirim));
        when(userRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(penerima));

        TransferRequest request = new TransferRequest("budi@mail.com", new BigDecimal("50000.00"), null);

        assertThatThrownBy(() -> transaksiService.transfer("udin@mail.com", request))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException apiEx = (ApiException) ex;
                    assertThat(apiEx.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(apiEx.getMessage()).contains("Saldo tidak mencukupi");
                });

        assertThat(pengirim.getSaldo()).isEqualByComparingTo("10000.00");
        assertThat(penerima.getSaldo()).isEqualByComparingTo("0.00");
        verify(transaksiRepository, never()).save(any());
    }

    @Test
    void transferPenerimaTidakAda_ditolakNotFound() {
        when(userRepository.findIdByEmail("udin@mail.com")).thenReturn(Optional.of(1L));
        when(userRepository.findIdByEmail("hilang@mail.com")).thenReturn(Optional.empty());

        TransferRequest request = new TransferRequest("hilang@mail.com", new BigDecimal("10000.00"), null);

        assertThatThrownBy(() -> transaksiService.transfer("udin@mail.com", request))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void riwayatTransaksi_menentukanArahMasukDanKeluarDenganBenar() {
        User udin = buatUser(1L, "Udin", "udin@mail.com", new BigDecimal("50000.00"));
        User budi = buatUser(2L, "Budi", "budi@mail.com", new BigDecimal("50000.00"));

        Transaksi keluar = buatTransaksi(100L, udin, budi, new BigDecimal("15000.00"));
        Transaksi masuk = buatTransaksi(101L, budi, udin, new BigDecimal("25000.00"));

        when(userRepository.findIdByEmail("udin@mail.com")).thenReturn(Optional.of(1L));
        when(transaksiRepository.findRiwayatByUserId(eq(1L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(masuk, keluar)));

        HalamanResponse<RiwayatTransaksiResponse> halaman = transaksiService.riwayat("udin@mail.com", 0, 10);

        assertThat(halaman.data()).hasSize(2);
        assertThat(halaman.data().get(0).arah()).isEqualTo("MASUK");
        assertThat(halaman.data().get(1).arah()).isEqualTo("KELUAR");
    }

    @Test
    void riwayatParameterTidakValid_ditolakBadRequest() {
        assertThatThrownBy(() -> transaksiService.riwayat("udin@mail.com", -1, 10))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));

        assertThatThrownBy(() -> transaksiService.riwayat("udin@mail.com", 0, 100))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    private User buatUser(Long id, String nama, String email, BigDecimal saldo) {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", id);
        user.setNama(nama);
        user.setEmail(email);
        user.setPassword("hashed");
        user.setSaldo(saldo);
        return user;
    }

    private Transaksi buatTransaksi(Long id, User pengirim, User penerima, BigDecimal jumlah) {
        Transaksi transaksi = new Transaksi();
        ReflectionTestUtils.setField(transaksi, "id", id);
        transaksi.setPengirim(pengirim);
        transaksi.setPenerima(penerima);
        transaksi.setJumlah(jumlah);
        transaksi.setStatus(StatusTransaksi.BERHASIL);
        return transaksi;
    }
}
