package org.yassine.commercialservice.web;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.yassine.commercialservice.services.PaymentService;
import org.yassine.commercialservice.web.dto.ConfirmPaymentRequest;
import org.yassine.commercialservice.web.dto.PaymentResponse;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('PERM_PAYMENT_READ_ALL', 'PERM_PAYMENT_READ_OWN')")
    public PaymentResponse findById(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return paymentService.findById(id, JwtAccess.clientIdFor(jwt));
    }

    @PatchMapping("/{id}/confirm")
    @PreAuthorize("hasAuthority('PERM_PAYMENT_CONFIRM')")
    public PaymentResponse confirm(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) ConfirmPaymentRequest command
    ) {
        String transactionReference = command == null
                ? null
                : command.transactionReference();
        return paymentService.confirmPayment(id, transactionReference);
    }

    @PatchMapping("/{id}/fail")
    @PreAuthorize("hasAuthority('PERM_PAYMENT_CONFIRM')")
    public PaymentResponse fail(@PathVariable Long id) {
        return paymentService.failPayment(id);
    }
}
