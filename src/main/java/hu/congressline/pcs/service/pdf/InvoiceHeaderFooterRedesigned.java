package hu.congressline.pcs.service.pdf;

import org.openpdf.text.Document;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.PdfContentByte;
import org.openpdf.text.pdf.PdfWriter;

import java.awt.Color;

import lombok.NonNull;

/**
 * Same footer (logo + company/bank columns) as the classic {@link InvoiceHeaderFooter} - only the top-of-page
 * brand stripe is specific to the redesigned layout, and the per-page customer/supplier header block is
 * suppressed since the redesigned body already renders that information once.
 */
public class InvoiceHeaderFooterRedesigned extends InvoiceHeaderFooter {

    private static final Color TOP_BAR_COLOR = new Color(0xF5, 0xA0, 0x00);
    private static final float TOP_BAR_HEIGHT = 7f;

    public InvoiceHeaderFooterRedesigned(@NonNull InvoicePdfHeaderFooterTextContext textContext) {
        super(textContext);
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
}
