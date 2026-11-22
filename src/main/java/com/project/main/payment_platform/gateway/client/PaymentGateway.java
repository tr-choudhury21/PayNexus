package com.project.main.payment_platform.gateway.client;

import com.project.main.payment_platform.gateway.dto.GatewayRequest;
import com.project.main.payment_platform.gateway.dto.GatewayResult;
import com.project.main.payment_platform.payment.enums.PaymentMethod;

public interface PaymentGateway {

    String getGatewayName();

    boolean supports(PaymentMethod paymentMethod);

    GatewayResult processPayment(GatewayRequest request);
}
