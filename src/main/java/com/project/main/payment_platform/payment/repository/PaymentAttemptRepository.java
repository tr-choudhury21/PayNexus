package com.project.main.payment_platform.payment.repository;

import com.project.main.payment_platform.payment.entity.PaymentAttempt;
import com.project.main.payment_platform.payment.enums.PaymentAttemptStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;


public interface PaymentAttemptRepository extends JpaRepository<PaymentAttempt, UUID> {

    List<PaymentAttempt> findAllByPayment_IdOrderByAttemptNumberAsc(
            UUID paymentId
    );

    Optional<PaymentAttempt> findByPayment_IdAndAttemptNumber(
            UUID paymentId,
            Integer attemptNumber
    );

    boolean existsByPayment_IdAndAttemptNumber(
            UUID paymentId,
            Integer attemptNumber
    );

    Optional<PaymentAttempt> findByGatewayNameAndGatewayReference(
            String gatewayName,
            String gatewayReference
    );

    List<PaymentAttempt> findAllByPayment_Id(UUID paymentId);

    @EntityGraph(attributePaths = "payment")
    List<PaymentAttempt> findAllByStatus(
            PaymentAttemptStatus status
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT pa
        FROM PaymentAttempt pa
        WHERE pa.id = :attemptId
        """)
    Optional<PaymentAttempt> findByIdWithLock(
            @Param("attemptId") UUID attemptId
    );

    long countByPayment_Id(UUID paymentId);
}
