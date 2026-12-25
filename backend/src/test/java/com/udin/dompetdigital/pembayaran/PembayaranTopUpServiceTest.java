package com.udin.dompetdigital.pembayaran;

import com.udin.dompetdigital.common.ApiException;
import com.udin.dompetdigital.notifikasi.NotifikasiTransaksiEvent;
import com.udin.dompetdigital.transaksi.Transaksi;
import com.udin.dompetdigital.transaksi.TransaksiRepository;
import com.udin.dompetdigital.user.User;
import com.udin.dompetdigital.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit test PembayaranTopUpService: memverifikasi Direct Payment (VA &amp; QRIS),
 * penolakan channel tidak valid, validasi X-Signature iPaymu, idempotency, dan sinkronisasi status.
 */
@ExtendWith(MockitoExtension.class)
class PembayaranTopUpServiceTest {

    private static final String IPAYMU_VA = "1179000899";

    @Mock
    private PembayaranTopUpRepository pembayaranRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TransaksiRepository transaksiRepository;

    @Mock
    private IpaymuClient ipaymuClient;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private PembayaranTopUpService service;

    @BeforeEach
    void setUp() {
        service = new PembayaranTopUpService(
                pembayaranRepository,
                userRepository,
                transaksiRepository,
                ipaymuClient,
                eventPublisher,
                IPAYMU_VA
        );
    }

    @Test
    void buatOrderTopUp_virtualAccountBni_menyimpanNomorVaDanTransactionId() {
        User udin = buatUser(1L, "Udin", "udin@mail.com", "8811111101", new BigDecimal("10000.00"));
        when(userRepository.findByEmail("udin@mail.com")).thenReturn(Optional.of(udin));
        when(ipaymuClient.buatDirectPayment(anyString(), anyLong(), anyString(), anyString(), eq("va"), eq("bni")))
                .thenReturn(new IpaymuClient.DirectPaymentOrder(
                        "262659",
                        "session-bni-123",
                        "VA",
                        "BNI",
                        "000067436230",
                        "VA BNI",
                        null,
                        null,
                        null,
                        "2026-12-25 16:22:41"
                ));
        when(pembayaranRepository.save(any(PembayaranTopUp.class))).thenAnswer(inv -> inv.getArgument(0));

        TopUpOrderResponse respon = service.buatOrderTopUp(
                "udin@mail.com",
                new TopUpRequest(new BigDecimal("50000"), null, "va", "bni")
        );

        assertThat(respon.status()).isEqualTo(StatusPembayaranTopUp.PENDING);
        assertThat(respon.gatewayTransactionId()).isEqualTo("262659");
        assertThat(respon.channelPembayaran()).isEqualTo("BNI");
        assertThat(respon.kodePembayaran()).isEqualTo("000067436230");
        assertThat(respon.kadaluarsaPada()).isEqualTo("2026-12-25 16:22:41");
        assertThat(respon.orderId()).startsWith("TOPUP-8811111101-");
        assertThat(udin.getSaldo()).isEqualByComparingTo("10000.00");
        verify(transaksiRepository, never()).save(any());
    }

    @Test
    void buatOrderTopUp_qris_menyimpanQrStringDanQrImage() {
        User udin = buatUser(1L, "Udin", "udin@mail.com", "8811111101", new BigDecimal("10000.00"));
        when(userRepository.findByEmail("udin@mail.com")).thenReturn(Optional.of(udin));
        when(ipaymuClient.buatDirectPayment(anyString(), anyLong(), anyString(), anyString(), eq("qris"), eq("qris")))
                .thenReturn(new IpaymuClient.DirectPaymentOrder(
                        "262658",
                        "session-qris-123",
                        "QRIS",
                        "QRIS",
                        "QRIS-STRING-DEMO",
                        "iPaymu",
                        "00020101021226580014ID.CO.QRIS.WWW",
                        "https://sandbox.ipaymu.com/qris-basic/demo",
                        "https://sandbox.ipaymu.com/qris/demo",
                        "2026-12-25 16:22:41"
                ));
        when(pembayaranRepository.save(any(PembayaranTopUp.class))).thenAnswer(inv -> inv.getArgument(0));

        TopUpOrderResponse respon = service.buatOrderTopUp(
                "udin@mail.com",
                new TopUpRequest(new BigDecimal("50000"), null, "qris", "qris")
        );

        assertThat(respon.status()).isEqualTo(StatusPembayaranTopUp.PENDING);
        assertThat(respon.gatewayTransactionId()).isEqualTo("262658");
        assertThat(respon.channelPembayaran()).isEqualTo("QRIS");
        assertThat(respon.kodePembayaran()).isEqualTo("00020101021226580014ID.CO.QRIS.WWW");
        assertThat(respon.qrImageUrl()).isEqualTo("https://sandbox.ipaymu.com/qris-basic/demo");
    }

