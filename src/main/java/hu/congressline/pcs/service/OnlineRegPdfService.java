package hu.congressline.pcs.service;

import org.springframework.stereotype.Service;

import java.util.List;

import hu.congressline.pcs.config.ApplicationProperties;
import hu.congressline.pcs.domain.OnlineRegistration;

@Service
public class OnlineRegPdfService {

    private final OnlineRegPdfServiceClassic classicService;
    private final OnlineRegPdfServiceRedesigned redesignedService;
    private final ApplicationProperties properties;

    public OnlineRegPdfService(OnlineRegPdfServiceClassic classicService, OnlineRegPdfServiceRedesigned redesignedService, ApplicationProperties properties) {
        this.classicService = classicService;
        this.redesignedService = redesignedService;
        this.properties = properties;
    }

    public byte[] getPdf(OnlineRegistration onlineReg) {
        return activeRenderer().getPdf(onlineReg);
    }

    public byte[] getAllPdf(List<OnlineRegistration> orList) {
        return activeRenderer().getAllPdf(orList);
    }

    private OnlineRegPdfRenderer activeRenderer() {
        return Boolean.TRUE.equals(properties.getSystem().getRedesignedPdf()) ? redesignedService : classicService;
    }
}
