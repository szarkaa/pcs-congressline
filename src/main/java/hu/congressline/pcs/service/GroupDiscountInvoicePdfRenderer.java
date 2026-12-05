package hu.congressline.pcs.service;

import hu.congressline.pcs.service.pdf.PdfContext;

public interface GroupDiscountInvoicePdfRenderer {

    byte[] generatePdf(PdfContext context);

}