    @Test
    void buatOrderTopUp_channelTidakDidukung_ditolakBadRequest() {
        User udin = buatUser(1L, "Udin", "udin@mail.com", "8811111101", new BigDecimal("10000.00"));
        when(userRepository.findByEmail("udin@mail.com")).thenReturn(Optional.of(udin));

        assertThatThrownBy(() -> service.buatOrderTopUp(
                "udin@mail.com",
                new TopUpRequest(new BigDecimal("50000"), null, "va", "bank_ga_ada")
        ))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void webhookBerhasil_signatureValid_menambahSaldoDanCatatLedger() {
        User udin = buatUser(1L, "Udin", "udin@mail.com", "8811111101", new BigDecimal("10000.00"));
        PembayaranTopUp order = buatOrder("TOPUP-8811111101-1", "262659", udin, new BigDecimal("50000.00"), StatusPembayaranTopUp.PENDING);

        when(pembayaranRepository.findByOrderIdForUpdate("TOPUP-8811111101-1")).thenReturn(Optional.of(order));
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(udin));

        Map<String, Object> payload = buatPayloadForm("TOPUP-8811111101-1", "1", "berhasil", "va", "bni", "50000.00");
        String signature = buatSignatureForm(payload);

        service.tanganiWebhook(payload, null, signature, true);

        assertThat(udin.getSaldo()).isEqualByComparingTo("60000.00");
        assertThat(order.getStatus()).isEqualTo(StatusPembayaranTopUp.BERHASIL);
        assertThat(order.getMetodePembayaran()).isEqualTo("VA - BNI");
        verify(transaksiRepository).save(any(Transaksi.class));
        verify(eventPublisher).publishEvent(any(NotifikasiTransaksiEvent.class));
    }

    @Test
    void webhookDuplikat_orderSudahBerhasil_tidakMenambahSaldoDuaKali() {
        User udin = buatUser(1L, "Udin", "udin@mail.com", "8811111101", new BigDecimal("60000.00"));
        PembayaranTopUp order = buatOrder("TOPUP-8811111101-1", "262658", udin, new BigDecimal("50000.00"), StatusPembayaranTopUp.BERHASIL);

        when(pembayaranRepository.findByOrderIdForUpdate("TOPUP-8811111101-1")).thenReturn(Optional.of(order));

        Map<String, Object> payload = buatPayloadForm("TOPUP-8811111101-1", "1", "berhasil", "qris", "qris", "50000.00");
        String signature = buatSignatureForm(payload);

        service.tanganiWebhook(payload, null, signature, true);

        assertThat(udin.getSaldo()).isEqualByComparingTo("60000.00");
        verify(userRepository, never()).save(any());
        verify(transaksiRepository, never()).save(any());
    }

