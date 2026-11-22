package com.project.main.payment_platform.exception;

import com.project.main.payment_platform.payment.enums.PaymentAttemptStatus;

public class InvalidPaymentAttemptStatusException extends RuntimeException{

    public InvalidPaymentAttemptStatusException(
            PaymentAttemptStatus status
    ) {
        super("Cannot complete payment attempt with status: " + status);
    }
}
