package org.yassine.commercialservice.web;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.yassine.commercialservice.services.PaymentService;
import org.yassine.commercialservice.web.dto.CreatePaymentRequest;
import org.yassine.commercialservice.web.dto.PaymentResponse;

import java.util.List;

@RestController
@RequestMapping("/api/payment-terms/{termId}/payments")
public class PaymentTermPaymentController {

    private final PaymentService paymentService;

    public PaymentTermPaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('PERM_PAYMENT_READ_ALL', 'PERM_PAYMENT_READ_OWN')")
    public List<PaymentResponse> findByTermId(
            @PathVariable Long termId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return paymentService.findByTermId(termId, JwtAccess.clientIdFor(jwt));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('PERM_PAYMENT_CREATE', 'PERM_PAYMENT_READ_ALL')")
    public PaymentResponse create(
            @PathVariable Long termId,
            @Valid @RequestBody CreatePaymentRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return paymentService.createPayment(
                termId,
                command.amount(),
                command.method(),
                command.transactionReference(),
                JwtAccess.clientIdFor(jwt)
        );
    }
}
