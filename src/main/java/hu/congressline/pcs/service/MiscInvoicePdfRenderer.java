package hu.congressline.pcs.service;

import hu.congressline.pcs.service.pdf.PdfContext;

public interface MiscInvoicePdfRenderer {

    byte[] generatePdf(PdfContext context);

}
