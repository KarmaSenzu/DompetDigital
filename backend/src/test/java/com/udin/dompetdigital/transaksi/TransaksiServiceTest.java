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
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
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
 * Menguji transfer pakai nomor rekening + PIN BCrypt, top up simulasi, dan riwayat transaksi.
 */
@ExtendWith(MockitoExtension.class)
class TransaksiServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private TransaksiRepository transaksiRepository;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private TransaksiService transaksiService;

    @BeforeEach
    void setUp() {
        transaksiService = new TransaksiService(userRepository, transaksiRepository, passwordEncoder);
    }

    @Test
    void transferBerhasil_mengubahSaldoDanMengunciIdSecaraBerurutan() {
        User pengirim = buatUser(5L, "Udin", "udin@mail.com", "8845123405", "123456", new BigDecimal("100000.00"));
        User penerima = buatUser(2L, "Budi", "budi@mail.com", "8829384702", "654321", new BigDecimal("20000.00"));

        when(userRepository.findIdByEmail("udin@mail.com")).thenReturn(Optional.of(5L));
        when(userRepository.findIdByNomorRekening("8829384702")).thenReturn(Optional.of(2L));
        when(userRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(penerima));
        when(userRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(pengirim));
        when(transaksiRepository.save(any(Transaksi.class))).thenAnswer(invocation -> {
            Transaksi t = invocation.getArgument(0);
            ReflectionTestUtils.setField(t, "id", 10L);
            return t;
        });

        TransferRequest request = new TransferRequest("8829384702", new BigDecimal("25000.00"), " Bayar kopi ", "123456");
        TransaksiResponse hasil = transaksiService.transfer("udin@mail.com", request);

        assertThat(pengirim.getSaldo()).isEqualByComparingTo("75000.00");
        assertThat(penerima.getSaldo()).isEqualByComparingTo("45000.00");
        assertThat(hasil.id()).isEqualTo(10L);
        assertThat(hasil.jenis()).isEqualTo(JenisTransaksi.TRANSFER);
        assertThat(hasil.status()).isEqualTo(StatusTransaksi.BERHASIL);
        assertThat(hasil.catatan()).isEqualTo("Bayar kopi");
        assertThat(hasil.nomorRekeningPenerima()).isEqualTo("8829384702");

        InOrder urutanLock = inOrder(userRepository);
        urutanLock.verify(userRepository).findByIdForUpdate(2L);
        urutanLock.verify(userRepository).findByIdForUpdate(5L);
    }

    @Test
    void transferKeRekeningSendiri_ditolakBadRequest() {
        when(userRepository.findIdByEmail("udin@mail.com")).thenReturn(Optional.of(5L));
        when(userRepository.findIdByNomorRekening("8845123405")).thenReturn(Optional.of(5L));

        TransferRequest request = new TransferRequest("8845123405", new BigDecimal("10000.00"), null, "123456");

        assertThatThrownBy(() -> transaksiService.transfer("udin@mail.com", request))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));

        verify(transaksiRepository, never()).save(any());
    }

    @Test
    void transferPinSalah_ditolakUnauthorizedDanSaldoTidakBerubah() {
        User pengirim = buatUser(1L, "Udin", "udin@mail.com", "8811111101", "123456", new BigDecimal("100000.00"));
        User penerima = buatUser(2L, "Budi", "budi@mail.com", "8822222202", "654321", new BigDecimal("0.00"));

        when(userRepository.findIdByEmail("udin@mail.com")).thenReturn(Optional.of(1L));
        when(userRepository.findIdByNomorRekening("8822222202")).thenReturn(Optional.of(2L));
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(pengirim));
        when(userRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(penerima));

        TransferRequest request = new TransferRequest("8822222202", new BigDecimal("10000.00"), null, "999999");

        assertThatThrownBy(() -> transaksiService.transfer("udin@mail.com", request))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));

        assertThat(pengirim.getSaldo()).isEqualByComparingTo("100000.00");
        verify(transaksiRepository, never()).save(any());
    }

    @Test
    void transferBelumAturPin_ditolakBadRequest() {
        User pengirim = buatUser(1L, "Udin", "udin@mail.com", "8811111101", null, new BigDecimal("100000.00"));
        User penerima = buatUser(2L, "Budi", "budi@mail.com", "8822222202", "654321", new BigDecimal("0.00"));

        when(userRepository.findIdByEmail("udin@mail.com")).thenReturn(Optional.of(1L));
        when(userRepository.findIdByNomorRekening("8822222202")).thenReturn(Optional.of(2L));
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(pengirim));
        when(userRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(penerima));

        TransferRequest request = new TransferRequest("8822222202", new BigDecimal("10000.00"), null, "123456");

        assertThatThrownBy(() -> transaksiService.transfer("udin@mail.com", request))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException apiEx = (ApiException) ex;
                    assertThat(apiEx.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(apiEx.getMessage()).contains("PIN");
                });
    }

    @Test
    void transferSaldoKurang_ditolakBadRequestDanTidakMenyimpanTransaksi() {
        User pengirim = buatUser(1L, "Udin", "udin@mail.com", "8811111101", "123456", new BigDecimal("10000.00"));
        User penerima = buatUser(2L, "Budi", "budi@mail.com", "8822222202", "654321", new BigDecimal("0.00"));

        when(userRepository.findIdByEmail("udin@mail.com")).thenReturn(Optional.of(1L));
        when(userRepository.findIdByNomorRekening("8822222202")).thenReturn(Optional.of(2L));
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(pengirim));
        when(userRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(penerima));

        TransferRequest request = new TransferRequest("8822222202", new BigDecimal("50000.00"), null, "123456");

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
        when(userRepository.findIdByNomorRekening("8899999999")).thenReturn(Optional.empty());

        TransferRequest request = new TransferRequest("8899999999", new BigDecimal("10000.00"), null, "123456");

        assertThatThrownBy(() -> transaksiService.transfer("udin@mail.com", request))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void topUpBerhasil_menambahSaldoDanMencatatJenisTopUp() {
        User udin = buatUser(1L, "Udin", "udin@mail.com", "8811111101", null, new BigDecimal("10000.00"));
        when(userRepository.findIdByEmail("udin@mail.com")).thenReturn(Optional.of(1L));
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(udin));
        when(transaksiRepository.save(any(Transaksi.class))).thenAnswer(invocation -> {
            Transaksi t = invocation.getArgument(0);
            ReflectionTestUtils.setField(t, "id", 20L);
            return t;
        });

        TransaksiResponse hasil = transaksiService.topUp("udin@mail.com", new TopUpRequest(new BigDecimal("50000.00"), null));

        assertThat(udin.getSaldo()).isEqualByComparingTo("60000.00");
        assertThat(hasil.jenis()).isEqualTo(JenisTransaksi.TOPUP);
        assertThat(hasil.nomorRekeningPengirim()).isNull();
        assertThat(hasil.nomorRekeningPenerima()).isEqualTo("8811111101");
        assertThat(hasil.catatan()).isEqualTo("Top Up Saldo Simulasi");
    }

    @Test
    void riwayatTransaksi_menentukanArahMasukKeluarDanTopUpDenganBenar() {
        User udin = buatUser(1L, "Udin", "udin@mail.com", "8811111101", "123456", new BigDecimal("50000.00"));
        User budi = buatUser(2L, "Budi", "budi@mail.com", "8822222202", "654321", new BigDecimal("50000.00"));

        Transaksi keluar = buatTransaksi(100L, JenisTransaksi.TRANSFER, udin, budi, new BigDecimal("15000.00"));
        Transaksi topUp = buatTransaksi(101L, JenisTransaksi.TOPUP, null, udin, new BigDecimal("25000.00"));

        when(userRepository.findIdByEmail("udin@mail.com")).thenReturn(Optional.of(1L));
        when(transaksiRepository.findRiwayatByUserId(eq(1L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(topUp, keluar)));

        HalamanResponse<RiwayatTransaksiResponse> halaman = transaksiService.riwayat("udin@mail.com", 0, 10);

        assertThat(halaman.data()).hasSize(2);
        assertThat(halaman.data().get(0).arah()).isEqualTo("MASUK");
        assertThat(halaman.data().get(0).jenis()).isEqualTo(JenisTransaksi.TOPUP);
        assertThat(halaman.data().get(0).nomorRekeningPengirim()).isNull();
        assertThat(halaman.data().get(1).arah()).isEqualTo("KELUAR");
        assertThat(halaman.data().get(1).jenis()).isEqualTo(JenisTransaksi.TRANSFER);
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

    private User buatUser(Long id, String nama, String email, String nomorRekening, String pinMentah, BigDecimal saldo) {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", id);
        user.setNama(nama);
        user.setEmail(email);
        user.setNomorRekening(nomorRekening);
        user.setPassword("hashed");
        if (pinMentah != null) {
            user.setPinHash(passwordEncoder.encode(pinMentah));
        }
        user.setSaldo(saldo);
        return user;
    }

    private Transaksi buatTransaksi(Long id, JenisTransaksi jenis, User pengirim, User penerima, BigDecimal jumlah) {
        Transaksi transaksi = new Transaksi();
        ReflectionTestUtils.setField(transaksi, "id", id);
        transaksi.setJenis(jenis);
        transaksi.setPengirim(pengirim);
        transaksi.setPenerima(penerima);
        transaksi.setJumlah(jumlah);
        transaksi.setStatus(StatusTransaksi.BERHASIL);
        return transaksi;
    }
}