    @Test
    void webhookSignaturePalsu_ditolakUnauthorized() {
        Map<String, Object> payload = buatPayloadForm("TOPUP-1", "1", "berhasil", "qris", "qris", "50000.00");

        assertThatThrownBy(() -> service.tanganiWebhook(payload, null, "signature-palsu", true))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));

        verify(pembayaranRepository, never()).findByOrderIdForUpdate(anyString());
    }

    @Test
    void webhookExpired_menandaiGagalTanpaMenambahSaldo() {
        User udin = buatUser(1L, "Udin", "udin@mail.com", "8811111101", new BigDecimal("10000.00"));
        PembayaranTopUp order = buatOrder("TOPUP-8811111101-1", "262659", udin, new BigDecimal("50000.00"), StatusPembayaranTopUp.PENDING);

        when(pembayaranRepository.findByOrderIdForUpdate("TOPUP-8811111101-1")).thenReturn(Optional.of(order));

        Map<String, Object> payload = buatPayloadForm("TOPUP-8811111101-1", "-2", "expired", "va", "bni", "50000.00");
        String signature = buatSignatureForm(payload);

        service.tanganiWebhook(payload, null, signature, true);

        assertThat(order.getStatus()).isEqualTo(StatusPembayaranTopUp.GAGAL);
        assertThat(udin.getSaldo()).isEqualByComparingTo("10000.00");
        verify(transaksiRepository, never()).save(any());
    }

    @Test
    void cekDanSinkronStatus_ketikaIpaymuBerhasil_menambahSaldoIdempoten() {
        User udin = buatUser(1L, "Udin", "udin@mail.com", "8811111101", new BigDecimal("10000.00"));
        PembayaranTopUp order = buatOrder("TOPUP-8811111101-1", "262659", udin, new BigDecimal("50000.00"), StatusPembayaranTopUp.PENDING);

        when(userRepository.findIdByEmail("udin@mail.com")).thenReturn(Optional.of(1L));
        when(pembayaranRepository.findByOrderIdAndUserId("TOPUP-8811111101-1", 1L)).thenReturn(Optional.of(order));
        when(ipaymuClient.cekStatusTransaksi("TOPUP-8811111101-1", "262659"))
                .thenReturn(new IpaymuClient.IpaymuTransactionStatus(1, "Berhasil", "va", "bni", "50000.00", "262659"));
        when(pembayaranRepository.findByOrderIdForUpdate("TOPUP-8811111101-1")).thenReturn(Optional.of(order));
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(udin));

        TopUpOrderResponse respon = service.cekDanSinkronStatus("udin@mail.com", "TOPUP-8811111101-1");

        assertThat(respon.status()).isEqualTo(StatusPembayaranTopUp.BERHASIL);
        assertThat(respon.metodePembayaran()).isEqualTo("VA - BNI");
        assertThat(udin.getSaldo()).isEqualByComparingTo("60000.00");
        verify(transaksiRepository).save(any(Transaksi.class));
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

    private PembayaranTopUp buatOrder(
            String orderId, String gatewayTransactionId, User user, BigDecimal jumlah, StatusPembayaranTopUp status) {
        PembayaranTopUp order = new PembayaranTopUp();
        order.setOrderId(orderId);
        order.setGatewayTransactionId(gatewayTransactionId);
        order.setUser(user);
        order.setJumlah(jumlah);
        order.setStatus(status);
        return order;
    }

    private Map<String, Object> buatPayloadForm(
            String referenceId, String statusCode, String status, String via, String channel, String subTotal) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("trx_id", "262659");
        map.put("sid", "session-ipaymu-123");
        map.put("reference_id", referenceId);
        map.put("status_code", statusCode);
        map.put("status", status);
        map.put("via", via);
        map.put("channel", channel);
        map.put("sub_total", subTotal);
        return map;
    }

    private String buatSignatureForm(Map<String, Object> payload) {
        TreeMap<String, Object> normalized = new TreeMap<>(payload);
        normalized.put("trx_id", Long.parseLong(String.valueOf(payload.get("trx_id"))));
        normalized.put("status_code", Long.parseLong(String.valueOf(payload.get("status_code"))));
        normalized.put("additional_info", List.of());
        String json = JsonMapper.shared().writeValueAsString(normalized);
        return IpaymuClient.hmacSha256Hex(json, IPAYMU_VA);
    }
}
