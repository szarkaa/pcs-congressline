package hu.congressline.pcs.service.pdf;

import org.openpdf.text.Chunk;
import org.openpdf.text.Document;
import org.openpdf.text.DocumentException;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.BaseFont;
import org.openpdf.text.pdf.PdfContentByte;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfPageEventHelper;
import org.openpdf.text.pdf.PdfTemplate;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.util.StringUtils;

import java.awt.Color;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class InvoiceHeaderFooter extends PdfPageEventHelper {

    private static final String DOCUMENT_EXCEPTION = "Document exception";
    private static final String COLON = ": ";
    private static final String DOT_COLON = ".: ";

    private static final Color BRAND_DARK = new Color(0x24, 0x28, 0x2B);
    private static final Color BRAND_ORANGE = new Color(0xF5, 0xA0, 0x00);
    private static final Color BRAND_GRAY = new Color(0x62, 0x69, 0x70);

    private static final float FOOTER_RULE_HEIGHT = 1.5f;
    // Was 8f; decreased by a third per feedback on the gap to the first line of footer text below the rule.
    private static final float FOOTER_RULE_GAP = 16f / 3f;
    private static final float FOOTER_BOTTOM_GAP = 8f;

    protected Font h1;
    protected Font h2;
    protected Font h3;

    protected Font parNormal;
    protected Font parBold;

    protected Font parSmallNormal;
    protected Font parSmallBold;

    protected PdfPCell cell1;
    protected PdfPCell cell2;

    private final Font brandCongressFont;
    private final Font brandLineFont;
    private final Font brandTaglineFont;

    private final BaseFont baseFont;
    private PdfTemplate total;
    private PdfPTable table;

    private final InvoicePdfHeaderFooterTextContext textContext;

    public InvoiceHeaderFooter(@NonNull InvoicePdfHeaderFooterTextContext textContext) {
        this.textContext = textContext;
        this.baseFont = PcsPdfFont.getBaseFont();
        //Font styles of the pdf
        h1 = new Font(baseFont, 18, Font.BOLD);
        h2 = new Font(baseFont, 14, Font.BOLD);
        h3 = new Font(baseFont, 12, Font.BOLD);

        parNormal = new Font(baseFont, 10, Font.NORMAL);
        parBold = new Font(baseFont, 10, Font.BOLD);

        parSmallNormal = new Font(baseFont, 8, Font.NORMAL);
        parSmallBold = new Font(baseFont, 8, Font.BOLD);

        brandCongressFont = new Font(baseFont, 13, Font.BOLD, BRAND_DARK);
        brandLineFont = new Font(baseFont, 13, Font.BOLD, BRAND_ORANGE);
        brandTaglineFont = new Font(baseFont, 7.5f, Font.ITALIC, BRAND_GRAY);
    }

    //This callback function will be called when the document will be opened
    public void onOpenDocument(PdfWriter writer, Document document) {
        total = writer.getDirectContent().createTemplate(100, 100);
        total.setBoundingBox(new Rectangle(-20, -20, 100, 100));
    }

    //This callback function will be called when a new page starts in the pdf
    //This will give us the opportunity, to insert the header as any other content
    @SuppressWarnings({"MissingJavadocMethod", "MethodLength"})
    public void onStartPage(PdfWriter writer, Document document) {
        Paragraph header = new Paragraph();
        header.setAlignment(Element.ALIGN_CENTER);
        header.add(new Paragraph(textContext.getMainTitleLabel(), h1));
        addEmptyLine(header, 1); // enters

        //new table with 2 columns
        table = new PdfPTable(2);
        table.setWidthPercentage(100);
        try {
            table.setWidths(new float[]{2, 1});
        } catch (DocumentException e) {
            log.error(DOCUMENT_EXCEPTION, e);
        }
        table.setSpacingAfter(0);
        table.setSpacingBefore(0);

        Paragraph tempParagraph = new Paragraph();
        tempParagraph.setLeading(11);
        tempParagraph.add(new Chunk(textContext.getCustomerLabel(), parSmallBold));
        tempParagraph.add(Chunk.NEWLINE);

        if (StringUtils.hasText(textContext.getCustomerName1Value())) {
            tempParagraph.add(new Chunk(textContext.getCustomerName1Value(), parSmallBold));
            tempParagraph.add(Chunk.NEWLINE);
        }

        if (StringUtils.hasText(textContext.getCustomerName2Value())) {
            tempParagraph.add(new Chunk(textContext.getCustomerName2Value(), parSmallBold));
            tempParagraph.add(Chunk.NEWLINE);
        }

        if (StringUtils.hasText(textContext.getCustomerName3Value())) {
            tempParagraph.add(new Chunk(textContext.getCustomerName3Value(), parSmallBold));
            tempParagraph.add(Chunk.NEWLINE);
        }

        if (StringUtils.hasText(textContext.getCustomerVatRegNumberValue())) {
            tempParagraph.add(new Chunk(textContext.getCustomerVatRegNumberLabel()
                    + COLON + textContext.getCustomerVatRegNumberValue(), parSmallNormal));
            tempParagraph.add(Chunk.NEWLINE);
        }

        if (StringUtils.hasText(textContext.getCustomerCityValue())) {
            tempParagraph.add(new Chunk(textContext.getCustomerCityValue(), parSmallNormal));
            tempParagraph.add(Chunk.NEWLINE);
        }

        if (StringUtils.hasText(textContext.getCustomerStreetValue())) {
            tempParagraph.add(new Chunk(textContext.getCustomerStreetValue(), parSmallNormal));
            tempParagraph.add(Chunk.NEWLINE);
        }

        if (StringUtils.hasText(textContext.getCustomerZipCodeValue())) {
            tempParagraph.add(new Chunk(textContext.getCustomerZipCodeValue(), parSmallNormal));
            tempParagraph.add(Chunk.NEWLINE);
        }

        if (StringUtils.hasText(textContext.getCustomerCountryValue())) {
            tempParagraph.add(new Chunk(textContext.getCustomerCountryValue(), parSmallNormal));
        }

        cell1 = new PdfPCell(tempParagraph);

        tempParagraph = new Paragraph();
        tempParagraph.setLeading(11);
        tempParagraph.add(new Chunk(textContext.getSupplierNameLabel(), parSmallBold));
        tempParagraph.add(Chunk.NEWLINE);
        tempParagraph.add(new Chunk(textContext.getSupplierNameValue() + (!"hu".equals(textContext.getLocale().getLanguage()) ? " (Ltd.)" : ""), parSmallBold));
        tempParagraph.add(Chunk.NEWLINE);
        tempParagraph.add(new Chunk(textContext.getSupplierAddressValue(), parSmallNormal));
        tempParagraph.add(Chunk.NEWLINE);
        if (StringUtils.hasText(textContext.getSupplierAddress2Value())) {
            tempParagraph.add(new Chunk(textContext.getSupplierAddress2Value(), parSmallNormal));
            tempParagraph.add(Chunk.NEWLINE);
        }
        tempParagraph.add(new Chunk(textContext.getSupplierPhoneLabel() + DOT_COLON + textContext.getSupplierPhoneValue(), parSmallNormal));
        tempParagraph.add(Chunk.NEWLINE);
        tempParagraph.add(new Chunk(textContext.getSupplierTaxNumberLabel() + DOT_COLON + textContext.getSupplierTaxNumberValue(), parSmallNormal));
        tempParagraph.add(Chunk.NEWLINE);
        tempParagraph.add(new Chunk(textContext.getSupplierManagerLabel() + DOT_COLON + textContext.getSupplierManagerValue(), parSmallNormal));
        tempParagraph.add(Chunk.NEWLINE);
        tempParagraph.add(new Chunk(textContext.getSupplierEmailLabel() + DOT_COLON + textContext.getSupplierEmailValue(), parSmallNormal));
        cell2 = new PdfPCell(tempParagraph);

        cell1.setBorder(0);
        cell1.setPaddingLeft(0);
        cell2.setBorder(0);
        cell2.setPaddingRight(0);
        table.setSpacingAfter(10);
        addTableCell(table, cell1, cell2);
        header.add(table);

        try {
            document.add(header);
        } catch (DocumentException e) {
            log.error(DOCUMENT_EXCEPTION, e);
        }
    }

    //This callback function will be called when a page ends in the pdf
    //This will give us the opportunity, to render the page number, and the total number, or even a complex footer
    @SuppressWarnings("MissingJavadocMethod")
    public void onEndPage(PdfWriter writer, Document document) {
        float footerBase = document.bottom() - 25 - 65;
        float textSize = 9;

        //this will render the total number of the pages
        PdfContentByte cb = writer.getDirectContent();
        cb.beginText();
        cb.setFontAndSize(baseFont, 6);
        cb.setTextMatrix(document.right() - textSize - 15, footerBase);
        cb.showText(String.format(textContext.getPageNumberLabel() + " %d /", writer.getPageNumber()));
        cb.endText();
        cb.addTemplate(total, document.right(), footerBase);
        //important to control pdf errors
        cb.sanityCheck();

        generateFooterContent(writer, document, footerBase);
    }

    @SuppressWarnings("MethodLength")
    private void generateFooterContent(PdfWriter writer, Document document, float footerBase) {
        table = new PdfPTable(3);
        table.setSpacingBefore(0);
        table.setSpacingAfter(0);
        try {
            table.setWidths(new float[]{1f, 1.6f, 1.5f});
        } catch (DocumentException e) {
            log.error(DOCUMENT_EXCEPTION, e);
        }

        addTableCell(table, brandCell(), companyCell(), bankCell());

        // Align with the same left/right margins the rest of the page content flows within, rather than a
        // hand-tuned absolute width/offset that drifts out of sync with the page's actual margins.
        float contentWidth = document.right() - document.left();
        table.setTotalWidth(contentWidth);
        float x = document.left();
        // Anchor the block's height to footerBase (the generated-msg/page-number baseline) instead of a fixed
        // offset, so the block hugs the bottom of the page regardless of how many lines its content needs.
        float y = footerBase + FOOTER_BOTTOM_GAP + table.getTotalHeight();

        PdfContentByte cb = writer.getDirectContent();
        cb.saveState();
        cb.setColorFill(BRAND_ORANGE);
        cb.rectangle(x, y + FOOTER_RULE_GAP, contentWidth, FOOTER_RULE_HEIGHT);
        cb.fill();
        cb.restoreState();

        table.writeSelectedRows(0, -1, x, y, cb);

        cb.beginText();
        try {
            cb.setFontAndSize(baseFont, 6);
            cb.setTextMatrix(document.left(), footerBase);
            cb.showText(textContext.getInvoiceGeneratedMsgLabel());
        } finally {
            cb.endText();
        }
        cb.sanityCheck();
    }

    private PdfPCell brandCell() {
        Paragraph brand = new Paragraph();
        brand.setLeading(13);
        brand.add(new Chunk("congress", brandCongressFont));
        brand.add(new Chunk("line", brandLineFont));
        brand.add(Chunk.NEWLINE);
        brand.add(new Chunk(textContext.getBrandTaglineLabel(), brandTaglineFont));

        PdfPCell cell = new PdfPCell(brand);
        cell.setBorder(0);
        cell.setPaddingLeft(0);
        return cell;
    }

    // Text inside stays left-aligned (ragged right, each line starts at the block's own left edge), but the
    // block as a whole - sized to its widest line - is centered within the column, via a fixed-width nested
    // table rather than per-line centering (which would ragged both edges instead of just the right one).
    private PdfPCell companyCell() {
        Paragraph paragraph = new Paragraph();
        paragraph.setLeading(10);
        float maxLineWidth = 0f;

        maxLineWidth = Math.max(maxLineWidth, addLine(paragraph, textContext.getSupplierNameValue(), parSmallBold));
        if (StringUtils.hasText(textContext.getSupplierAddress2Value())) {
            maxLineWidth = Math.max(maxLineWidth, addLine(paragraph, textContext.getSupplierAddressValue(), parSmallNormal));
            maxLineWidth = Math.max(maxLineWidth, addLine(paragraph, textContext.getSupplierAddress2Value(), parSmallNormal));
        } else {
            maxLineWidth = Math.max(maxLineWidth, addLine(paragraph, textContext.getSupplierAddressValue(), parSmallNormal));
        }
        maxLineWidth = Math.max(maxLineWidth,
                addLine(paragraph, textContext.getBrandEmailLabel() + " · " + textContext.getBrandWebsiteLabel(), parSmallNormal));
        maxLineWidth = Math.max(maxLineWidth,
                addLine(paragraph, textContext.getSupplierPhoneLabel() + DOT_COLON + textContext.getSupplierPhoneValue(), parSmallNormal));
        // Kept out of the compact PNG mock-up, but the admission (licence) number must still appear on the
        // invoice for legal/compliance reasons.
        maxLineWidth = Math.max(maxLineWidth,
                addLastLine(paragraph, textContext.getAdmissionNumberLabel() + " " + textContext.getAdmissionNumberValue(), parSmallNormal));

        return centeredBlockCell(paragraph, maxLineWidth);
    }

    private PdfPCell bankCell() {
        Paragraph paragraph = new Paragraph();
        paragraph.setLeading(10);
        paragraph.add(new Chunk(textContext.getBankNameValue() + " · SWIFT: " + textContext.getBankSwiftCodeValue(), parSmallBold));
        paragraph.add(Chunk.NEWLINE);
        paragraph.add(new Chunk(textContext.getBankAddressValue(), parSmallNormal));
        paragraph.add(Chunk.NEWLINE);
        paragraph.add(new Chunk(textContext.getBankAccountCurrencyValue() + COLON + textContext.getBankAccountValue(), parSmallNormal));
        paragraph.add(Chunk.NEWLINE);
        paragraph.add(new Chunk(textContext.getEuTaxNoLabel() + " " + textContext.getEuTaxNoValue(), parSmallNormal));
        paragraph.add(Chunk.NEWLINE);
        // Kept out of the compact PNG mock-up, but the HU tax number must still appear on the invoice for
        // legal/compliance reasons.
        paragraph.add(new Chunk(textContext.getHuTaxNoLabel() + " " + textContext.getHuTaxNoValue(), parSmallNormal));

        PdfPCell cell = new PdfPCell(paragraph);
        cell.setBorder(0);
        cell.setPaddingLeft(0);
        cell.setPaddingRight(0);
        return cell;
    }

    private float addLine(Paragraph paragraph, String text, Font font) {
        paragraph.add(new Chunk(text, font));
        paragraph.add(Chunk.NEWLINE);
        return baseFont.getWidthPoint(text, font.getSize());
    }

    private float addLastLine(Paragraph paragraph, String text, Font font) {
        paragraph.add(new Chunk(text, font));
        return baseFont.getWidthPoint(text, font.getSize());
    }

    private PdfPCell centeredBlockCell(Paragraph paragraph, float blockWidth) {
        PdfPCell innerCell = new PdfPCell(paragraph);
        innerCell.setBorder(0);
        innerCell.setPadding(0);

        PdfPTable inner = new PdfPTable(1);
        inner.addCell(innerCell);
        // Small safety margin over the measured text width so float rounding can never clip the last glyph.
        inner.setTotalWidth(blockWidth + 2f);
        inner.setLockedWidth(true);
        inner.setHorizontalAlignment(Element.ALIGN_CENTER);

        PdfPCell cell = new PdfPCell();
        cell.setBorder(0);
        cell.setPadding(0);
        cell.addElement(inner);
        return cell;
    }

    @SuppressWarnings("MissingJavadocMethod")
    public void onCloseDocument(PdfWriter writer, Document document) {
        total.beginText();
        total.setFontAndSize(baseFont, 6);
        total.setTextMatrix(0, 0);
        total.showText(String.valueOf(writer.getPageNumber() - 1)); // bug? show one more page than actually exists
        total.endText();
    }

    private void addEmptyLine(Paragraph paragraph, int number) {
        for (int i = 0; i < number; i++) {
            paragraph.add(new Paragraph(" "));
        }
    }

    private void addTableCell(PdfPTable tbl, PdfPCell... cells) {
        for (PdfPCell cell : cells) {
            tbl.addCell(cell);
        }
    }

}
