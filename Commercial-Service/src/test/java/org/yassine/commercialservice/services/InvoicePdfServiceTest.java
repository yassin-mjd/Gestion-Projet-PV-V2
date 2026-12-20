package org.yassine.commercialservice.services;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.yassine.commercialservice.enums.PaymentMethod;
import org.yassine.commercialservice.web.dto.InvoiceResponse;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class InvoicePdfServiceTest {

    private final InvoicePdfService service = new InvoicePdfService();

    @Test
    void rendersInvoicePdfWithPaymentSnapshot() throws Exception {
        InvoiceResponse invoice = new InvoiceResponse(
                7L,
                "INV-1234567890ABCDEF",
                31L,
                19L,
                42L,
                new BigDecimal("1250.00"),
                "MAD",
                PaymentMethod.BANK_TRANSFER,
                "TX-REF-9",
                LocalDateTime.of(2026, 6, 2, 10, 15),
                LocalDateTime.of(2026, 6, 2, 10, 20)
        );

        byte[] pdf = service.render(invoice);

        assertThat(pdf).startsWith("%PDF".getBytes());
        try (var document = Loader.loadPDF(pdf)) {
            String text = new PDFTextStripper().getText(document);
            assertThat(text)
                    .contains("INV-1234567890ABCDEF")
                    .contains("Client ID: 42")
                    .contains("Payment ID: 31")
                    .contains("1250.00 MAD")
                    .contains("TX-REF-9");
        }
    }
}
