package hu.congressline.pcs.service;

import org.springframework.stereotype.Service;

import java.util.List;

import hu.congressline.pcs.config.ApplicationProperties;
import hu.congressline.pcs.domain.InvoiceCharge;
import hu.congressline.pcs.domain.InvoiceItem;
import hu.congressline.pcs.domain.InvoiceRegistration;
import hu.congressline.pcs.domain.Rate;
import hu.congressline.pcs.repository.InvoiceChargeRepository;
import hu.congressline.pcs.repository.InvoiceItemRepository;
import hu.congressline.pcs.repository.RateRepository;
import hu.congressline.pcs.service.pdf.InvoicePdfContext;
import hu.congressline.pcs.service.pdf.PdfContext;

@Service
public class InvoicePdfService {

    private final InvoicePdfServiceClassic classicService;
    private final InvoicePdfServiceRedesigned redesignedService;
    private final ApplicationProperties properties;
    private final CompanyService companyService;
    private final InvoiceItemRepository invoiceItemRepository;
    private final InvoiceChargeRepository invoiceChargeRepository;
    private final RateRepository rateRepository;

    public InvoicePdfService(InvoicePdfServiceClassic classicService, InvoicePdfServiceRedesigned redesignedService, ApplicationProperties properties,
                              CompanyService companyService, InvoiceItemRepository invoiceItemRepository, InvoiceChargeRepository invoiceChargeRepository,
                              RateRepository rateRepository) {
        this.classicService = classicService;
        this.redesignedService = redesignedService;
        this.properties = properties;
        this.companyService = companyService;
        this.invoiceItemRepository = invoiceItemRepository;
        this.invoiceChargeRepository = invoiceChargeRepository;
        this.rateRepository = rateRepository;
    }

    @SuppressWarnings("MissingJavadocMethod")
    public InvoicePdfContext createInvoicePdfContext(InvoiceRegistration invoiceRegistration) {
        List<InvoiceItem> invoiceItemList = invoiceItemRepository.findAllByInvoice(invoiceRegistration.getInvoice());
        List<InvoiceCharge> invoiceChargeList = invoiceChargeRepository.findAllByInvoice(invoiceRegistration.getInvoice());
        return new InvoicePdfContext(invoiceRegistration, invoiceItemList, invoiceChargeList);
    }

    @SuppressWarnings("MissingJavadocMethod")
    public byte[] generatePdf(PdfContext context) {
        InvoicePdfContext pdfContext = (InvoicePdfContext) context;
        pdfContext.setCompany(companyService.getCompanyProfile());
        return activeRenderer().generatePdf(pdfContext);
    }

    public boolean hasValidRate(String currency) {
        final List<Rate> rates = rateRepository.getRates(currency);
        return !rates.isEmpty();
    }

    private InvoicePdfRenderer activeRenderer() {
        return Boolean.TRUE.equals(properties.getSystem().getRedesignedPdf()) ? redesignedService : classicService;
    }
}
