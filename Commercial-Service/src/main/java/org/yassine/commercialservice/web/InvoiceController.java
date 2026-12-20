package org.yassine.commercialservice.web;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.yassine.commercialservice.services.InvoiceService;
import org.yassine.commercialservice.web.dto.InvoiceResponse;

import java.util.List;

@RestController
@RequestMapping("/api/invoices")
public class InvoiceController {

    private final InvoiceService invoiceService;

    public InvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('PERM_INVOICE_READ_ALL', 'PERM_INVOICE_READ_OWN')")
    public List<InvoiceResponse> findAll(@AuthenticationPrincipal Jwt jwt) {
        return invoiceService.findAll(JwtAccess.clientIdFor(jwt));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('PERM_INVOICE_READ_ALL', 'PERM_INVOICE_READ_OWN')")
    public InvoiceResponse findById(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return invoiceService.findById(id, JwtAccess.clientIdFor(jwt));
    }

    @GetMapping("/by-payment/{paymentId}")
    @PreAuthorize("hasAnyAuthority('PERM_INVOICE_READ_ALL', 'PERM_INVOICE_READ_OWN')")
    public InvoiceResponse findByPaymentId(
            @PathVariable Long paymentId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return invoiceService.findByPaymentId(paymentId, JwtAccess.clientIdFor(jwt));
    }
}
