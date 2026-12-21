package com.udin.dompetdigital.pembayaran;

import com.udin.dompetdigital.common.ApiException;
import com.udin.dompetdigital.transaksi.JenisTransaksi;
import com.udin.dompetdigital.transaksi.Transaksi;
import com.udin.dompetdigital.transaksi.TransaksiRepository;
import com.udin.dompetdigital.user.User;
import com.udin.dompetdigital.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit test PembayaranTopUpService: memastikan saldo HANYA bertambah melalui verifikasi signature/status Midtrans,
 * menolak signature palsu, serta bersifat idempoten terhadap webhook duplikat.
 */
@ExtendWith(MockitoExtension.class)
class PembayaranTopUpServiceTest {

    private static final String SERVER_KEY = "SB-Mid-server-test-key";

    @Mock
    private PembayaranTopUpRepository pembayaranRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TransaksiRepository transaksiRepository;

    @Mock
    private MidtransClient midtransClient;

    private PembayaranTopUpService service;

    @BeforeEach
    void setUp() {
        service = new PembayaranTopUpService(
                pembayaranRepository,
                userRepository,
                transaksiRepository,
                midtransClient,
                SERVER_KEY
        );
    }

    @Test
    void buatOrderTopUp_membuatStatusPendingTanpaMenambahSaldo() {
        User udin = buatUser(1L, "Udin", "udin@mail.com", "8811111101", new BigDecimal("10000.00"));
        when(userRepository.findByEmail("udin@mail.com")).thenReturn(Optional.of(udin));
        when(midtransClient.buatSnapTransaksi(anyString(), anyLong(), anyString(), anyString()))
                .thenReturn(new MidtransClient.SnapOrder("snap-token-123", "https://app.sandbox.midtrans.com/snap/v2/vtweb/snap-token-123"));
        when(pembayaranRepository.save(any(PembayaranTopUp.class))).thenAnswer(inv -> inv.getArgument(0));

        TopUpOrderResponse respon = service.buatOrderTopUp("udin@mail.com", new TopUpRequest(new BigDecimal("50000"), null));

        assertThat(respon.status()).isEqualTo(StatusPembayaranTopUp.PENDING);
        assertThat(respon.snapToken()).isEqualTo("snap-token-123");
        assertThat(respon.orderId()).startsWith("TOPUP-8811111101-");
        assertThat(udin.getSaldo()).isEqualByComparingTo("10000.00");
        verify(transaksiRepository, never()).save(any());
    }

    @Test
    void webhookSettlement_signatureValid_menambahSaldoDanCatatLedger() throws Exception {
        User udin = buatUser(1L, "Udin", "udin@mail.com", "8811111101", new BigDecimal("10000.00"));
        PembayaranTopUp order = buatOrder("TOPUP-8811111101-1", udin, new BigDecimal("50000.00"), StatusPembayaranTopUp.PENDING);

        when(pembayaranRepository.findByOrderIdForUpdate("TOPUP-8811111101-1")).thenReturn(Optional.of(order));
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(udin));

        String signature = sha512("TOPUP-8811111101-1" + "200" + "50000.00" + SERVER_KEY);
        MidtransWebhookPayload payload = new MidtransWebhookPayload(
                "TOPUP-8811111101-1", "200", "50000.00", "settlement", "accept", "bank_transfer", signature
        );

        service.tanganiWebhook(payload);

        assertThat(udin.getSaldo()).isEqualByComparingTo("60000.00");
        assertThat(order.getStatus()).isEqualTo(StatusPembayaranTopUp.BERHASIL);
        assertThat(order.getMetodePembayaran()).isEqualTo("bank_transfer");
        verify(transaksiRepository).save(any(Transaksi.class));
    }

    @Test
    void webhookDuplikat_orderSudahBerhasil_tidakMenambahSaldoDuaKali() throws Exception {
        User udin = buatUser(1L, "Udin", "udin@mail.com", "8811111101", new BigDecimal("60000.00"));
        PembayaranTopUp order = buatOrder("TOPUP-8811111101-1", udin, new BigDecimal("50000.00"), StatusPembayaranTopUp.BERHASIL);

        when(pembayaranRepository.findByOrderIdForUpdate("TOPUP-8811111101-1")).thenReturn(Optional.of(order));

        String signature = sha512("TOPUP-8811111101-1" + "200" + "50000.00" + SERVER_KEY);
        MidtransWebhookPayload payload = new MidtransWebhookPayload(
                "TOPUP-8811111101-1", "200", "50000.00", "settlement", "accept", "qris", signature
        );

        service.tanganiWebhook(payload);

        assertThat(udin.getSaldo()).isEqualByComparingTo("60000.00");
        verify(userRepository, never()).save(any());
        verify(transaksiRepository, never()).save(any());
    }

    @Test
    void webhookSignaturePalsu_ditolakUnauthorized() {
        MidtransWebhookPayload payload = new MidtransWebhookPayload(
                "TOPUP-1", "200", "50000.00", "settlement", "accept", "qris", "signature-palsu"
        );

        assertThatThrownBy(() -> service.tanganiWebhook(payload))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));

        verify(pembayaranRepository, never()).findByOrderIdForUpdate(anyString());
    }

    @Test
    void webhookExpire_menandaiGagalTanpaMenambahSaldo() throws Exception {
        User udin = buatUser(1L, "Udin", "udin@mail.com", "8811111101", new BigDecimal("10000.00"));
        PembayaranTopUp order = buatOrder("TOPUP-8811111101-1", udin, new BigDecimal("50000.00"), StatusPembayaranTopUp.PENDING);

        when(pembayaranRepository.findByOrderIdForUpdate("TOPUP-8811111101-1")).thenReturn(Optional.of(order));

        String signature = sha512("TOPUP-8811111101-1" + "202" + "50000.00" + SERVER_KEY);
        MidtransWebhookPayload payload = new MidtransWebhookPayload(
                "TOPUP-8811111101-1", "202", "50000.00", "expire", null, "echannel", signature
        );

        service.tanganiWebhook(payload);

        assertThat(order.getStatus()).isEqualTo(StatusPembayaranTopUp.GAGAL);
        assertThat(udin.getSaldo()).isEqualByComparingTo("10000.00");
        verify(transaksiRepository, never()).save(any());
    }

    private User buatUser(Long id, String nama, String email, String nomorRekening, BigDecimal saldo) {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", id);
        user.setNama(nama);
        user.setEmail(email);
        user.setNomorRekening(nomorRekening);
        user.setSaldo(saldo);
        return user;
    }

    private PembayaranTopUp buatOrder(String orderId, User user, BigDecimal jumlah, StatusPembayaranTopUp status) {
        PembayaranTopUp order = new PembayaranTopUp();
        order.setOrderId(orderId);
        order.setUser(user);
        order.setJumlah(jumlah);
        order.setStatus(status);
        return order;
    }

    private String sha512(String raw) throws Exception {
        byte[] hash = MessageDigest.getInstance("SHA-512").digest(raw.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(hash);
    }
}
