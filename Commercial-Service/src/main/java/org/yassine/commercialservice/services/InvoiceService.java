package org.yassine.commercialservice.services;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;
import org.yassine.commercialservice.entities.Invoice;
import org.yassine.commercialservice.entities.Payment;
import org.yassine.commercialservice.repositories.InvoiceRepository;
import org.yassine.commercialservice.web.dto.InvoiceResponse;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@Validated
@Transactional
public class InvoiceService {

    private final InvoiceRepository repository;

    public InvoiceService(InvoiceRepository repository) {
        this.repository = repository;
    }

    public InvoiceResponse issueForPayment(@NotNull Payment payment) {
        return InvoiceResponse.from(repository.findByPayment_Id(payment.getId())
                .orElseGet(() -> {
                    Invoice invoice = new Invoice();
                    invoice.setInvoiceNumber("INV-" + UUID.randomUUID()
                            .toString().replace("-", "").substring(0, 16).toUpperCase(Locale.ROOT));
                    invoice.setPayment(payment);
                    invoice.setQuoteId(payment.getPaymentTerm().getQuote().getId());
                    invoice.setClientId(payment.getPaymentTerm().getQuote().getClientId());
                    invoice.setAmount(payment.getAmount());
                    invoice.setCurrency(payment.getPaymentTerm().getQuote().getCurrency());
                    invoice.setPaymentMethod(payment.getMethod());
                    invoice.setTransactionReference(payment.getTransactionReference());
                    invoice.setPaidAt(payment.getPaidAt());
                    invoice.setIssuedAt(LocalDateTime.now());
                    return repository.save(invoice);
                }));
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> findAll(Long clientId) {
        List<Invoice> invoices = clientId == null
                ? repository.findAllByOrderByIssuedAtDesc()
                : repository.findAllByClientIdOrderByIssuedAtDesc(clientId);
        return invoices.stream().map(InvoiceResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public InvoiceResponse findById(@NotNull @Positive Long id, Long clientId) {
        Invoice invoice = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Facture introuvable."
                ));
        requireOwnership(invoice, clientId);
        return InvoiceResponse.from(invoice);
    }

    @Transactional(readOnly = true)
    public InvoiceResponse findByPaymentId(@NotNull @Positive Long paymentId, Long clientId) {
        Invoice invoice = repository.findByPayment_Id(paymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Aucune facture n'est disponible pour ce paiement."
                ));
        requireOwnership(invoice, clientId);
        return InvoiceResponse.from(invoice);
    }

    private void requireOwnership(Invoice invoice, Long clientId) {
        if (clientId != null && !clientId.equals(invoice.getClientId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Vous ne pouvez pas accéder à cette facture."
            );
        }
    }
}
