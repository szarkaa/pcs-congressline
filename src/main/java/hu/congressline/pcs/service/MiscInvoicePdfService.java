package hu.congressline.pcs.service;

import org.springframework.stereotype.Service;

import hu.congressline.pcs.config.ApplicationProperties;
import hu.congressline.pcs.domain.InvoiceCongress;
import hu.congressline.pcs.service.pdf.MiscInvoicePdfContext;
import hu.congressline.pcs.service.pdf.PdfContext;

@Service
public class MiscInvoicePdfService {

    private final MiscInvoicePdfServiceClassic classicService;
    private final MiscInvoicePdfServiceRedesigned redesignedService;
    private final ApplicationProperties properties;
    private final CompanyService companyService;
    private final MiscInvoiceService miscInvoiceService;

    public MiscInvoicePdfService(MiscInvoicePdfServiceClassic classicService, MiscInvoicePdfServiceRedesigned redesignedService, ApplicationProperties properties,
                                  CompanyService companyService, MiscInvoiceService miscInvoiceService) {
        this.classicService = classicService;
        this.redesignedService = redesignedService;
        this.properties = properties;
        this.companyService = companyService;
        this.miscInvoiceService = miscInvoiceService;
    }

    @SuppressWarnings("MissingJavadocMethod")
    public MiscInvoicePdfContext createInvoicePdfContext(InvoiceCongress invoiceCongress) {
        return new MiscInvoicePdfContext(invoiceCongress, miscInvoiceService.findItems(invoiceCongress.getId()));
    }

    @SuppressWarnings("MissingJavadocMethod")
    public byte[] generatePdf(PdfContext context) {
        MiscInvoicePdfContext pdfContext = (MiscInvoicePdfContext) context;
        pdfContext.setCompany(companyService.getCompanyProfile());
        return activeRenderer().generatePdf(pdfContext);
    }

    private MiscInvoicePdfRenderer activeRenderer() {
        return Boolean.TRUE.equals(properties.getSystem().getRedesignedPdf()) ? redesignedService : classicService;
    }
}
