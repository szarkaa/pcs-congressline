package hu.congressline.pcs.service;

import hu.congressline.pcs.service.pdf.PdfContext;

public interface ConfirmationPdfRenderer {

    byte[] generatePdf(PdfContext context);

}
