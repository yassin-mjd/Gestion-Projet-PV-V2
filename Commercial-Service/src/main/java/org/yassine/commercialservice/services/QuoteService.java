package org.yassine.commercialservice.services;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;
import org.yassine.commercialservice.entities.PaymentTerm;
import org.yassine.commercialservice.entities.Quote;
import org.yassine.commercialservice.entities.QuoteLine;
import org.yassine.commercialservice.enums.PaymentTrigger;
import org.yassine.commercialservice.enums.QuoteStatus;
import org.yassine.commercialservice.enums.QuoteType;
import org.yassine.commercialservice.repositories.QuoteRepository;
import org.yassine.commercialservice.web.dto.CreatePaymentTermRequest;
import org.yassine.commercialservice.web.dto.CreateQuoteRequest;
import org.yassine.commercialservice.web.dto.QuoteResponse;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@Validated
@Transactional
public class QuoteService {

    private final QuoteRepository repository;

    public QuoteService(QuoteRepository repository) {
        this.repository = repository;
    }

    public QuoteResponse create(
            @NotNull @Positive Long requestId,
            @NotNull @Positive Long clientId,
            @NotNull QuoteType quoteType,
            @NotNull @Valid CreateQuoteRequest command
    ) {
        Quote quote = new Quote();
        quote.setRequestId(requestId);
        quote.setClientId(clientId);
        quote.setQuoteType(quoteType);
        quote.setQuoteNumber("DV-" + UUID.randomUUID());
        quote.setCurrency(command.currency().trim().toUpperCase(Locale.ROOT));
        quote.setValidUntil(command.validUntil());
        quote.setStatus(QuoteStatus.DRAFT);

        BigDecimal total = BigDecimal.ZERO;

        for (var item : command.lines()) {
            QuoteLine line = new QuoteLine();
            line.setDescription(item.description().trim());
            line.setQuantity(item.quantity());
            line.setUnitPrice(item.unitPrice());
            quote.addLine(line);

            BigDecimal lineTotal = item.quantity()
                    .multiply(item.unitPrice())
                    .setScale(2, RoundingMode.HALF_UP);

            total = total.add(lineTotal);
        }

        quote.setTotalAmount(total);

        if (quoteType == QuoteType.MAINTENANCE) {
            addMaintenanceTerms(quote, command.maintenancePaymentTerms());
        } else if (command.maintenancePaymentTerms() != null
                && !command.maintenancePaymentTerms().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Les échéances personnalisées sont réservées à la maintenance."
            );
        }

        return QuoteResponse.from(repository.save(quote));
    }

    @Transactional(readOnly = true)
    public List<QuoteResponse> findByClientId(Long clientId) {
        return repository.findAllByClientIdOrderByCreatedAtDesc(clientId)
                .stream()
                .map(QuoteResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public QuoteResponse findById(Long id) {
        return QuoteResponse.from(getQuote(id));
    }

    public QuoteResponse changeStatus(Long id, QuoteStatus newStatus) {
        Quote quote = getQuote(id);

        boolean allowed = switch (quote.getStatus()) {
            case DRAFT -> newStatus == QuoteStatus.SENT_TO_CLIENT
                    || newStatus == QuoteStatus.CANCELLED;
            case SENT_TO_CLIENT -> newStatus == QuoteStatus.ACCEPTED
                    || newStatus == QuoteStatus.REJECTED
                    || newStatus == QuoteStatus.CANCELLED;
            default -> false;
        };

        if (!allowed) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cette transition de statut n'est pas autorisée."
            );
        }

        if (newStatus == QuoteStatus.ACCEPTED
                && quote.getQuoteType() == QuoteType.INSTALLATION) {
            addInstallationTerms(quote);
        }

        quote.setStatus(newStatus);
        return QuoteResponse.from(repository.save(quote));
    }

    private void addInstallationTerms(Quote quote) {
        BigDecimal total = quote.getTotalAmount();
        BigDecimal advance = total
                .multiply(new BigDecimal("0.20"))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal balance = total.subtract(advance);

        addTerm(
                quote,
                PaymentTrigger.QUOTE_ACCEPTANCE,
                "Avance de 20 % à l'acceptation du devis",
                new BigDecimal("20.00"),
                advance
        );

        addTerm(
                quote,
                PaymentTrigger.PROJECT_COMPLETION,
                "Solde de 80 % après réalisation des travaux",
                new BigDecimal("80.00"),
                balance
        );
    }

    private void addMaintenanceTerms(
            Quote quote,
            List<CreatePaymentTermRequest> terms
    ) {
        if (terms == null || terms.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Une maintenance doit avoir au moins une échéance."
            );
        }

        BigDecimal termsTotal = terms.stream()
                .map(CreatePaymentTermRequest::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (termsTotal.compareTo(quote.getTotalAmount()) != 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La somme des échéances doit correspondre au montant du devis."
            );
        }

        for (CreatePaymentTermRequest input : terms) {
            PaymentTerm term = new PaymentTerm();
            term.setTrigger(PaymentTrigger.CUSTOM);
            term.setDescription(input.description().trim());
            term.setAmount(input.amount().setScale(2, RoundingMode.HALF_UP));
            term.setDueDate(input.dueDate());
            quote.addPaymentTerm(term);
        }
    }

    private void addTerm(
            Quote quote,
            PaymentTrigger trigger,
            String description,
            BigDecimal percentage,
            BigDecimal amount
    ) {
        PaymentTerm term = new PaymentTerm();
        term.setTrigger(trigger);
        term.setDescription(description);
        term.setPercentage(percentage);
        term.setAmount(amount);
        quote.addPaymentTerm(term);
    }

    private Quote getQuote(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Devis introuvable."
                ));
    }
}
