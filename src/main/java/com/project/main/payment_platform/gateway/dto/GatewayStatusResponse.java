package com.project.main.payment_platform.gateway.dto;

import com.project.main.payment_platform.gateway.enums.GatewayTransactionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GatewayStatusResponse {


    private GatewayTransactionStatus status;

    private String gatewayReference;
}
