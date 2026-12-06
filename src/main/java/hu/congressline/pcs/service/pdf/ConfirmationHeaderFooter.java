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

import java.awt.Color;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class ConfirmationHeaderFooter extends PdfPageEventHelper {

    private static final String DOCUMENT_EXCEPTION = "Document exception";

    private static final Color BRAND_DARK = new Color(0x24, 0x28, 0x2B);
    private static final Color BRAND_ORANGE = new Color(0xF5, 0xA0, 0x00);
    private static final Color BRAND_GRAY = new Color(0x62, 0x69, 0x70);

    private static final float FOOTER_RULE_HEIGHT = 1.5f;
    private static final float FOOTER_RULE_GAP = 16f / 3f;
    private static final float FOOTER_BOTTOM_GAP = 8f;

    protected Font h1;
    protected Font h2;
    protected Font h3;

    protected Font paragraphNormal;
    protected Font paragraphBold;

    protected Font paragraphSmallNormal;
    protected Font paragraphSmallBold;

    private final Font brandCongressFont;
    private final Font brandLineFont;
    private final Font brandTaglineFont;

    private final ConfirmationPdfHeaderFooterTextContext footerTextContext;
    private final BaseFont baseFont;
    private PdfTemplate total;
    private PdfPTable table;

    @SuppressWarnings("MissingJavadocMethod")
    public ConfirmationHeaderFooter(@NonNull ConfirmationPdfHeaderFooterTextContext footerTextContext) {
        this.footerTextContext = footerTextContext;
        this.baseFont = PcsPdfFont.getBaseFont();

        h1 = new Font(baseFont, 18, Font.BOLD);
        h2 = new Font(baseFont, 14, Font.BOLD);
        h3 = new Font(baseFont, 12, Font.BOLD);

        paragraphNormal = new Font(baseFont, 10, Font.NORMAL);
        paragraphBold = new Font(baseFont, 10, Font.BOLD);

        paragraphSmallNormal = new Font(baseFont, 8, Font.NORMAL);
        paragraphSmallBold = new Font(baseFont, 8, Font.BOLD);

        brandCongressFont = new Font(baseFont, 13, Font.BOLD, BRAND_DARK);
        brandLineFont = new Font(baseFont, 13, Font.BOLD, BRAND_ORANGE);
        brandTaglineFont = new Font(baseFont, 7.5f, Font.ITALIC, BRAND_GRAY);
    }

    @SuppressWarnings("MissingJavadocMethod")
    public void onOpenDocument(PdfWriter writer, Document document) {
        total = writer.getDirectContent().createTemplate(100, 100);
        total.setBoundingBox(new Rectangle(-20, -20, 100, 100));
    }

    @SuppressWarnings("MissingJavadocMethod")
    public void onEndPage(PdfWriter writer, Document document) {
        float footerBase = document.bottom() - 25 - 65;
        float textSize = 9;

        PdfContentByte cb = writer.getDirectContent();
        cb.beginText();
        cb.setFontAndSize(baseFont, 6);
        cb.setTextMatrix(document.right() - textSize - 15, footerBase);
        cb.showText(String.format(footerTextContext.getPageNumberLabel() + " %d /", writer.getPageNumber()));
        cb.endText();
        cb.addTemplate(total, document.right(), footerBase);
        //important to control pdf errors
        cb.sanityCheck();

        generateFooterContent(writer, document, footerBase);
    }

    @SuppressWarnings("MissingJavadocMethod")
    public void onCloseDocument(PdfWriter writer, Document document) {
        total.beginText();
        total.setFontAndSize(baseFont, 6);
        total.setTextMatrix(0, 0);
        total.showText(String.valueOf(writer.getPageNumber() - 1));
        total.endText();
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
            cb.showText(footerTextContext.getGeneratedMsgLabel());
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
        brand.add(new Chunk(footerTextContext.getBrandTaglineLabel(), brandTaglineFont));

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

        maxLineWidth = Math.max(maxLineWidth, addLine(paragraph, footerTextContext.getCompanyNameLabel(), paragraphSmallBold));
        maxLineWidth = Math.max(maxLineWidth, addLine(paragraph, footerTextContext.getCompanyAddress1Label(), paragraphSmallNormal));
        maxLineWidth = Math.max(maxLineWidth, addLine(paragraph, footerTextContext.getCompanyAddress2Label(), paragraphSmallNormal));
        maxLineWidth = Math.max(maxLineWidth,
                addLine(paragraph, footerTextContext.getCompanyEmailLabel() + " " + footerTextContext.getContactEmailValue(), paragraphSmallNormal));
        maxLineWidth = Math.max(maxLineWidth, addLine(paragraph, footerTextContext.getCompanyPhoneLabel(), paragraphSmallNormal));
        maxLineWidth = Math.max(maxLineWidth, addLastLine(paragraph, footerTextContext.getCompanyWebsiteLabel(), paragraphSmallNormal));

        return centeredBlockCell(paragraph, maxLineWidth);
    }

    private PdfPCell bankCell() {
        Paragraph paragraph = new Paragraph();
        paragraph.setLeading(10);
        paragraph.add(new Chunk(footerTextContext.getBankNameLabel(), paragraphSmallBold));
        paragraph.add(Chunk.NEWLINE);
        paragraph.add(new Chunk(footerTextContext.getBankAddressLabel(), paragraphSmallNormal));
        paragraph.add(Chunk.NEWLINE);
        paragraph.add(new Chunk(footerTextContext.getBankSwiftCodeLabel(), paragraphSmallNormal));
        paragraph.add(Chunk.NEWLINE);
        paragraph.add(new Chunk(footerTextContext.getBankAccountHufLabel(), paragraphSmallNormal));
        paragraph.add(Chunk.NEWLINE);
        paragraph.add(new Chunk(footerTextContext.getBankAccountEurLabel(), paragraphSmallNormal));
        paragraph.add(Chunk.NEWLINE);
        paragraph.add(new Chunk(footerTextContext.getCompanyTaxNumberLabel(), paragraphSmallNormal));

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

    private void addTableCell(PdfPTable tbl, PdfPCell... cells) {
        for (PdfPCell cell : cells) {
            tbl.addCell(cell);
        }
    }
}
