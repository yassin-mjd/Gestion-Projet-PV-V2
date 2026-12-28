package org.yassine.commercialservice.web.dto;

import jakarta.validation.constraints.NotNull;
import org.yassine.commercialservice.enums.QuoteStatus;

public record ChangeQuoteStatusRequest(
        @NotNull QuoteStatus status
) {
}
