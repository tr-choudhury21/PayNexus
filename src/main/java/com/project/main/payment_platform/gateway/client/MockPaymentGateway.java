package com.project.main.payment_platform.gateway.client;

import com.project.main.payment_platform.gateway.dto.GatewayRequest;
import com.project.main.payment_platform.gateway.dto.GatewayResult;
import com.project.main.payment_platform.gateway.enums.GatewayResultStatus;
import com.project.main.payment_platform.payment.enums.PaymentMethod;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class MockPaymentGateway implements PaymentGateway{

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

        if (request.getAmount().compareTo(FAILURE_THRESHOLD) >= 0) {
            return GatewayResult.builder()
                    .status(GatewayResultStatus.FAILED)
                    .gatewayReference(generateGatewayReference())
                    .errorCode("MOCK_PAYMENT_DECLINED")
                    .errorMessage("Payment declined by mock gateway")
                    .build();
        }

        return GatewayResult.builder()
                .status(GatewayResultStatus.SUCCESS)
                .gatewayReference(generateGatewayReference())
                .build();
    }

    private String generateGatewayReference() {
        return GATEWAY_NAME + "-" + UUID.randomUUID();
    }
}
