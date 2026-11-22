package com.project.main.payment_platform.payment.service;

import com.project.main.payment_platform.gateway.client.PaymentGateway;
import com.project.main.payment_platform.gateway.dto.GatewayRequest;

import java.util.UUID;

public record GatewayExecutionContext(UUID attemptId,
                                      PaymentGateway gateway,
                                      GatewayRequest gatewayRequest) {
}
