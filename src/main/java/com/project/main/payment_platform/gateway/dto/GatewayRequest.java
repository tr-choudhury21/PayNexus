package com.project.main.payment_platform.gateway.dto;

import com.project.main.payment_platform.payment.enums.PaymentMethod;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
@AllArgsConstructor
public class GatewayRequest {

    private String paymentReference;

    private BigDecimal amount;

    private String currency;

    private PaymentMethod paymentMethod;

    private String description;
}
