package hu.congressline.pcs.service;

import hu.congressline.pcs.service.pdf.PdfContext;

public interface InvoicePdfRenderer {

    byte[] generatePdf(PdfContext context);

}
