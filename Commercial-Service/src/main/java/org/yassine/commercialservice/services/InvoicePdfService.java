package org.yassine.commercialservice.services;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;
import org.yassine.commercialservice.web.dto.InvoiceResponse;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;

@Service
public class InvoicePdfService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public byte[] render(InvoiceResponse invoice) {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            document.addPage(page);
            try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                writeLine(content, new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 20,
                        "INVOICE", 50, 745);
                writeLine(content, new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 12,
                        invoice.invoiceNumber(), 50, 710);
                writeLine(content, new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11,
                        "Issued: " + DATE_FORMAT.format(invoice.issuedAt()), 50, 680);
                writeLine(content, new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11,
                        "Paid: " + DATE_FORMAT.format(invoice.paidAt()), 50, 660);
                writeLine(content, new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11,
                        "Client ID: " + invoice.clientId(), 50, 620);
                writeLine(content, new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11,
                        "Quote ID: " + invoice.quoteId(), 50, 600);
                writeLine(content, new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11,
                        "Payment ID: " + invoice.paymentId(), 50, 580);
                writeLine(content, new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11,
                        "Payment method: " + invoice.paymentMethod(), 50, 560);
                if (invoice.transactionReference() != null && !invoice.transactionReference().isBlank()) {
                    writeLine(content, new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11,
                            "Transaction reference: " + invoice.transactionReference(), 50, 540);
                }
                writeLine(content, new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 14,
                        "Total paid: " + invoice.amount().toPlainString() + " " + invoice.currency(), 50, 490);
            }
            document.save(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("Could not generate invoice PDF.", exception);
        }
    }

    private static void writeLine(PDPageContentStream content, PDType1Font font, int size,
                                  String value, float x, float y) throws IOException {
        content.beginText();
        content.setFont(font, size);
        content.newLineAtOffset(x, y);
        content.showText(toPdfText(value));
        content.endText();
    }

    private static String toPdfText(String value) {
        return value.replaceAll("[^\\x20-\\x7E]", "?");
    }
}
