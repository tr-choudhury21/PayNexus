package com.project.main.payment_platform.gateway.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GatewayStatusRequest {

    private String paymentReference;

    private String gatewayReference;
}
