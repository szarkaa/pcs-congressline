package hu.congressline.pcs.service;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import hu.congressline.pcs.config.ApplicationProperties;
import hu.congressline.pcs.domain.ChargedService;
import hu.congressline.pcs.domain.Registration;
import hu.congressline.pcs.domain.enumeration.ChargeableItemType;
import hu.congressline.pcs.repository.ChargedServiceRepository;
import hu.congressline.pcs.service.pdf.ConfirmationPdfContext;
import hu.congressline.pcs.service.pdf.PdfContext;
import hu.congressline.pcs.web.rest.vm.ConfirmationPdfVM;

@Service
public class ConfirmationPdfService {

    private final ConfirmationPdfServiceClassic classicService;
    private final ConfirmationPdfServiceRedesigned redesignedService;
    private final ApplicationProperties properties;
    private final RegistrationService registrationService;
    private final ChargedServiceRepository chargedServiceRepository;
    private final CompanyService companyService;

    public ConfirmationPdfService(ConfirmationPdfServiceClassic classicService, ConfirmationPdfServiceRedesigned redesignedService, ApplicationProperties properties,
                                   RegistrationService registrationService, ChargedServiceRepository chargedServiceRepository, CompanyService companyService) {
        this.classicService = classicService;
        this.redesignedService = redesignedService;
        this.properties = properties;
        this.registrationService = registrationService;
        this.chargedServiceRepository = chargedServiceRepository;
        this.companyService = companyService;
    }

    @SuppressWarnings("MissingJavadocMethod")
    public ConfirmationPdfContext createContext(ConfirmationPdfVM vm) {
        final Registration registration = registrationService.getById(vm.getRegistrationId());
        final Map<ChargeableItemType, BigDecimal> chargedServiceAmountsMap = new HashMap<>();
        chargedServiceAmountsMap.put(ChargeableItemType.REGISTRATION, BigDecimal.ZERO);
        chargedServiceAmountsMap.put(ChargeableItemType.HOTEL, BigDecimal.ZERO);
        chargedServiceAmountsMap.put(ChargeableItemType.OPTIONAL_SERVICE, BigDecimal.ZERO);
        chargedServiceAmountsMap.put(ChargeableItemType.MISCELLANEOUS, BigDecimal.ZERO);

        for (ChargedService chargedService : chargedServiceRepository.findAllByRegistrationId(vm.getRegistrationId())) {
            if (!vm.getIgnoredChargedServiceIdList().contains(chargedService.getId())) {
                ChargeableItemType key = chargedService.getPaymentType();
                chargedServiceAmountsMap.computeIfPresent(key, (k, amount) -> amount.add(chargedService.getAmount()));
            }
        }

        return new ConfirmationPdfContext(vm.getOptionalText(), vm.getConfirmationTitleType(), vm.getLanguage(),
            registration, vm.getIgnoredChargeableItemIdList(), chargedServiceAmountsMap);
    }

    @SuppressWarnings("MissingJavadocMethod")
    public byte[] generatePdf(PdfContext context) {
        ConfirmationPdfContext pdfContext = (ConfirmationPdfContext) context;
        pdfContext.setCompany(companyService.getCompanyProfile());
        return activeRenderer().generatePdf(pdfContext);
    }

    private ConfirmationPdfRenderer activeRenderer() {
        return Boolean.TRUE.equals(properties.getSystem().getRedesignedPdf()) ? redesignedService : classicService;
    }
}
