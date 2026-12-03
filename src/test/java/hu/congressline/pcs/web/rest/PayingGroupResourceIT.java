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
import hu.congressline.pcs.domain.Currency;
import hu.congressline.pcs.repository.CongressRepository;
import hu.congressline.pcs.repository.CountryRepository;
import hu.congressline.pcs.repository.CurrencyRepository;
import hu.congressline.pcs.repository.PayingGroupRepository;
import hu.congressline.pcs.web.rest.vm.PayingGroupVM;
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
class PayingGroupResourceIT {

    private static final AtomicLong UNIQUE_SUFFIX = new AtomicLong();
    private static final String PAYING_GROUPS_PATH = "/api/paying-groups";
    private static final String JSON_PATH_NAME = "$.name";
    private static final String GROUP_NAME = "Sponsor Kft.";
    private static final String UPDATED_NAME = "Updated Sponsor Kft.";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CountryRepository countryRepository;

    @Autowired
    private CurrencyRepository currencyRepository;

    @Autowired
    private CongressRepository congressRepository;

    @Autowired
    private PayingGroupRepository payingGroupRepository;

    private Country country;
    private Currency currency;
    private Congress congress;

    @BeforeEach
    void setUp() {
        country = new Country();
        country.setCode("HU");
        country.setName("Hungary");
        country = countryRepository.save(country);

        currency = new Currency();
        currency.setCurrency("HUF");
        currency = currencyRepository.save(currency);

        long suffix = UNIQUE_SUFFIX.incrementAndGet();
        congress = new Congress();
        congress.setMeetingCode("PG-" + suffix);
        congress.setUuid("pg-uuid-" + suffix);
        congress.setName("Test Congress " + suffix);
        congress.setStartDate(LocalDate.now());
        congress.setEndDate(LocalDate.now().plusDays(3));
        congress = congressRepository.save(congress);
    }

    @Test
    void create_withValidViewModel_returns201AndPersists() throws Exception {
        mockMvc.perform(post(PAYING_GROUPS_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validViewModel())))
            .andExpect(status().isCreated())
            .andExpect(jsonPath(JSON_PATH_NAME).value(GROUP_NAME));

        assertThat(payingGroupRepository.findByCongressIdOrderByName(congress.getId())).hasSize(1);
    }

    @Test
    void create_whenViewModelAlreadyHasId_returns400() throws Exception {
        PayingGroupVM viewModel = validViewModel();
        viewModel.setId(1L);

        mockMvc.perform(post(PAYING_GROUPS_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(viewModel)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void update_withExistingId_returns200AndUpdatesName() throws Exception {
        Long id = createPersistedPayingGroup();

        PayingGroupVM viewModel = validViewModel();
        viewModel.setId(id);
        viewModel.setName(UPDATED_NAME);

        mockMvc.perform(put(PAYING_GROUPS_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(viewModel)))
            .andExpect(status().isOk())
            .andExpect(jsonPath(JSON_PATH_NAME).value(UPDATED_NAME));
    }

    @Test
    void getById_whenFound_returns200() throws Exception {
        Long id = createPersistedPayingGroup();

        mockMvc.perform(get(PAYING_GROUPS_PATH + "/" + id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(id));
    }

    @Test
    void getById_whenNotFound_returns404() throws Exception {
        mockMvc.perform(get(PAYING_GROUPS_PATH + "/999999"))
            .andExpect(status().isNotFound());
    }

    @Test
    void delete_whenFound_removesPayingGroup() throws Exception {
        Long id = createPersistedPayingGroup();

        mockMvc.perform(delete(PAYING_GROUPS_PATH + "/" + id).with(csrf()))
            .andExpect(status().isOk());

        assertThat(payingGroupRepository.findById(id)).isEmpty();
    }

    private Long createPersistedPayingGroup() throws Exception {
        String response = mockMvc.perform(post(PAYING_GROUPS_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validViewModel())))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private PayingGroupVM validViewModel() {
        PayingGroupVM viewModel = new PayingGroupVM();
        viewModel.setName(GROUP_NAME);
        viewModel.setCountryId(country.getId());
        viewModel.setCurrencyId(currency.getId());
        viewModel.setCongressId(congress.getId());
        return viewModel;
    }
}
