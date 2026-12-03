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
import hu.congressline.pcs.domain.Currency;
import hu.congressline.pcs.domain.PayingGroup;
import hu.congressline.pcs.domain.enumeration.ChargeableItemType;
import hu.congressline.pcs.repository.CongressRepository;
import hu.congressline.pcs.repository.CurrencyRepository;
import hu.congressline.pcs.repository.GroupDiscountPaymentRepository;
import hu.congressline.pcs.repository.PayingGroupRepository;
import hu.congressline.pcs.web.rest.vm.GroupDiscountPaymentVM;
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
class GroupDiscountPaymentResourceIT {

    private static final AtomicLong UNIQUE_SUFFIX = new AtomicLong();
    private static final String PAYMENTS_PATH = "/api/group-discount-payments";
    private static final String JSON_PATH_AMOUNT = "$.amount";
    private static final BigDecimal AMOUNT = new BigDecimal("1500");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CurrencyRepository currencyRepository;

    @Autowired
    private CongressRepository congressRepository;

    @Autowired
    private PayingGroupRepository payingGroupRepository;

    @Autowired
    private GroupDiscountPaymentRepository groupDiscountPaymentRepository;

    private Currency currency;
    private Congress congress;
    private PayingGroup payingGroup;

    @BeforeEach
    void setUp() {
        currency = new Currency();
        currency.setCurrency("HUF");
        currency = currencyRepository.save(currency);

        long suffix = UNIQUE_SUFFIX.incrementAndGet();
        congress = new Congress();
        congress.setMeetingCode("GDP-" + suffix);
        congress.setUuid("gdp-uuid-" + suffix);
        congress.setName("Test Congress " + suffix);
        congress.setStartDate(LocalDate.now());
        congress.setEndDate(LocalDate.now().plusDays(3));
        congress = congressRepository.save(congress);

        payingGroup = new PayingGroup();
        payingGroup.setName("Sponsor Kft.");
        payingGroup.setCurrency(currency);
        payingGroup.setCongress(congress);
        payingGroup = payingGroupRepository.save(payingGroup);
    }

    @Test
    void create_withValidViewModel_returns201AndPersists() throws Exception {
        mockMvc.perform(post(PAYMENTS_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validViewModel())))
            .andExpect(status().isCreated())
            .andExpect(jsonPath(JSON_PATH_AMOUNT).value(1500.0));

        assertThat(groupDiscountPaymentRepository.findByPayingGroupIdOrderByDateOfPaymentDesc(payingGroup.getId())).hasSize(1);
    }

    @Test
    void create_whenViewModelAlreadyHasId_returns400() throws Exception {
        GroupDiscountPaymentVM viewModel = validViewModel();
        viewModel.setId(1L);

        mockMvc.perform(post(PAYMENTS_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(viewModel)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void update_withExistingId_returns200AndUpdatesAmount() throws Exception {
        Long id = createPersistedPayment();

        GroupDiscountPaymentVM viewModel = validViewModel();
        viewModel.setId(id);
        viewModel.setAmount(new BigDecimal("2000"));

        mockMvc.perform(put(PAYMENTS_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(viewModel)))
            .andExpect(status().isOk())
            .andExpect(jsonPath(JSON_PATH_AMOUNT).value(2000.0));
    }

    @Test
    void getById_whenFound_returns200() throws Exception {
        Long id = createPersistedPayment();

        mockMvc.perform(get(PAYMENTS_PATH + "/" + id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(id));
    }

    @Test
    void getById_whenNotFound_returns404() throws Exception {
        mockMvc.perform(get(PAYMENTS_PATH + "/999999"))
            .andExpect(status().isNotFound());
    }

    @Test
    void delete_whenFound_removesPayment() throws Exception {
        Long id = createPersistedPayment();

        mockMvc.perform(delete(PAYMENTS_PATH + "/" + id).with(csrf()))
            .andExpect(status().isOk());

        assertThat(groupDiscountPaymentRepository.findById(id)).isEmpty();
    }

    private Long createPersistedPayment() throws Exception {
        String response = mockMvc.perform(post(PAYMENTS_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validViewModel())))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private GroupDiscountPaymentVM validViewModel() {
        GroupDiscountPaymentVM viewModel = new GroupDiscountPaymentVM();
        viewModel.setPaymentType(ChargeableItemType.REGISTRATION);
        viewModel.setPayingGroupId(payingGroup.getId());
        viewModel.setDateOfPayment(LocalDate.now());
        viewModel.setAmount(AMOUNT);
        viewModel.setCurrencyId(currency.getId());
        viewModel.setCongressId(congress.getId());
        return viewModel;
    }
}
