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
import hu.congressline.pcs.domain.Country;
import hu.congressline.pcs.repository.CongressRepository;
import hu.congressline.pcs.repository.CountryRepository;
import hu.congressline.pcs.repository.RegistrationRepository;
import hu.congressline.pcs.web.rest.vm.RegistrationVM;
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
class RegistrationResourceIT {

    private static final AtomicLong UNIQUE_SUFFIX = new AtomicLong();
    private static final String REGISTRATIONS_PATH = "/api/registrations";
    private static final String JSON_PATH_LAST_NAME = "$.lastName";
    private static final String DOE = "Doe";
    private static final String JANE = "Jane";
    private static final String UPDATED = "Updated";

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

    private Congress congress;

    @BeforeEach
    void setUp() {
        Country country = new Country();
        country.setCode("HU");
        country.setName("Hungary");
        countryRepository.save(country);

        long suffix = UNIQUE_SUFFIX.incrementAndGet();
        congress = new Congress();
        congress.setMeetingCode("IT-" + suffix);
        congress.setUuid("uuid-" + suffix);
        congress.setName("Test Congress " + suffix);
        congress.setStartDate(LocalDate.now());
        congress.setEndDate(LocalDate.now().plusDays(3));
        congress = congressRepository.save(congress);
    }

    @Test
    @WithMockUser
    void create_withValidViewModel_returns201AndPersistsRegistration() throws Exception {
        RegistrationVM viewModel = validViewModel();

        mockMvc.perform(post(REGISTRATIONS_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(viewModel)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath(JSON_PATH_LAST_NAME).value(DOE))
            .andExpect(jsonPath("$.firstName").value(JANE));

        assertThat(registrationRepository.findAllByCongressId(congress.getId())).hasSize(1);
    }

    @Test
    @WithMockUser
    void create_whenViewModelAlreadyHasId_returns400() throws Exception {
        RegistrationVM viewModel = validViewModel();
        viewModel.setId(1L);

        mockMvc.perform(post(REGISTRATIONS_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(viewModel)))
            .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser
    void update_withoutId_delegatesToCreate() throws Exception {
        RegistrationVM viewModel = validViewModel();

        mockMvc.perform(put(REGISTRATIONS_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(viewModel)))
            .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser
    void update_withExistingId_returns200AndUpdatesFields() throws Exception {
        Long id = createPersistedRegistration();

        RegistrationVM viewModel = validViewModel();
        viewModel.setId(id);
        viewModel.setLastName(UPDATED);

        mockMvc.perform(put(REGISTRATIONS_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(viewModel)))
            .andExpect(status().isOk())
            .andExpect(jsonPath(JSON_PATH_LAST_NAME).value(UPDATED));
    }

    @Test
    @WithMockUser
    void getById_whenFound_returns200() throws Exception {
        Long id = createPersistedRegistration();

        mockMvc.perform(get(REGISTRATIONS_PATH + "/" + id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(id));
    }

    @Test
    @WithMockUser
    void getById_whenNotFound_returns404() throws Exception {
        mockMvc.perform(get(REGISTRATIONS_PATH + "/999999"))
            .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser
    void getAllByCongressId_returnsPersistedRegistrations() throws Exception {
        createPersistedRegistration();

        mockMvc.perform(get(registrationsByCongressUrl()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @WithMockUser
    void delete_whenFound_removesRegistration() throws Exception {
        Long id = createPersistedRegistration();

        mockMvc.perform(delete(REGISTRATIONS_PATH + "/" + id).with(csrf()))
            .andExpect(status().isOk());

        assertThat(registrationRepository.findById(id)).isEmpty();
    }

    @Test
    void anyRequest_whenUnauthenticated_returns401() throws Exception {
        mockMvc.perform(get(registrationsByCongressUrl()))
            .andExpect(status().isUnauthorized());
    }

    private Long createPersistedRegistration() throws Exception {
        String response = mockMvc.perform(post(REGISTRATIONS_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validViewModel())))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private String registrationsByCongressUrl() {
        return REGISTRATIONS_PATH + "/congress/" + congress.getId();
    }

    private RegistrationVM validViewModel() {
        RegistrationVM viewModel = new RegistrationVM();
        viewModel.setLastName(DOE);
        viewModel.setFirstName(JANE);
        viewModel.setCongressId(congress.getId());
        return viewModel;
    }
}
