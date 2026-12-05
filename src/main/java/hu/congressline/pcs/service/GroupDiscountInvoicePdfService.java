package hu.congressline.pcs.service;

import org.springframework.stereotype.Service;

import java.util.List;

import hu.congressline.pcs.config.ApplicationProperties;
import hu.congressline.pcs.domain.InvoiceItem;
import hu.congressline.pcs.domain.InvoicePayingGroup;
import hu.congressline.pcs.repository.InvoiceItemRepository;
import hu.congressline.pcs.service.pdf.GroupDiscountInvoicePdfContext;
import hu.congressline.pcs.service.pdf.PdfContext;

@Service
public class GroupDiscountInvoicePdfService {

    private final GroupDiscountInvoicePdfServiceClassic classicService;
    private final GroupDiscountInvoicePdfServiceRedesigned redesignedService;
    private final ApplicationProperties properties;
    private final CompanyService companyService;
    private final InvoiceItemRepository invoiceItemRepository;

    public GroupDiscountInvoicePdfService(GroupDiscountInvoicePdfServiceClassic classicService, GroupDiscountInvoicePdfServiceRedesigned redesignedService,
                                           ApplicationProperties properties, CompanyService companyService, InvoiceItemRepository invoiceItemRepository) {
        this.classicService = classicService;
        this.redesignedService = redesignedService;
        this.properties = properties;
        this.companyService = companyService;
        this.invoiceItemRepository = invoiceItemRepository;
    }

    @SuppressWarnings("MissingJavadocMethod")
    public GroupDiscountInvoicePdfContext createInvoicePdfContext(InvoicePayingGroup invoicePayingGroup) {
        List<InvoiceItem> invoiceItemList = invoiceItemRepository.findAllByInvoice(invoicePayingGroup.getInvoice());
        return new GroupDiscountInvoicePdfContext(invoicePayingGroup, invoiceItemList);
    }

    @SuppressWarnings("MissingJavadocMethod")
    public byte[] generatePdf(PdfContext context) {
        GroupDiscountInvoicePdfContext pdfContext = (GroupDiscountInvoicePdfContext) context;
        pdfContext.setCompany(companyService.getCompanyProfile());
        return activeRenderer().generatePdf(pdfContext);
    }

    private GroupDiscountInvoicePdfRenderer activeRenderer() {
        return Boolean.TRUE.equals(properties.getSystem().getRedesignedPdf()) ? redesignedService : classicService;
    }
}
