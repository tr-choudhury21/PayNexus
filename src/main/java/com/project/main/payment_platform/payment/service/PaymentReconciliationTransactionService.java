package com.project.main.payment_platform.payment.service;

import com.project.main.payment_platform.gateway.dto.GatewayStatusResponse;
import com.project.main.payment_platform.gateway.enums.GatewayTransactionStatus;
import com.project.main.payment_platform.payment.entity.Payment;
import com.project.main.payment_platform.payment.entity.PaymentAttempt;
import com.project.main.payment_platform.payment.enums.PaymentAttemptStatus;
import com.project.main.payment_platform.payment.enums.PaymentStatus;
import com.project.main.payment_platform.payment.repository.PaymentAttemptRepository;
import com.project.main.payment_platform.payment.repository.PaymentRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentReconciliationTransactionService {

    private final PaymentAttemptRepository paymentAttemptRepository;
    private final PaymentRepository paymentRepository;

    @Transactional
    public void updateReconciliationResult(
            UUID attemptId,
            GatewayStatusResponse response
    ) {

        PaymentAttempt attempt = paymentAttemptRepository
                .findByIdWithLock(attemptId)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Payment attempt not found: " + attemptId
                        )
                );

        // Another process may already have reconciled this attempt.
        if (attempt.getStatus() != PaymentAttemptStatus.TIMEOUT) {
            return;
        }

        if (response == null || response.getStatus() == null) {
            return;
        }

        // Only confirmed gateway outcomes can finalize a payment.
        if (response.getStatus() != GatewayTransactionStatus.SUCCESS
                && response.getStatus() != GatewayTransactionStatus.FAILED) {
            return;
        }

        Payment payment = paymentRepository
                .findByIdWithLock(attempt.getPayment().getId())
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Payment not found"
                        )
                );

        // Preserve an existing gateway reference if none is returned.
        if (response.getGatewayReference() != null) {
            attempt.setGatewayReference(response.getGatewayReference());
        }

        attempt.setCompletedAt(OffsetDateTime.now());

        if (response.getStatus() == GatewayTransactionStatus.SUCCESS) {

            attempt.setStatus(PaymentAttemptStatus.SUCCEEDED);
            attempt.setErrorCode(null);
            attempt.setErrorMessage(null);

            payment.setStatus(PaymentStatus.SUCCEEDED);

        } else {

            attempt.setStatus(PaymentAttemptStatus.FAILED);
            attempt.setErrorCode("GATEWAY_PAYMENT_FAILED");
            attempt.setErrorMessage(
                    "Gateway confirmed that the payment failed"
            );

            payment.setStatus(PaymentStatus.FAILED);
        }
    }
}
