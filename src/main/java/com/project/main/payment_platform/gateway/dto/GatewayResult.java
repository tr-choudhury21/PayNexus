package com.project.main.payment_platform.gateway.dto;

import com.project.main.payment_platform.gateway.enums.GatewayResultStatus;
import lombok.*;

@Builder
@Getter
@Data
@AllArgsConstructor
@NoArgsConstructor
public class GatewayResult {
    private GatewayResultStatus status;

    private String gatewayReference;

    private String errorCode;

    private String errorMessage;
}
