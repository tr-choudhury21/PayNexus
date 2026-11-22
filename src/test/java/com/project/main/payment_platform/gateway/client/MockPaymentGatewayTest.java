package com.project.main.payment_platform.gateway.client;

import com.project.main.payment_platform.gateway.dto.GatewayRequest;
import com.project.main.payment_platform.gateway.dto.GatewayResult;
import com.project.main.payment_platform.gateway.enums.GatewayResultStatus;
import com.project.main.payment_platform.payment.enums.PaymentMethod;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
public class MockPaymentGatewayTest {

    private final MockPaymentGateway gateway =
            new MockPaymentGateway();

    @Test
    void shouldReturnSuccessForAmountBelowThreshold() {

        GatewayRequest request = GatewayRequest.builder()
                .paymentReference("PAY-TEST-001")
                .amount(new BigDecimal("5000.00"))
                .currency("INR")
                .paymentMethod(PaymentMethod.UPI)
                .description("Test payment")
                .build();

        GatewayResult result = gateway.processPayment(request);

        assertEquals(GatewayResultStatus.SUCCESS, result.getStatus());
        assertNotNull(result.getGatewayReference());
        assertNull(result.getErrorCode());
    }

    @Test
    void shouldReturnFailureForAmountAtOrAboveThreshold() {

        GatewayRequest request = GatewayRequest.builder()
                .paymentReference("PAY-TEST-002")
                .amount(new BigDecimal("10000.00"))
                .currency("INR")
                .paymentMethod(PaymentMethod.CARD)
                .description("Test payment")
                .build();

        GatewayResult result = gateway.processPayment(request);

        assertEquals(GatewayResultStatus.FAILED, result.getStatus());
        assertNotNull(result.getGatewayReference());
        assertEquals(
                "MOCK_PAYMENT_DECLINED",
                result.getErrorCode()
        );
    }

    @Test
    void shouldSupportAllPaymentMethods() {

        for (PaymentMethod method : PaymentMethod.values()) {
            assertTrue(gateway.supports(method));
        }
    }

    @Test
    void shouldReturnMockAsGatewayName() {
        assertEquals("MOCK", gateway.getGatewayName());
    }
}
