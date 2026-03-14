package com.banking.statement.service;

import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.*;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import java.time.Duration;

@Service
@RequiredArgsConstructor
@Slf4j
public class StatementPdfService {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;

    @Value("${aws.s3.bucket-name}")
    private String bucketName;

    public String generateAndUploadStatement(StatementRequest request) {
        try {
            byte[] pdfBytes = generatePdf(request);
            String s3Key = uploadToS3(pdfBytes, request.getUserId(), request.getAccountId(), request.getMonth());
            String downloadUrl = generatePresignedUrl(s3Key);
            log.info("Statement generated for account {} month {}", request.getAccountId(), request.getMonth());
            return downloadUrl;
        } catch (Exception e) {
            log.error("Failed to generate statement: {}", e.getMessage(), e);
            throw new RuntimeException("Statement generation failed: " + e.getMessage());
        }
    }

    private byte[] generatePdf(StatementRequest request) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PdfWriter writer = new PdfWriter(baos);
        PdfDocument pdf = new PdfDocument(writer);
        Document document = new Document(pdf, PageSize.A4);
        document.setMargins(40, 40, 40, 40);

        // Bank Header
        Paragraph header = new Paragraph("BANKING MICROSERVICES BANK")
                .setFontSize(20).setBold()
                .setTextAlignment(TextAlignment.CENTER)
                .setFontColor(ColorConstants.DARK_GRAY);
        document.add(header);

        Paragraph subHeader = new Paragraph("Account Statement")
                .setFontSize(14).setTextAlignment(TextAlignment.CENTER)
                .setFontColor(ColorConstants.GRAY);
        document.add(subHeader);
        document.add(new Paragraph("\n"));

        // Account Details Table
        Table infoTable = new Table(UnitValue.createPercentArray(new float[]{40, 60})).useAllAvailableWidth();
        addInfoRow(infoTable, "Account Holder:", request.getAccountHolderName());
        addInfoRow(infoTable, "Account Number:", request.getAccountNumber());
        addInfoRow(infoTable, "Account Type:", request.getAccountType());
        addInfoRow(infoTable, "Statement Period:", request.getMonth().format(DateTimeFormatter.ofPattern("MMMM yyyy")));
        addInfoRow(infoTable, "Generated On:", LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm")));
        document.add(infoTable);
        document.add(new Paragraph("\n"));

        // Opening/Closing Balance
        Table balTable = new Table(UnitValue.createPercentArray(new float[]{50, 50})).useAllAvailableWidth();
        Cell openCell = new Cell().add(new Paragraph("Opening Balance\n" + formatAmount(request.getOpeningBalance()))
                .setFontSize(12)).setBackgroundColor(ColorConstants.LIGHT_GRAY);
        Cell closeCell = new Cell().add(new Paragraph("Closing Balance\n" + formatAmount(request.getClosingBalance()))
                .setFontSize(12)).setBackgroundColor(ColorConstants.LIGHT_GRAY);
        balTable.addCell(openCell);
        balTable.addCell(closeCell);
        document.add(balTable);
        document.add(new Paragraph("\n"));

        // Transactions Table
        Paragraph txnHeader = new Paragraph("Transaction Details")
                .setFontSize(13).setBold();
        document.add(txnHeader);

        Table txnTable = new Table(UnitValue.createPercentArray(new float[]{15, 30, 20, 15, 20})).useAllAvailableWidth();
        String[] headers = {"Date", "Description", "Ref. No.", "Type", "Amount"};
        for (String h : headers) {
            txnTable.addHeaderCell(new Cell().add(new Paragraph(h).setBold().setFontSize(10))
                    .setBackgroundColor(ColorConstants.DARK_GRAY)
                    .setFontColor(ColorConstants.WHITE));
        }

        for (StatementRequest.TransactionEntry txn : request.getTransactions()) {
            txnTable.addCell(new Cell().add(new Paragraph(txn.getDate().format(DateTimeFormatter.ofPattern("dd/MM"))).setFontSize(9)));
            txnTable.addCell(new Cell().add(new Paragraph(txn.getDescription()).setFontSize(9)));
            txnTable.addCell(new Cell().add(new Paragraph(txn.getReferenceNo()).setFontSize(9)));
            txnTable.addCell(new Cell().add(new Paragraph(txn.getType()).setFontSize(9))
                    .setFontColor(txn.getType().equals("CREDIT") ? ColorConstants.GREEN : ColorConstants.RED));
            txnTable.addCell(new Cell().add(new Paragraph(formatAmount(txn.getAmount())).setFontSize(9)));
        }
        document.add(txnTable);

        // Footer
        document.add(new Paragraph("\n\nThis is a computer generated statement. No signature required.")
                .setFontSize(8).setFontColor(ColorConstants.GRAY).setTextAlignment(TextAlignment.CENTER));

        document.close();
        return baos.toByteArray();
    }

    private void addInfoRow(Table table, String label, String value) {
        table.addCell(new Cell().add(new Paragraph(label).setBold().setFontSize(10)));
        table.addCell(new Cell().add(new Paragraph(value).setFontSize(10)));
    }

    private String formatAmount(java.math.BigDecimal amount) {
        return "₹ " + String.format("%,.2f", amount);
    }

    private String uploadToS3(byte[] pdfBytes, UUID userId, UUID accountId, LocalDate month) {
        String key = String.format("statements/%s/%s/%s-statement.pdf",
                userId, accountId, month.format(DateTimeFormatter.ofPattern("yyyy-MM")));

        s3Client.putObject(
                PutObjectRequest.builder()
                        .bucket(bucketName)
                        .key(key)
                        .contentType("application/pdf")
                        .contentDisposition("attachment; filename=statement.pdf")
                        .build(),
                RequestBody.fromBytes(pdfBytes)
        );
        return key;
    }

    private String generatePresignedUrl(String key) {
        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofHours(24))
                .getObjectRequest(r -> r.bucket(bucketName).key(key))
                .build();
        return s3Presigner.presignGetObject(presignRequest).url().toString();
    }

    /** Refresh a pre-signed URL for an already-uploaded statement */
    public String refreshPresignedUrl(String s3Key) {
        return generatePresignedUrl(s3Key);
    }

    // Inner DTO for PDF generation
    @lombok.Data @lombok.Builder
    public static class StatementRequest {
        private UUID userId;
        private UUID accountId;
        private String accountHolderName;
        private String accountNumber;
        private String accountType;
        private LocalDate month;
        private java.math.BigDecimal openingBalance;
        private java.math.BigDecimal closingBalance;
        private List<TransactionEntry> transactions;

        @lombok.Data @lombok.Builder
        public static class TransactionEntry {
            private LocalDate date;
            private String description;
            private String referenceNo;
            private String type;
            private java.math.BigDecimal amount;
        }
    }
}
