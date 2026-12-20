package org.yassine.commercialservice.web;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.yassine.commercialservice.enums.QuoteType;
import org.yassine.commercialservice.integration.RequestDetails;
import org.yassine.commercialservice.integration.RequestServiceClient;
import org.yassine.commercialservice.services.QuoteService;
import org.yassine.commercialservice.web.dto.CreateQuoteRequest;
import org.yassine.commercialservice.web.dto.QuoteResponse;

@RestController
@RequestMapping("/api/quotes")
public class QuoteController {

    private final QuoteService quoteService;
    private final RequestServiceClient requestServiceClient;

    public QuoteController(
            QuoteService quoteService,
            RequestServiceClient requestServiceClient
    ) {
        this.quoteService = quoteService;
        this.requestServiceClient = requestServiceClient;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER')")
    public QuoteResponse create(
            @Valid @RequestBody CreateQuoteRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        RequestDetails request = requestServiceClient.findById(
                command.requestId(),
                jwt.getTokenValue()
        );

        if (request.id() == null
                || !request.id().equals(command.requestId())
                || request.clientId() == null
                || request.clientId() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Request-Service a retourné des identifiants invalides."
            );
        }

        QuoteType quoteType;
        try {
            quoteType = QuoteType.valueOf(request.requestType());
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Request-Service a retourné un type de demande inconnu."
            );
        }

        return quoteService.create(
                request.id(),
                request.clientId(),
                quoteType,
                command
        );
    }
}
