package com.project.main.payment_platform.payment;

import com.project.main.payment_platform.exception.GatewayException;
import com.project.main.payment_platform.gateway.client.MockPaymentGateway;
import com.project.main.payment_platform.gateway.dto.GatewayRequest;
import com.project.main.payment_platform.gateway.dto.GatewayStatusRequest;
import com.project.main.payment_platform.gateway.dto.GatewayStatusResponse;
import com.project.main.payment_platform.gateway.enums.GatewayTransactionStatus;
import com.project.main.payment_platform.payment.dto.PaymentAttemptResponse;
import com.project.main.payment_platform.payment.entity.Payment;
import com.project.main.payment_platform.payment.entity.PaymentAttempt;
import com.project.main.payment_platform.payment.enums.PaymentAttemptStatus;
import com.project.main.payment_platform.payment.enums.PaymentMethod;
import com.project.main.payment_platform.payment.enums.PaymentStatus;
import com.project.main.payment_platform.payment.repository.PaymentAttemptRepository;
import com.project.main.payment_platform.payment.repository.PaymentRepository;
import com.project.main.payment_platform.payment.service.PaymentAttemptService;
import com.project.main.payment_platform.payment.service.PaymentReconciliationService;
import com.project.main.payment_platform.security.CustomUserDetails;
import com.project.main.payment_platform.user.entity.Role;
import com.project.main.payment_platform.user.entity.User;
import com.project.main.payment_platform.user.entity.UserStatus;
import com.project.main.payment_platform.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest
@Testcontainers
public class PaymentReconciliationServiceIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:17")
                    .withDatabaseName("payment_platform")
                    .withUsername("postgres")
                    .withPassword("postgres")
                    .withEnv("TZ", "Asia/Kolkata")
                    .withEnv("PGTZ", "Asia/Kolkata");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",
                () -> postgres.getJdbcUrl()
                        + "?options=-c%20TimeZone=Asia%2FKolkata");
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private PaymentAttemptService paymentAttemptService;

    @Autowired
    private PaymentReconciliationService paymentReconciliationService;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private PaymentAttemptRepository paymentAttemptRepository;

    @Autowired
    private UserRepository userRepository;

    private Payment secondPayment;

    @MockitoSpyBean
    private MockPaymentGateway mockPaymentGateway;

    private User customer;
    private User merchant;
    private Payment payment;

    private User createCustomer() {

        User customer = new User();

        customer.setEmail("customer-" + UUID.randomUUID() + "@test.com");
        customer.setPasswordHash("encoded-password");
        customer.setFirstName("Test");
        customer.setLastName("Customer");
        customer.setRole(Role.CUSTOMER);
        customer.setStatus(UserStatus.ACTIVE);

        return userRepository.saveAndFlush(customer);
    }

    private User createMerchant() {

        User merchant = new User();

        merchant.setEmail("merchant-" + UUID.randomUUID() + "@test.com");
        merchant.setPasswordHash("encoded-password");
        merchant.setFirstName("Test");
        merchant.setLastName("Merchant");
        merchant.setRole(Role.MERCHANT);
        merchant.setStatus(UserStatus.ACTIVE);

        return userRepository.saveAndFlush(merchant);
    }

    private void authenticateUser(User user) {

        CustomUserDetails userDetails = new CustomUserDetails(user);

        Authentication authentication =
                new UsernamePasswordAuthenticationToken(
                        userDetails,
                        null,
                        userDetails.getAuthorities()
                );

        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private Payment createSecondPayment() {

        Payment secondPayment = new Payment();

        secondPayment.setPaymentReference("PAY-" + UUID.randomUUID());
        secondPayment.setCustomer(customer);
        secondPayment.setMerchant(merchant);
        secondPayment.setAmount(new BigDecimal("1500.00"));
        secondPayment.setCurrency("INR");
        secondPayment.setStatus(PaymentStatus.CREATED);
        secondPayment.setPaymentMethod(PaymentMethod.UPI);
        secondPayment.setDescription("Second integration test payment");

        return paymentRepository.saveAndFlush(secondPayment);
    }

    @BeforeEach
    void setUp() {

        customer = createCustomer();
        merchant = createMerchant();

        payment = new Payment();
        payment.setPaymentReference("PAY-" + UUID.randomUUID());
        payment.setCustomer(customer);
        payment.setMerchant(merchant);
        payment.setAmount(new BigDecimal("2500.00"));
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.CREATED);
        payment.setPaymentMethod(PaymentMethod.UPI);
        payment.setDescription("Integration test payment");

        payment = paymentRepository.saveAndFlush(payment);

        authenticateUser(customer);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();

        if (payment != null) {
            List<PaymentAttempt> attempts =
                    paymentAttemptRepository.findAllByPayment_Id(payment.getId());

            paymentAttemptRepository.deleteAll(attempts);
            paymentRepository.deleteById(payment.getId());
        }

        if (secondPayment != null) {
            List<PaymentAttempt> attempts =
                    paymentAttemptRepository.findAllByPayment_Id(secondPayment.getId());

            paymentAttemptRepository.deleteAll(attempts);
            paymentRepository.deleteById(secondPayment.getId());
        }

        secondPayment = null;
    }

    private PaymentAttemptResponse createTimedOutAttempt() {

        authenticateUser(customer);

        doThrow(new GatewayException("Gateway communication failed"))
                .when(mockPaymentGateway)
                .processPayment(any(GatewayRequest.class));

        return paymentAttemptService.createPaymentAttempt(payment.getId());
    }


    @Test
    void shouldReconcileTimedOutAttemptWhenGatewayConfirmsSuccess() {

        // Arrange: authenticate the customer
        authenticateUser(customer);

        // Simulate successful gateway processing followed by a lost response.
        doAnswer(invocation -> {
            invocation.callRealMethod();

            throw new GatewayException(
                    "Gateway response lost after successful processing"
            );
        }).when(mockPaymentGateway)
                .processPayment(any(GatewayRequest.class));

        // Act 1: initiate payment.
        PaymentAttemptResponse timeoutResponse =
                paymentAttemptService.createPaymentAttempt(payment.getId());

        // Verify that PayNexus recorded a timeout.
        assertEquals(
                PaymentAttemptStatus.TIMEOUT,
                timeoutResponse.getStatus()
        );

        PaymentAttempt timedOutAttempt =
                paymentAttemptRepository.findById(timeoutResponse.getId())
                        .orElseThrow();

        assertEquals(
                PaymentAttemptStatus.TIMEOUT,
                timedOutAttempt.getStatus()
        );

        assertNull(timedOutAttempt.getGatewayReference());

        // The parent payment should remain PROCESSING.
        Payment paymentBeforeReconciliation =
                paymentRepository.findById(payment.getId())
                        .orElseThrow();

        assertEquals(
                PaymentStatus.PROCESSING,
                paymentBeforeReconciliation.getStatus()
        );

        // Act 2: reconcile the timed-out payment.
        paymentReconciliationService.reconcileTimedOutPayments();

        // Assert: gateway confirms SUCCESS.
        PaymentAttempt reconciledAttempt =
                paymentAttemptRepository.findById(timeoutResponse.getId())
                        .orElseThrow();

        assertEquals(
                PaymentAttemptStatus.SUCCEEDED,
                reconciledAttempt.getStatus()
        );

        assertNotNull(reconciledAttempt.getGatewayReference());
        assertNotNull(reconciledAttempt.getCompletedAt());

        Payment reconciledPayment =
                paymentRepository.findById(payment.getId())
                        .orElseThrow();

        assertEquals(
                PaymentStatus.SUCCEEDED,
                reconciledPayment.getStatus()
        );
    }

    @Test
    void shouldReconcileTimedOutAttemptWhenGatewayConfirmsFailure() {

        // Arrange
        PaymentAttemptResponse timeoutResponse = createTimedOutAttempt();

        doAnswer(invocation ->
                GatewayStatusResponse.builder()
                        .status(GatewayTransactionStatus.FAILED)
                        .gatewayReference("MOCK-FAILED-" + UUID.randomUUID())
                        .build()
        ).when(mockPaymentGateway)
                .checkPaymentStatus(any(GatewayStatusRequest.class));

        // Act
        paymentReconciliationService.reconcileTimedOutPayments();

        // Assert attempt
        PaymentAttempt reconciledAttempt =
                paymentAttemptRepository.findById(timeoutResponse.getId())
                        .orElseThrow();

        assertEquals(
                PaymentAttemptStatus.FAILED,
                reconciledAttempt.getStatus()
        );

        assertNotNull(reconciledAttempt.getGatewayReference());
        assertTrue(
                reconciledAttempt.getGatewayReference()
                        .startsWith("MOCK-FAILED-")
        );

        assertEquals(
                "GATEWAY_PAYMENT_FAILED",
                reconciledAttempt.getErrorCode()
        );

        assertNotNull(reconciledAttempt.getCompletedAt());

        // Assert payment
        Payment reconciledPayment =
                paymentRepository.findById(payment.getId())
                        .orElseThrow();

        assertEquals(
                PaymentStatus.FAILED,
                reconciledPayment.getStatus()
        );
    }

    @ParameterizedTest
    @EnumSource(
            value = GatewayTransactionStatus.class,
            names = {"PENDING", "NOT_FOUND", "UNKNOWN"}
    )
    void shouldKeepPaymentInProcessingWhenGatewayStatusIsUnresolved(
            GatewayTransactionStatus gatewayStatus
    ) {

        // Arrange
        PaymentAttemptResponse timeoutResponse = createTimedOutAttempt();

        doReturn(
                GatewayStatusResponse.builder()
                        .status(gatewayStatus)
                        .gatewayReference("MOCK-UNRESOLVED-" + UUID.randomUUID())
                        .build()
        ).when(mockPaymentGateway)
                .checkPaymentStatus(any(GatewayStatusRequest.class));

        // Act
        paymentReconciliationService.reconcileTimedOutPayments();

        // Assert attempt remains TIMEOUT
        PaymentAttempt reconciledAttempt =
                paymentAttemptRepository.findById(timeoutResponse.getId())
                        .orElseThrow();

        assertEquals(
                PaymentAttemptStatus.TIMEOUT,
                reconciledAttempt.getStatus()
        );

        assertNull(reconciledAttempt.getGatewayReference());

        // Assert parent payment remains PROCESSING
        Payment reconciledPayment =
                paymentRepository.findById(payment.getId())
                        .orElseThrow();

        assertEquals(
                PaymentStatus.PROCESSING,
                reconciledPayment.getStatus()
        );
    }


    @Test
    void shouldContinueReconcilingOtherAttemptsWhenOneGatewayInquiryFails() {

        // Arrange: create first timed-out attempt.
        PaymentAttemptResponse firstTimeoutResponse =
                createTimedOutAttempt();

        // Arrange: create another payment and timed-out attempt.
        secondPayment = createSecondPayment();

        authenticateUser(customer);

        PaymentAttemptResponse secondTimeoutResponse =
                paymentAttemptService.createPaymentAttempt(secondPayment.getId());

        assertEquals(
                PaymentAttemptStatus.TIMEOUT,
                secondTimeoutResponse.getStatus()
        );

        // First gateway inquiry fails.
        // Second gateway inquiry confirms SUCCESS.
        doAnswer(invocation -> {

            GatewayStatusRequest request = invocation.getArgument(0);

            if (request.getPaymentReference().equals(payment.getPaymentReference())) {
                throw new GatewayException(
                        "Gateway status inquiry failed"
                );
            }

            return GatewayStatusResponse.builder()
                    .status(GatewayTransactionStatus.SUCCESS)
                    .gatewayReference("MOCK-SUCCESS-" + UUID.randomUUID())
                    .build();

        }).when(mockPaymentGateway)
                .checkPaymentStatus(any(GatewayStatusRequest.class));

        // Act: reconcile all timed-out attempts.
        paymentReconciliationService.reconcileTimedOutPayments();

        // Assert: first attempt remains TIMEOUT.
        PaymentAttempt firstAttempt =
                paymentAttemptRepository.findById(firstTimeoutResponse.getId())
                        .orElseThrow();

        assertEquals(
                PaymentAttemptStatus.TIMEOUT,
                firstAttempt.getStatus()
        );

        Payment firstReconciledPayment =
                paymentRepository.findById(payment.getId())
                        .orElseThrow();

        assertEquals(
                PaymentStatus.PROCESSING,
                firstReconciledPayment.getStatus()
        );

        // Assert: second attempt is successfully reconciled.
        PaymentAttempt secondAttempt =
                paymentAttemptRepository.findById(secondTimeoutResponse.getId())
                        .orElseThrow();

        assertEquals(
                PaymentAttemptStatus.SUCCEEDED,
                secondAttempt.getStatus()
        );

        assertNotNull(secondAttempt.getGatewayReference());
        assertNotNull(secondAttempt.getCompletedAt());

        Payment secondReconciledPayment =
                paymentRepository.findById(secondPayment.getId())
                        .orElseThrow();

        assertEquals(
                PaymentStatus.SUCCEEDED,
                secondReconciledPayment.getStatus()
        );
    }

}
