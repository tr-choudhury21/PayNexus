package com.project.main.payment_platform.gateway.client;

import com.project.main.payment_platform.gateway.dto.GatewayRequest;
import com.project.main.payment_platform.gateway.dto.GatewayResult;
import com.project.main.payment_platform.gateway.dto.GatewayStatusRequest;
import com.project.main.payment_platform.gateway.dto.GatewayStatusResponse;
import com.project.main.payment_platform.gateway.enums.GatewayResultStatus;
import com.project.main.payment_platform.gateway.enums.GatewayTransactionStatus;
import com.project.main.payment_platform.payment.enums.PaymentMethod;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class MockPaymentGateway implements PaymentGateway {

    private final Map<String, GatewayStatusResponse> transactions =
            new ConcurrentHashMap<>();

    private static final String GATEWAY_NAME = "MOCK";

    private static final BigDecimal FAILURE_THRESHOLD =
            new BigDecimal("10000");

    @Override
    public String getGatewayName() {
        return GATEWAY_NAME;
    }

    @Override
    public boolean supports(PaymentMethod paymentMethod) {
        return paymentMethod != null;
    }

    @Override
    public GatewayResult processPayment(GatewayRequest request) {

        String gatewayReference = generateGatewayReference();

        GatewayResult result;

        if (request.getAmount().compareTo(FAILURE_THRESHOLD) >= 0) {
            result = GatewayResult.builder()
                    .status(GatewayResultStatus.FAILED)
                    .gatewayReference(gatewayReference)
                    .errorCode("MOCK_PAYMENT_DECLINED")
                    .errorMessage("Payment declined by mock gateway")
                    .build();
        } else {
            result = GatewayResult.builder()
                    .status(GatewayResultStatus.SUCCESS)
                    .gatewayReference(gatewayReference)
                    .build();
        }

        GatewayTransactionStatus transactionStatus =
                result.getStatus() == GatewayResultStatus.SUCCESS
                        ? GatewayTransactionStatus.SUCCESS
                        : GatewayTransactionStatus.FAILED;

        transactions.put(
                request.getPaymentReference(),
                GatewayStatusResponse.builder()
                        .status(transactionStatus)
                        .gatewayReference(gatewayReference)
                        .build()
        );

        return result;
    }

    @Override
    public GatewayStatusResponse checkPaymentStatus(
            GatewayStatusRequest request) {

        GatewayStatusResponse response = null;

        if (request.getGatewayReference() != null) {
            response = transactions.values()
                    .stream()
                    .filter(transaction ->
                            request.getGatewayReference()
                                    .equals(transaction.getGatewayReference()))
                    .findFirst()
                    .orElse(null);
        }

        if (response == null && request.getPaymentReference() != null) {
            response = transactions.get(request.getPaymentReference());
        }

        if (response == null) {
            return GatewayStatusResponse.builder()
                    .status(GatewayTransactionStatus.NOT_FOUND)
                    .build();
        }

        return response;
    }

    private String generateGatewayReference() {
        return GATEWAY_NAME + "-" + UUID.randomUUID();
    }
}
