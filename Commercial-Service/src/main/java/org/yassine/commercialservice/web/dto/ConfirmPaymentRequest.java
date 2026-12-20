package org.yassine.commercialservice.web.dto;

import jakarta.validation.constraints.Size;

public record ConfirmPaymentRequest(
        @Size(max = 100) String transactionReference
) {
}
