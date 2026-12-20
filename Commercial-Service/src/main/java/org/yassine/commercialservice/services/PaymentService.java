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
import org.yassine.commercialservice.repositories.PaymentRepository;
import org.yassine.commercialservice.repositories.PaymentTermRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@Validated
@Transactional
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentTermRepository termRepository;

    public PaymentService(
            PaymentRepository paymentRepository,
            PaymentTermRepository termRepository
    ) {
        this.paymentRepository = paymentRepository;
        this.termRepository = termRepository;
    }

    public Payment createPayment(
            @NotNull @Positive Long termId,
            @NotNull @Positive @Digits(integer = 10, fraction = 2)
            BigDecimal amount,
            @NotNull PaymentMethod method,
            String transactionReference
    ) {
        PaymentTerm term = getTerm(termId);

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

        if (transactionReference != null
                && !transactionReference.isBlank()
                && paymentRepository.existsByTransactionReference(transactionReference)) {
            throw badRequest("Cette référence de transaction existe déjà.");
        }

        Payment payment = new Payment();
        payment.setPaymentTerm(term);
        payment.setAmount(amount);
        payment.setMethod(method);
        payment.setTransactionReference(transactionReference);
        payment.setStatus(PaymentStatus.PENDING);

        return paymentRepository.save(payment);
    }

    public Payment confirmPayment(Long paymentId, String transactionReference) {
        Payment payment = getPayment(paymentId);

        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw badRequest("Seul un paiement en attente peut être confirmé.");
        }

        if (transactionReference != null && !transactionReference.isBlank()) {
            payment.setTransactionReference(transactionReference);
        }

        payment.setStatus(PaymentStatus.CONFIRMED);
        payment.setPaidAt(LocalDateTime.now());
        paymentRepository.save(payment);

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
        return payment;
    }

    public Payment failPayment(Long paymentId) {
        Payment payment = getPayment(paymentId);

        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw badRequest("Seul un paiement en attente peut échouer.");
        }

        payment.setStatus(PaymentStatus.FAILED);
        return paymentRepository.save(payment);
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

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}