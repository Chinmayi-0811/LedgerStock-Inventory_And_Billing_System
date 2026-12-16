package com.chinmayi.inventory.service;

import com.chinmayi.inventory.config.ShopProperties;
import com.chinmayi.inventory.model.Invoice;
import com.chinmayi.inventory.model.InvoiceItem;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;

/**
 * Generates clean A4 PDF tax/sales invoices using OpenPDF.
 */
@Service
public class PdfInvoiceService {

    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final Color SLATE_DARK = new Color(15, 23, 42);
    private static final Color SLATE_MUTED = new Color(100, 116, 139);
    private static final Color BORDER_LIGHT = new Color(226, 232, 240);
    private static final Color HEADER_BG = new Color(241, 245, 249);

    private final ShopProperties shopProperties;

    public PdfInvoiceService(ShopProperties shopProperties) {
        this.shopProperties = shopProperties;
    }

    public byte[] generateInvoicePdf(Invoice invoice) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 40, 40, 40, 40);

        try {
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, SLATE_DARK);
            Font headingFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, SLATE_DARK);
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, SLATE_MUTED);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 10, SLATE_DARK);
            Font mutedFont = FontFactory.getFont(FontFactory.HELVETICA, 9, SLATE_MUTED);
            Font totalFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, SLATE_DARK);

            // Shop header + Invoice title row
            PdfPTable headerTable = new PdfPTable(2);
            headerTable.setWidthPercentage(100);
            headerTable.setWidths(new float[]{60f, 40f});

            PdfPCell shopCell = new PdfPCell();
            shopCell.setBorder(Rectangle.NO_BORDER);
            shopCell.addElement(new Paragraph(shopProperties.getName(), titleFont));
            shopCell.addElement(new Paragraph(shopProperties.getAddress(), mutedFont));
            shopCell.addElement(new Paragraph("Tel: " + shopProperties.getPhone(), mutedFont));
            headerTable.addCell(shopCell);

            PdfPCell metaCell = new PdfPCell();
            metaCell.setBorder(Rectangle.NO_BORDER);
            metaCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            Paragraph invTitle = new Paragraph("INVOICE", headingFont);
            invTitle.setAlignment(Element.ALIGN_RIGHT);
            metaCell.addElement(invTitle);

            Paragraph invNo = new Paragraph(invoice.getInvoiceNumber(), bodyFont);
            invNo.setAlignment(Element.ALIGN_RIGHT);
            metaCell.addElement(invNo);

            Paragraph invDate = new Paragraph(
                    invoice.getCreatedAt() != null ? invoice.getCreatedAt().format(DATE_TIME_FMT) : "",
                    mutedFont
            );
            invDate.setAlignment(Element.ALIGN_RIGHT);
            metaCell.addElement(invDate);
            headerTable.addCell(metaCell);

            document.add(headerTable);
            document.add(Chunk.NEWLINE);

            // Customer & cashier info
            PdfPTable infoTable = new PdfPTable(2);
            infoTable.setWidthPercentage(100);
            infoTable.setWidths(new float[]{50f, 50f});

            PdfPCell billToCell = new PdfPCell();
            billToCell.setBorder(Rectangle.TOP | Rectangle.BOTTOM);
            billToCell.setBorderColor(BORDER_LIGHT);
            billToCell.setPaddingTop(8);
            billToCell.setPaddingBottom(8);
            billToCell.addElement(new Paragraph("BILL TO", labelFont));
            billToCell.addElement(new Paragraph(invoice.getCustomerName(), bodyFont));
            infoTable.addCell(billToCell);

            PdfPCell cashierCell = new PdfPCell();
            cashierCell.setBorder(Rectangle.TOP | Rectangle.BOTTOM);
            cashierCell.setBorderColor(BORDER_LIGHT);
            cashierCell.setPaddingTop(8);
            cashierCell.setPaddingBottom(8);
            Paragraph issuedByLabel = new Paragraph("ISSUED BY", labelFont);
            issuedByLabel.setAlignment(Element.ALIGN_RIGHT);
            cashierCell.addElement(issuedByLabel);
            Paragraph issuedByVal = new Paragraph(invoice.getCreatedByUsername(), bodyFont);
            issuedByVal.setAlignment(Element.ALIGN_RIGHT);
            cashierCell.addElement(issuedByVal);
            infoTable.addCell(cashierCell);

            document.add(infoTable);
            document.add(Chunk.NEWLINE);

            // Line items table
            PdfPTable itemTable = new PdfPTable(5);
            itemTable.setWidthPercentage(100);
            itemTable.setWidths(new float[]{16f, 38f, 12f, 17f, 17f});

            addHeaderCell(itemTable, "SKU", Element.ALIGN_LEFT, labelFont);
            addHeaderCell(itemTable, "Item", Element.ALIGN_LEFT, labelFont);
            addHeaderCell(itemTable, "Qty", Element.ALIGN_RIGHT, labelFont);
            addHeaderCell(itemTable, "Unit Price", Element.ALIGN_RIGHT, labelFont);
            addHeaderCell(itemTable, "Total", Element.ALIGN_RIGHT, labelFont);

            for (InvoiceItem item : invoice.getItems()) {
                addBodyCell(itemTable, item.getProductSkuSnapshot(), Element.ALIGN_LEFT, bodyFont);
                addBodyCell(itemTable, item.getProductNameSnapshot(), Element.ALIGN_LEFT, bodyFont);
                addBodyCell(itemTable, String.valueOf(item.getQuantity()), Element.ALIGN_RIGHT, bodyFont);
                addBodyCell(itemTable, formatMoney(item.getUnitPriceSnapshot()), Element.ALIGN_RIGHT, bodyFont);
                addBodyCell(itemTable, formatMoney(item.getLineTotal()), Element.ALIGN_RIGHT, bodyFont);
            }

            document.add(itemTable);
            document.add(Chunk.NEWLINE);

            // Totals summary table (right-aligned)
            PdfPTable totalsTable = new PdfPTable(2);
            totalsTable.setWidthPercentage(45);
            totalsTable.setHorizontalAlignment(Element.ALIGN_RIGHT);
            totalsTable.setWidths(new float[]{55f, 45f});

            addSummaryRow(totalsTable, "Subtotal", formatMoney(invoice.getSubtotal()), bodyFont, false);
            addSummaryRow(
                    totalsTable,
                    "Discount (" + invoice.getDiscountPercent().stripTrailingZeros().toPlainString() + "%)",
                    "-" + formatMoney(invoice.getDiscountAmount()),
                    bodyFont,
                    false
            );
            addSummaryRow(
                    totalsTable,
                    "Tax (" + invoice.getTaxPercent().stripTrailingZeros().toPlainString() + "%)",
                    formatMoney(invoice.getTaxAmount()),
                    bodyFont,
                    false
            );
            addSummaryRow(totalsTable, "Grand Total", formatMoney(invoice.getTotalAmount()), totalFont, true);

            document.add(totalsTable);
            document.add(Chunk.NEWLINE);
            document.add(Chunk.NEWLINE);

            Paragraph footer = new Paragraph("Thank you for your business.", mutedFont);
            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);

            document.close();
            return out.toByteArray();
        } catch (DocumentException ex) {
            throw new IllegalStateException("Failed to generate invoice PDF", ex);
        }
    }

    private void addHeaderCell(PdfPTable table, String text, int align, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(HEADER_BG);
        cell.setBorderColor(BORDER_LIGHT);
        cell.setBorderWidth(0.5f);
        cell.setPadding(7);
        cell.setHorizontalAlignment(align);
        table.addCell(cell);
    }

    private void addBodyCell(PdfPTable table, String text, int align, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderColor(BORDER_LIGHT);
        cell.setBorderWidth(0.5f);
        cell.setPadding(7);
        cell.setHorizontalAlignment(align);
        table.addCell(cell);
    }

    private void addSummaryRow(PdfPTable table, String label, String value, Font font, boolean highlightTop) {
        PdfPCell labelCell = new PdfPCell(new Phrase(label, font));
        labelCell.setBorder(highlightTop ? Rectangle.TOP : Rectangle.NO_BORDER);
        labelCell.setBorderColor(SLATE_DARK);
        labelCell.setPaddingTop(highlightTop ? 7 : 4);
        labelCell.setPaddingBottom(4);
        labelCell.setHorizontalAlignment(Element.ALIGN_LEFT);

        PdfPCell valueCell = new PdfPCell(new Phrase(value, font));
        valueCell.setBorder(highlightTop ? Rectangle.TOP : Rectangle.NO_BORDER);
        valueCell.setBorderColor(SLATE_DARK);
        valueCell.setPaddingTop(highlightTop ? 7 : 4);
        valueCell.setPaddingBottom(4);
        valueCell.setHorizontalAlignment(Element.ALIGN_RIGHT);

        table.addCell(labelCell);
        table.addCell(valueCell);
    }

    private String formatMoney(BigDecimal amount) {
        BigDecimal safe = amount != null ? amount : BigDecimal.ZERO;
        return "Rs. " + safe.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
    }
}
