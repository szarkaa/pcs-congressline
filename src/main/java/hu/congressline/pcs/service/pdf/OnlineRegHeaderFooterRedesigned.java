package hu.congressline.pcs.service.pdf;

import org.openpdf.text.Document;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.BaseFont;
import org.openpdf.text.pdf.PdfContentByte;
import org.openpdf.text.pdf.PdfPageEventHelper;
import org.openpdf.text.pdf.PdfTemplate;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.context.MessageSource;

import java.awt.Color;
import java.util.Locale;

public class OnlineRegHeaderFooterRedesigned extends PdfPageEventHelper {

    private static final Color TOP_BAR_COLOR = new Color(0xF2, 0x7A, 0x1E);
    private static final Color FOOTER_DIVIDER_COLOR = new Color(0xE5, 0xE7, 0xEB);
    private static final float TOP_BAR_HEIGHT = 5f;

    private final MessageSource messageSource;
    private final Locale locale;
    private final BaseFont baseFont;
    private final Integer totalPagesOverride;
    private PdfTemplate total;

    public OnlineRegHeaderFooterRedesigned(MessageSource messageSource, Locale locale) {
        this(messageSource, locale, null);
    }

    /**
     * Creates the page event, optionally with a known, fixed total page count.
     *
     * @param totalPagesOverride when known in advance, renders this fixed value directly instead of the
     *                           usual deferred "total pages" template written at document close. Used when
     *                           re-rendering after a prior pass determined the true, corrected page count
     *                           (e.g. once a spurious trailing page has been identified and will be dropped).
     */
    public OnlineRegHeaderFooterRedesigned(MessageSource messageSource, Locale locale, Integer totalPagesOverride) {
        this.baseFont = PcsPdfFont.getBaseFont();
        this.messageSource = messageSource;
        this.locale = locale;
        this.totalPagesOverride = totalPagesOverride;
    }

    @SuppressWarnings("MissingJavadocMethod")
    public void onOpenDocument(PdfWriter writer, Document document) {
        if (totalPagesOverride == null) {
            total = writer.getDirectContent().createTemplate(100, 100);
            total.setBoundingBox(new Rectangle(-20, -20, 100, 100));
        }
    }

    @SuppressWarnings("MissingJavadocMethod")
    public void onStartPage(PdfWriter writer, Document document) {
        Rectangle pageSize = document.getPageSize();
        PdfContentByte canvas = writer.getDirectContentUnder();
        canvas.saveState();
        canvas.setColorFill(TOP_BAR_COLOR);
        canvas.rectangle(0, pageSize.getHeight() - TOP_BAR_HEIGHT, pageSize.getWidth(), TOP_BAR_HEIGHT);
        canvas.fill();
        canvas.restoreState();
    }

    @SuppressWarnings("MissingJavadocMethod")
    public void onEndPage(PdfWriter writer, Document document) {
        float footerBase = document.bottom() - 25 - 65;
        float pageNumberFontSize = 6;
        final float reservedTotalWidth = baseFont.getWidthPoint("99", pageNumberFontSize);
        PdfContentByte cb = writer.getDirectContent();

        cb.saveState();
        cb.setLineWidth(0.5f);
        cb.setColorStroke(FOOTER_DIVIDER_COLOR);
        cb.moveTo(document.left(), footerBase + 14);
        cb.lineTo(document.right(), footerBase + 14);
        cb.stroke();
        cb.restoreState();

        cb.beginText();
        cb.setFontAndSize(baseFont, 7);
        cb.setTextMatrix(document.left(), footerBase);
        cb.showText(messageSource.getMessage("online.reg.pdf.footerBrand", null, locale));
        cb.endText();

        String pageNumberText = writer.getPageNumber() + " / ";
        float pageNumberWidth = baseFont.getWidthPoint(pageNumberText, pageNumberFontSize);
        float pageNumberX = document.right() - reservedTotalWidth - pageNumberWidth;
        cb.beginText();
        cb.setFontAndSize(baseFont, pageNumberFontSize);
        cb.setTextMatrix(pageNumberX, footerBase);
        cb.showText(pageNumberText);
        cb.endText();
        if (totalPagesOverride != null) {
            cb.beginText();
            cb.setFontAndSize(baseFont, pageNumberFontSize);
            cb.setTextMatrix(pageNumberX + pageNumberWidth, footerBase);
            cb.showText(String.valueOf(totalPagesOverride));
            cb.endText();
        } else {
            cb.addTemplate(total, pageNumberX + pageNumberWidth, footerBase);
        }
        //important to control pdf errors
        cb.sanityCheck();
    }

    @SuppressWarnings("MissingJavadocMethod")
    public void onCloseDocument(PdfWriter writer, Document document) {
        if (totalPagesOverride == null) {
            total.beginText();
            total.setFontAndSize(baseFont, 6);
            total.setTextMatrix(0, 0);
            total.showText(String.valueOf(writer.getPageNumber() - 1));
            total.endText();
        }
    }
}
