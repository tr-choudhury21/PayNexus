package com.project.main.payment_platform.gateway.client;

import com.project.main.payment_platform.exception.GatewayNotFoundException;
import com.project.main.payment_platform.payment.enums.PaymentMethod;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class GatewayResolverTest {

    @Mock
    private PaymentGateway mockGateway;

    private GatewayResolver gatewayResolver;

    @BeforeEach
    void setUp() {
        gatewayResolver = new GatewayResolver(List.of(mockGateway));
    }

    @Test
    void shouldReturnGatewayThatSupportsPaymentMethod() {

        when(mockGateway.supports(PaymentMethod.UPI))
                .thenReturn(true);

        PaymentGateway result =
                gatewayResolver.resolve(PaymentMethod.UPI);

        assertSame(mockGateway, result);
    }

    @Test
    void shouldThrowExceptionWhenNoGatewaySupportsPaymentMethod() {

        when(mockGateway.supports(PaymentMethod.CARD))
                .thenReturn(false);

        assertThrows(
                GatewayNotFoundException.class,
                () -> gatewayResolver.resolve(PaymentMethod.CARD)
        );
    }
}
