package hu.congressline.pcs.service.quartz;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.quartz.JobExecutionContext;

import hu.congressline.pcs.service.NavOnlineService;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class NavStatusJobTest {

    @Mock
    private NavOnlineService navOnlineService;

    @Mock
    private JobExecutionContext jobExecutionContext;

    @InjectMocks
    private NavStatusJob navStatusJob;

    @Test
    void execute_delegatesToNavOnlineServiceStatusCheck() throws Exception {
        navStatusJob.execute(jobExecutionContext);

        verify(navOnlineService).checkPendingInvoiceNavStatus();
    }
}
