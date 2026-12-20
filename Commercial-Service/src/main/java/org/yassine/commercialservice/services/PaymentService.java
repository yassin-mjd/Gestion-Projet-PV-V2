package org.yassine.commercialservice.services;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;
import org.yassine.commercialservice.entities.Payment;
import org.yassine.commercialservice.entities.PaymentTerm;
import org.yassine.commercialservice.enums.PaymentStatus;
import org.yassine.commercialservice.enums.PaymentTermStatus;
import org.yassine.commercialservice.enums.PaymentMethod;
import org.yassine.commercialservice.enums.QuoteStatus;
import org.yassine.commercialservice.repositories.PaymentRepository;
import org.yassine.commercialservice.repositories.PaymentTermRepository;
import org.yassine.commercialservice.web.dto.PaymentResponse;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
@Validated
@Transactional
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentTermRepository termRepository;
    private final InvoiceService invoiceService;

    public PaymentService(
            PaymentRepository paymentRepository,
            PaymentTermRepository termRepository,
            InvoiceService invoiceService
    ) {
        this.paymentRepository = paymentRepository;
        this.termRepository = termRepository;
        this.invoiceService = invoiceService;
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> findByTermId(
            @NotNull @Positive Long termId,
            Long clientId
    ) {
        PaymentTerm term = getTerm(termId);
        verifyClientOwnership(term, clientId);

        return paymentRepository.findAllByPaymentTerm_IdOrderByIdAsc(termId)
                .stream()
                .map(PaymentResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public PaymentResponse findById(
            @NotNull @Positive Long paymentId,
            Long clientId
    ) {
        Payment payment = getPayment(paymentId);
        verifyClientOwnership(payment.getPaymentTerm(), clientId);
        return PaymentResponse.from(payment);
    }

    public PaymentResponse createPayment(
            @NotNull @Positive Long termId,
            @NotNull @Positive @Digits(integer = 10, fraction = 2)
            BigDecimal amount,
            @NotNull PaymentMethod method,
            String transactionReference,
            Long clientId
    ) {
        PaymentTerm term = getTerm(termId);
        verifyClientOwnership(term, clientId);

        if (term.getQuote().getStatus() != QuoteStatus.ACCEPTED) {
            throw badRequest("Le devis doit être accepté avant un paiement.");
        }

        if (term.getStatus() == PaymentTermStatus.PAID
                || term.getStatus() == PaymentTermStatus.CANCELLED) {
            throw badRequest("Cette échéance n'accepte plus de paiement.");
        }

        BigDecimal reserved = paymentRepository
                .findAllByPaymentTerm_IdOrderByIdAsc(termId)
                .stream()
                .filter(payment -> payment.getStatus() == PaymentStatus.PENDING
                        || payment.getStatus() == PaymentStatus.CONFIRMED)
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (reserved.add(amount).compareTo(term.getAmount()) > 0) {
            throw badRequest("Le montant dépasse le solde de l'échéance.");
        }

        String reference = transactionReference == null
                ? null
                : transactionReference.trim();
        if (reference != null
                && !reference.isEmpty()
                && paymentRepository.existsByTransactionReference(reference)) {
            throw badRequest("Cette référence de transaction existe déjà.");
        }

        Payment payment = new Payment();
        payment.setPaymentTerm(term);
        payment.setAmount(amount);
        payment.setMethod(method);
        payment.setTransactionReference(
                reference == null || reference.isEmpty() ? null : reference
        );
        payment.setStatus(PaymentStatus.PENDING);

        return PaymentResponse.from(paymentRepository.save(payment));
    }

    public PaymentResponse confirmPayment(Long paymentId, String transactionReference) {
        Payment payment = getPaymentForUpdate(paymentId);

        if (payment.getStatus() == PaymentStatus.CONFIRMED) {
            invoiceService.issueForPayment(payment);
            return PaymentResponse.from(payment);
        }
        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw badRequest("Seul un paiement en attente peut être confirmé.");
        }

        if (transactionReference != null && !transactionReference.isBlank()) {
            String reference = transactionReference.trim();
            if (!reference.equals(payment.getTransactionReference())
                    && paymentRepository.existsByTransactionReference(reference)) {
                throw badRequest("Cette référence de transaction existe déjà.");
            }
            payment.setTransactionReference(reference);
        }

        payment.setStatus(PaymentStatus.CONFIRMED);
        payment.setPaidAt(LocalDateTime.now());
        paymentRepository.save(payment);
        invoiceService.issueForPayment(payment);

        PaymentTerm term = payment.getPaymentTerm();
        BigDecimal paid = paymentRepository
                .findAllByPaymentTerm_IdOrderByIdAsc(term.getId())
                .stream()
                .filter(p -> p.getStatus() == PaymentStatus.CONFIRMED)
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        term.setStatus(paid.compareTo(term.getAmount()) >= 0
                ? PaymentTermStatus.PAID
                : PaymentTermStatus.PARTIALLY_PAID);

        termRepository.save(term);
        return PaymentResponse.from(payment);
    }

    public PaymentResponse failPayment(Long paymentId) {
        Payment payment = getPaymentForUpdate(paymentId);

        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw badRequest("Seul un paiement en attente peut échouer.");
        }

        payment.setStatus(PaymentStatus.FAILED);
        return PaymentResponse.from(paymentRepository.save(payment));
    }

    private PaymentTerm getTerm(Long id) {
        return termRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Échéance introuvable."
                ));
    }

    private Payment getPayment(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Paiement introuvable."
                ));
    }

    private Payment getPaymentForUpdate(Long id) {
        return paymentRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Paiement introuvable."
                ));
    }

    private void verifyClientOwnership(PaymentTerm term, Long clientId) {
        if (clientId != null && !Objects.equals(
                term.getQuote().getClientId(),
                clientId
        )) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Vous ne pouvez pas accéder à ce paiement."
            );
        }
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
