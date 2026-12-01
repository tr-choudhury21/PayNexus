package com.project.main.payment_platform.gateway.client;

import com.project.main.payment_platform.exception.GatewayNotFoundException;
import com.project.main.payment_platform.payment.enums.PaymentMethod;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;


@Component
@RequiredArgsConstructor
public class GatewayResolver {

    private final List<PaymentGateway> paymentGateways;

    public PaymentGateway resolve(PaymentMethod paymentMethod) {

        return paymentGateways.stream()
                .filter(gateway -> gateway.supports(paymentMethod))
                .findFirst()
                .orElseThrow(() ->
                        new GatewayNotFoundException(paymentMethod)
                );
    }

    public PaymentGateway resolveByName(String gatewayName) {

        return paymentGateways.stream()
                .filter(gateway ->
                        gateway.getGatewayName().equalsIgnoreCase(gatewayName)
                )
                .findFirst()
                .orElseThrow(() ->
                        new IllegalStateException(
                                "No payment gateway found with name: " + gatewayName
                        )
                );
    }
}
