package hu.congressline.pcs.web.rest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicLong;

import hu.congressline.pcs.IntegrationTest;
import hu.congressline.pcs.domain.Congress;
import hu.congressline.pcs.domain.OnlineRegistration;
import hu.congressline.pcs.repository.CongressRepository;
import hu.congressline.pcs.repository.OnlineRegistrationRepository;
import hu.congressline.pcs.repository.RegistrationRepository;
import hu.congressline.pcs.web.rest.vm.OnlineRegistrationVM;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
@AutoConfigureMockMvc
class BackendOnlineRegResourceIT {

    private static final AtomicLong UNIQUE_SUFFIX = new AtomicLong();
    private static final String BACKEND_ONLINE_REGS_PATH = "/api/backend-online-regs";
    private static final String JSON_PATH_LAST_NAME = "$.lastName";
    private static final String DOE = "Doe";
    private static final String HUF = "HUF";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CongressRepository congressRepository;

    @Autowired
    private OnlineRegistrationRepository onlineRegistrationRepository;

    @Autowired
    private RegistrationRepository registrationRepository;

    private Congress congress;

    @BeforeEach
    void setUp() {
        long suffix = UNIQUE_SUFFIX.incrementAndGet();
        congress = new Congress();
        congress.setMeetingCode("OR-" + suffix);
        congress.setUuid("or-uuid-" + suffix);
        congress.setName("Test Congress " + suffix);
        congress.setStartDate(LocalDate.now());
        congress.setEndDate(LocalDate.now().plusDays(3));
        congress = congressRepository.save(congress);
    }

    @Test
    @WithMockUser
    void getAllOnlineRegsById_returnsPersistedSubmissions() throws Exception {
        persistOnlineRegistration();

        mockMvc.perform(get(onlineRegsByCongressUrl()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @WithMockUser
    void getOnlineReg_whenFound_returns200() throws Exception {
        OnlineRegistration persisted = persistOnlineRegistration();

        mockMvc.perform(get(BACKEND_ONLINE_REGS_PATH + "/" + persisted.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(persisted.getId()))
            .andExpect(jsonPath(JSON_PATH_LAST_NAME).value(DOE));
    }

    @Test
    @WithMockUser
    void getOnlineReg_whenNotFound_returns404() throws Exception {
        mockMvc.perform(get(BACKEND_ONLINE_REGS_PATH + "/999999"))
            .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser
    void deleteOnlineReg_whenFound_removesSubmission() throws Exception {
        OnlineRegistration persisted = persistOnlineRegistration();

        mockMvc.perform(delete(BACKEND_ONLINE_REGS_PATH + "/" + persisted.getId()).with(csrf()))
            .andExpect(status().isOk());

        assertThat(onlineRegistrationRepository.findById(persisted.getId())).isEmpty();
    }

    @Test
    @WithMockUser
    void acceptOnlineReg_withNoExtras_convertsToRegistrationAndRemovesSubmission() throws Exception {
        OnlineRegistration persisted = persistOnlineRegistration();

        OnlineRegistrationVM vm = new OnlineRegistrationVM();
        vm.setId(persisted.getId());
        vm.setCurrency(HUF);
        vm.setUuid(congress.getUuid());

        mockMvc.perform(post(BACKEND_ONLINE_REGS_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(vm)))
            .andExpect(status().isOk())
            .andExpect(jsonPath(JSON_PATH_LAST_NAME).value(DOE));

        assertThat(onlineRegistrationRepository.findById(persisted.getId())).isEmpty();
        assertThat(registrationRepository.findAllByCongressId(congress.getId())).hasSize(1);
    }

    @Test
    void getAllOnlineRegsById_whenUnauthenticated_returns401() throws Exception {
        mockMvc.perform(get(onlineRegsByCongressUrl()))
            .andExpect(status().isUnauthorized());
    }

    private String onlineRegsByCongressUrl() {
        return BACKEND_ONLINE_REGS_PATH + "/congress/" + congress.getId();
    }

    private OnlineRegistration persistOnlineRegistration() {
        OnlineRegistration onlineReg = new OnlineRegistration();
        onlineReg.setLastName(DOE);
        onlineReg.setFirstName("Jane");
        onlineReg.setCurrency(HUF);
        onlineReg.setCongress(congress);
        return onlineRegistrationRepository.save(onlineReg);
    }
}
