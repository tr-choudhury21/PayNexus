package com.project.main.payment_platform.payment.service;

import com.project.main.payment_platform.exception.GatewayException;
import com.project.main.payment_platform.exception.InvalidPaymentStatusException;
import com.project.main.payment_platform.exception.PaymentNotFoundException;
import com.project.main.payment_platform.exception.PaymentOwnershipException;
import com.project.main.payment_platform.gateway.dto.GatewayResult;
import com.project.main.payment_platform.gateway.enums.GatewayResultStatus;
import com.project.main.payment_platform.payment.dto.PaymentAttemptResponse;
import com.project.main.payment_platform.payment.entity.Payment;
import com.project.main.payment_platform.payment.entity.PaymentAttempt;
import com.project.main.payment_platform.payment.enums.PaymentAttemptStatus;
import com.project.main.payment_platform.payment.enums.PaymentStatus;
import com.project.main.payment_platform.payment.mapper.PaymentAttemptResponseMapper;
import com.project.main.payment_platform.payment.repository.PaymentAttemptRepository;
import com.project.main.payment_platform.payment.repository.PaymentRepository;
import com.project.main.payment_platform.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;


@Service
@RequiredArgsConstructor
public class PaymentAttemptServiceImpl implements PaymentAttemptService {

    private final PaymentAttemptTransactionService transactionService;

    @Override
    public PaymentAttemptResponse createPaymentAttempt(UUID paymentId) {

        UUID customerId = SecurityUtils.getCurrentUserId();

        // Step 1: Initiate attempt inside a database transaction
        GatewayExecutionContext context =
                transactionService.initiateAttempt(paymentId, customerId);

        // Step 2: Execute gateway call outside the database transaction
        GatewayResult result;

        try {
            result = context.gateway()
                    .processPayment(context.gatewayRequest());

        } catch (GatewayException exception) {

            // Gateway outcome is unknown
            result = GatewayResult.builder()
                    .status(GatewayResultStatus.TIMEOUT)
                    .errorCode("GATEWAY_COMMUNICATION_ERROR")
                    .errorMessage("Unable to confirm payment status from gateway")
                    .build();
        }

        // Step 3: Complete attempt inside a new database transaction
        return transactionService.completeAttempt(
                context.attemptId(),
                result
        );
    }
}

