package hu.congressline.pcs.service;

import java.util.List;

import hu.congressline.pcs.domain.OnlineRegistration;

public interface OnlineRegPdfRenderer {

    byte[] getPdf(OnlineRegistration onlineReg);

    byte[] getAllPdf(List<OnlineRegistration> orList);

}
