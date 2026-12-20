package org.yassine.commercialservice.web;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.yassine.commercialservice.enums.QuoteStatus;
import org.yassine.commercialservice.enums.QuoteType;
import org.yassine.commercialservice.integration.RequestDetails;
import org.yassine.commercialservice.integration.RequestServiceClient;
import org.yassine.commercialservice.services.QuoteService;
import org.yassine.commercialservice.web.dto.ChangeQuoteStatusRequest;
import org.yassine.commercialservice.web.dto.CreateQuoteRequest;
import org.yassine.commercialservice.web.dto.QuoteResponse;

import java.util.List;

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
    @PreAuthorize("hasAuthority('PERM_QUOTE_CREATE')")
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

        if (request.assignedProjectManagerId() != null
                && !JwtAccess.isAdmin(jwt)
                && !request.assignedProjectManagerId().equals(JwtAccess.userId(jwt))) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Cette demande est assignée à un autre chef de projet."
            );
        }

        if (!"TECHNICAL_STUDY_COMPLETED".equals(request.status())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Le devis ne peut être créé qu'après la fin de l'étude technique."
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

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('PERM_QUOTE_READ_ALL', 'PERM_QUOTE_READ_OWN', 'PERM_QUOTE_MANAGE')")
    public QuoteResponse findById(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        QuoteResponse quote = quoteService.findById(id);
        JwtAccess.requireClientOwnership(quote.clientId(), jwt);
        return quote;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('PERM_QUOTE_READ_ALL', 'PERM_QUOTE_READ_OWN', 'PERM_QUOTE_MANAGE')")
    public List<QuoteResponse> findByClientId(
            @RequestParam Long clientId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        JwtAccess.requireClientOwnership(clientId, jwt);
        return quoteService.findByClientId(clientId);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyAuthority('PERM_QUOTE_MANAGE', 'PERM_QUOTE_RESPOND')")
    public QuoteResponse changeStatus(
            @PathVariable Long id,
            @Valid @RequestBody ChangeQuoteStatusRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        if (!JwtAccess.isStaff(jwt)) {
            QuoteResponse quote = quoteService.findById(id);
            JwtAccess.requireClientOwnership(quote.clientId(), jwt);
            if (command.status() != QuoteStatus.ACCEPTED
                    && command.status() != QuoteStatus.REJECTED
                    && command.status() != QuoteStatus.CANCELLED) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Le client peut seulement accepter, refuser ou annuler un devis."
                );
            }
        }
        return quoteService.changeStatus(id, command.status());
    }
}
