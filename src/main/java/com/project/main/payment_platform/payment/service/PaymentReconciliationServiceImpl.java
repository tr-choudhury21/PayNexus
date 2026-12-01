package com.project.main.payment_platform.payment.service;

import com.project.main.payment_platform.exception.GatewayException;
import com.project.main.payment_platform.gateway.client.GatewayResolver;
import com.project.main.payment_platform.gateway.client.PaymentGateway;
import com.project.main.payment_platform.gateway.dto.GatewayStatusRequest;
import com.project.main.payment_platform.gateway.dto.GatewayStatusResponse;
import com.project.main.payment_platform.payment.entity.PaymentAttempt;
import com.project.main.payment_platform.payment.enums.PaymentAttemptStatus;
import com.project.main.payment_platform.payment.repository.PaymentAttemptRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentReconciliationServiceImpl
        implements PaymentReconciliationService {

    private final PaymentAttemptRepository paymentAttemptRepository;
    private final GatewayResolver gatewayResolver;
    private final PaymentReconciliationTransactionService
            reconciliationTransactionService;

    @Override
    public void reconcileTimedOutPayments() {

        List<PaymentAttempt> timedOutAttempts =
                paymentAttemptRepository.findAllByStatus(
                        PaymentAttemptStatus.TIMEOUT
                );

        for (PaymentAttempt attempt : timedOutAttempts) {

            try {
                reconcileAttempt(attempt);

            } catch (GatewayException ex) {

                log.warn(
                        "Gateway status inquiry failed for attempt {} using gateway {}. " +
                                "It will be retried in the next reconciliation cycle.",
                        attempt.getId(),
                        attempt.getGatewayName(),
                        ex
                );
            }
        }
    }

    private void reconcileAttempt(PaymentAttempt attempt) {

        PaymentGateway gateway =
                gatewayResolver.resolveByName(attempt.getGatewayName());

        GatewayStatusRequest request = GatewayStatusRequest.builder()
                .paymentReference(
                        attempt.getPayment().getPaymentReference()
                )
                .gatewayReference(attempt.getGatewayReference())
                .build();

        GatewayStatusResponse response =
                gateway.checkPaymentStatus(request);

        reconciliationTransactionService.updateReconciliationResult(
                attempt.getId(),
                response
        );
    }
}
