package com.project.main.payment_platform.exception;

import java.util.UUID;

public class PaymentAttemptNotFoundException extends RuntimeException{

    public PaymentAttemptNotFoundException(UUID attemptId) {
        super("Payment attempt not found with ID: " + attemptId);
    }
}
