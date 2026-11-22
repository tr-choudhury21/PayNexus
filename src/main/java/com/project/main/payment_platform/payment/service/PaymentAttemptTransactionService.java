package com.project.main.payment_platform.payment.service;


import com.project.main.payment_platform.exception.*;
import com.project.main.payment_platform.gateway.client.GatewayResolver;
import com.project.main.payment_platform.gateway.client.PaymentGateway;
import com.project.main.payment_platform.gateway.dto.GatewayRequest;
import com.project.main.payment_platform.gateway.dto.GatewayResult;
import com.project.main.payment_platform.payment.dto.PaymentAttemptResponse;
import com.project.main.payment_platform.payment.entity.Payment;
import com.project.main.payment_platform.payment.entity.PaymentAttempt;
import com.project.main.payment_platform.payment.enums.PaymentAttemptStatus;
import com.project.main.payment_platform.payment.enums.PaymentStatus;
import com.project.main.payment_platform.payment.mapper.PaymentAttemptResponseMapper;
import com.project.main.payment_platform.payment.repository.PaymentAttemptRepository;
import com.project.main.payment_platform.payment.repository.PaymentRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentAttemptTransactionService {

    private final PaymentRepository paymentRepository;
    private final PaymentAttemptRepository paymentAttemptRepository;
    private final PaymentAttemptResponseMapper paymentAttemptMapper;
    private final GatewayResolver gatewayResolver;

    @Transactional
    public GatewayExecutionContext initiateAttempt(
            UUID paymentId,
            UUID customerId
    ) {

        Payment payment = paymentRepository.findByIdWithLock(paymentId)
                .orElseThrow(() -> new PaymentNotFoundException(paymentId));

        if (!payment.getCustomer().getId().equals(customerId)) {
            throw new PaymentOwnershipException();
        }

        PaymentStatus status = payment.getStatus();

        if (status != PaymentStatus.CREATED &&
                status != PaymentStatus.FAILED) {
            throw new InvalidPaymentStatusException(status);
        }

        PaymentGateway gateway =
                gatewayResolver.resolve(payment.getPaymentMethod());

        int nextAttemptNumber = Math.toIntExact(
                paymentAttemptRepository.countByPayment_Id(paymentId) + 1
        );

        PaymentAttempt attempt = new PaymentAttempt();

        attempt.setPayment(payment);
        attempt.setAttemptNumber(nextAttemptNumber);
        attempt.setGatewayName(gateway.getGatewayName());
        attempt.setStatus(PaymentAttemptStatus.PROCESSING);

        PaymentAttempt savedAttempt =
                paymentAttemptRepository.save(attempt);

        payment.setStatus(PaymentStatus.PROCESSING);

        GatewayRequest gatewayRequest = GatewayRequest.builder()
                .paymentReference(payment.getPaymentReference())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .paymentMethod(payment.getPaymentMethod())
                .description(payment.getDescription())
                .build();

        return new GatewayExecutionContext(
                savedAttempt.getId(),
                gateway,
                gatewayRequest
        );
    }

    @Transactional
    public PaymentAttemptResponse completeAttempt(
            UUID attemptId,
            GatewayResult result
    ) {

        PaymentAttempt attempt = paymentAttemptRepository.findById(attemptId)
                .orElseThrow(() ->
                        new PaymentAttemptNotFoundException(attemptId)
                );

        Payment payment = attempt.getPayment();

        if (attempt.getStatus() != PaymentAttemptStatus.PROCESSING) {
            throw new InvalidPaymentAttemptStatusException(
                    attempt.getStatus()
            );
        }

        if (result == null || result.getStatus() == null) {
            throw new IllegalArgumentException(
                    "Gateway returned an invalid result"
            );
        }

        attempt.setGatewayReference(result.getGatewayReference());
        attempt.setErrorCode(result.getErrorCode());
        attempt.setErrorMessage(result.getErrorMessage());
        attempt.setCompletedAt(OffsetDateTime.now());

        switch (result.getStatus()) {

            case SUCCESS -> {
                attempt.setStatus(PaymentAttemptStatus.SUCCEEDED);
                payment.setStatus(PaymentStatus.SUCCEEDED);
            }

            case FAILED -> {
                attempt.setStatus(PaymentAttemptStatus.FAILED);
                payment.setStatus(PaymentStatus.FAILED);
            }

            case TIMEOUT -> {
                attempt.setStatus(PaymentAttemptStatus.TIMEOUT);

                // Keep payment in PROCESSING.
                // The actual gateway outcome is still unknown.
            }
        }

        return paymentAttemptMapper.toResponse(attempt);
    }
}
