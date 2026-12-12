package hu.congressline.pcs.web.rest.vm;

import java.util.Set;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@Getter
@Setter
public class SendFinancialNoticeToSelectedVM extends GeneralRegistrationReportVM {
    private Set<Long> registrationIds;
    private String topic;
    private String emailBody;
}
