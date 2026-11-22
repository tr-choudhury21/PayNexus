package com.project.main.payment_platform.payment.service;

import com.project.main.payment_platform.exception.InvalidPaymentStatusException;
import com.project.main.payment_platform.exception.PaymentNotFoundException;
import com.project.main.payment_platform.exception.PaymentOwnershipException;
import com.project.main.payment_platform.gateway.dto.GatewayResult;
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
public class PaymentAttemptServiceImpl implements PaymentAttemptService{

    private final PaymentAttemptTransactionService transactionService;

    @Override
    public PaymentAttemptResponse createPaymentAttempt(UUID paymentId) {

        UUID customerId = SecurityUtils.getCurrentUserId();

        GatewayExecutionContext context =
                transactionService.initiateAttempt(paymentId, customerId);

        GatewayResult result = context.gateway()
                .processPayment(context.gatewayRequest());

        return transactionService.completeAttempt(
                context.attemptId(),
                result
        );
    }
}
