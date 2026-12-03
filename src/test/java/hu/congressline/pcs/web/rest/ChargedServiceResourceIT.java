package hu.congressline.pcs.web.rest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicLong;

import hu.congressline.pcs.IntegrationTest;
import hu.congressline.pcs.domain.Congress;
import hu.congressline.pcs.domain.Country;
import hu.congressline.pcs.domain.Registration;
import hu.congressline.pcs.domain.enumeration.ChargeableItemType;
import hu.congressline.pcs.domain.enumeration.ChargedServicePaymentMode;
import hu.congressline.pcs.repository.ChargedServiceRepository;
import hu.congressline.pcs.repository.CongressRepository;
import hu.congressline.pcs.repository.CountryRepository;
import hu.congressline.pcs.repository.RegistrationRepository;
import hu.congressline.pcs.web.rest.vm.ChargedServiceVM;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser
class ChargedServiceResourceIT {

    private static final AtomicLong UNIQUE_SUFFIX = new AtomicLong();
    private static final String CHARGED_SERVICES_PATH = "/api/charged-services";
    private static final String JSON_PATH_AMOUNT = "$.amount";
    private static final BigDecimal AMOUNT = new BigDecimal("25.00");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CountryRepository countryRepository;

    @Autowired
    private CongressRepository congressRepository;

    @Autowired
    private RegistrationRepository registrationRepository;

    @Autowired
    private ChargedServiceRepository chargedServiceRepository;

    private Registration registration;

    @BeforeEach
    void setUp() {
        Country country = new Country();
        country.setCode("HU");
        country.setName("Hungary");
        countryRepository.save(country);

        long suffix = UNIQUE_SUFFIX.incrementAndGet();
        Congress congress = new Congress();
        congress.setMeetingCode("CS-" + suffix);
        congress.setUuid("cs-uuid-" + suffix);
        congress.setName("Test Congress " + suffix);
        congress.setStartDate(LocalDate.now());
        congress.setEndDate(LocalDate.now().plusDays(3));
        congress = congressRepository.save(congress);

        registration = new Registration();
        registration.setRegId(1);
        registration.setLastName("Doe");
        registration.setFirstName("Jane");
        registration.setCongress(congress);
        registration = registrationRepository.save(registration);
    }

    @Test
    void create_withValidViewModel_returns201AndPersists() throws Exception {
        mockMvc.perform(post(CHARGED_SERVICES_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validViewModel())))
            .andExpect(status().isCreated())
            .andExpect(jsonPath(JSON_PATH_AMOUNT).value(25.0))
            .andExpect(jsonPath("$.paymentMode").value("CASH"));

        assertThat(chargedServiceRepository.findAllByRegistrationId(registration.getId())).hasSize(1);
    }

    @Test
    void create_whenViewModelAlreadyHasId_returns400() throws Exception {
        ChargedServiceVM viewModel = validViewModel();
        viewModel.setId(1L);

        mockMvc.perform(post(CHARGED_SERVICES_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(viewModel)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void update_withExistingId_returns200AndUpdatesAmount() throws Exception {
        Long id = createPersistedChargedService();

        ChargedServiceVM viewModel = validViewModel();
        viewModel.setId(id);
        viewModel.setAmount(new BigDecimal("99.00"));

        mockMvc.perform(put(CHARGED_SERVICES_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(viewModel)))
            .andExpect(status().isOk())
            .andExpect(jsonPath(JSON_PATH_AMOUNT).value(99.0));
    }

    @Test
    void getById_whenFound_returns200() throws Exception {
        Long id = createPersistedChargedService();

        mockMvc.perform(get(CHARGED_SERVICES_PATH + "/" + id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(id));
    }

    @Test
    void getById_whenNotFound_returns404() throws Exception {
        mockMvc.perform(get(CHARGED_SERVICES_PATH + "/999999"))
            .andExpect(status().isNotFound());
    }

    @Test
    void getAllByRegistrationId_returnsPersistedChargedServices() throws Exception {
        createPersistedChargedService();

        mockMvc.perform(get("/api/registrations/" + registration.getId() + "/charged-services"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void delete_whenFound_removesChargedService() throws Exception {
        Long id = createPersistedChargedService();

        mockMvc.perform(delete(CHARGED_SERVICES_PATH + "/" + id).with(csrf()))
            .andExpect(status().isOk());

        assertThat(chargedServiceRepository.findById(id)).isEmpty();
    }

    private Long createPersistedChargedService() throws Exception {
        String response = mockMvc.perform(post(CHARGED_SERVICES_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validViewModel())))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private ChargedServiceVM validViewModel() {
        ChargedServiceVM viewModel = new ChargedServiceVM();
        viewModel.setPaymentMode(ChargedServicePaymentMode.CASH);
        viewModel.setPaymentType(ChargeableItemType.REGISTRATION);
        viewModel.setDateOfPayment(LocalDate.now());
        viewModel.setAmount(AMOUNT);
        viewModel.setRegistrationId(registration.getId());
        return viewModel;
    }
}
