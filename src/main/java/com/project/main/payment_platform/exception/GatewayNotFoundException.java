package com.project.main.payment_platform.exception;

import com.project.main.payment_platform.payment.enums.PaymentMethod;

public class GatewayNotFoundException extends RuntimeException{

    public GatewayNotFoundException(PaymentMethod paymentMethod) {
        super("No payment gateway available for payment method: "
                + paymentMethod);
    }
}
