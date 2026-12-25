package com.udin.dompetdigital.pembayaran;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * Repository JPA untuk tabel "pembayaran_topup".
 * Menyediakan query locking (FOR UPDATE) agar webhook duplikat dari iPaymu tidak pernah memproses saldo dua kali.
 */
public interface PembayaranTopUpRepository extends JpaRepository<PembayaranTopUp, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PembayaranTopUp p JOIN FETCH p.user WHERE p.orderId = :orderId")
    Optional<PembayaranTopUp> findByOrderIdForUpdate(@Param("orderId") String orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PembayaranTopUp p JOIN FETCH p.user WHERE p.gatewayTransactionId = :gatewayTransactionId")
    Optional<PembayaranTopUp> findByGatewayTransactionIdForUpdate(@Param("gatewayTransactionId") String gatewayTransactionId);

    Optional<PembayaranTopUp> findByOrderIdAndUserId(String orderId, Long userId);

    Page<PembayaranTopUp> findByUserIdOrderByDibuatPadaDescIdDesc(Long userId, Pageable pageable);
}
