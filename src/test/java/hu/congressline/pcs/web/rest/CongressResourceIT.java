package hu.congressline.pcs.web.rest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import hu.congressline.pcs.IntegrationTest;
import hu.congressline.pcs.domain.BankAccount;
import hu.congressline.pcs.domain.Currency;
import hu.congressline.pcs.repository.BankAccountRepository;
import hu.congressline.pcs.repository.CurrencyRepository;
import hu.congressline.pcs.web.rest.vm.CongressVM;
import tools.jackson.databind.ObjectMapper;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Also verifies that {@code create}/{@code update}/{@code getBy}/{@code getAll} - which build
 * {@code CongressDTO} directly in the controller after the transactional service method returns -
 * do not throw {@code LazyInitializationException} under {@code open-in-view: false}, unlike the
 * bug previously found and fixed in {@code GroupDiscountPaymentResource}.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser
class CongressResourceIT {

    private static final AtomicLong UNIQUE_SUFFIX = new AtomicLong();
    private static final String CONGRESSES_PATH = "/api/congresses";
    private static final String JSON_PATH_NAME = "$.name";
    private static final String CONGRESS_NAME = "Spring Conference";
    private static final String UPDATED_NAME = "Updated Spring Conference";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CurrencyRepository currencyRepository;

    @Autowired
    private BankAccountRepository bankAccountRepository;

    private Currency currency;
    private BankAccount bankAccount;
    private String meetingCode;

    @BeforeEach
    void setUp() {
        currency = new Currency();
        currency.setCurrency("HUF");
        currency = currencyRepository.save(currency);

        bankAccount = new BankAccount();
        bankAccount.setName("Main account");
        bankAccount.setBankName("OTP Bank");
        bankAccount.setBankAddress("1051 Budapest, Nador utca 16.");
        bankAccount.setBankAccount("11111111-22222222-33333333");
        bankAccount.setCurrency(currency);
        bankAccount = bankAccountRepository.save(bankAccount);

        meetingCode = "CNG-" + UNIQUE_SUFFIX.incrementAndGet();
    }

    @Test
    void create_withCurrenciesAndBankAccounts_returns201WithoutLazyInitializationException() throws Exception {
        mockMvc.perform(post(CONGRESSES_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validViewModel())))
            .andExpect(status().isCreated())
            .andExpect(jsonPath(JSON_PATH_NAME).value(CONGRESS_NAME))
            .andExpect(jsonPath("$.currencies").isArray())
            .andExpect(jsonPath("$.bankAccounts").isArray());
    }

    @Test
    void update_withExistingId_returns200WithoutLazyInitializationException() throws Exception {
        Long id = createPersistedCongress();

        CongressVM viewModel = validViewModel();
        viewModel.setId(id);
        viewModel.setName(UPDATED_NAME);

        mockMvc.perform(put(CONGRESSES_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(viewModel)))
            .andExpect(status().isOk())
            .andExpect(jsonPath(JSON_PATH_NAME).value(UPDATED_NAME));
    }

    @Test
    void getBy_whenFound_returns200WithoutLazyInitializationException() throws Exception {
        Long id = createPersistedCongress();

        mockMvc.perform(get(CONGRESSES_PATH + "/" + id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(id))
            .andExpect(jsonPath("$.currencies[0].id").value(currency.getId()))
            .andExpect(jsonPath("$.bankAccounts[0].id").value(bankAccount.getId()));
    }

    @Test
    void getBy_whenNotFound_returns404() throws Exception {
        mockMvc.perform(get(CONGRESSES_PATH + "/999999"))
            .andExpect(status().isNotFound());
    }

    @Test
    void getAll_returnsPersistedCongressesWithoutLazyInitializationException() throws Exception {
        createPersistedCongress();

        mockMvc.perform(get(CONGRESSES_PATH))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray());
    }

    @Test
    void create_whenViewModelAlreadyHasId_returns400() throws Exception {
        CongressVM viewModel = validViewModel();
        viewModel.setId(1L);

        mockMvc.perform(post(CONGRESSES_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(viewModel)))
            .andExpect(status().isBadRequest());
    }

    private Long createPersistedCongress() throws Exception {
        String response = mockMvc.perform(post(CONGRESSES_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validViewModel())))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private CongressVM validViewModel() {
        CongressVM viewModel = new CongressVM();
        viewModel.setMeetingCode(meetingCode);
        viewModel.setName(CONGRESS_NAME);
        viewModel.setStartDate(LocalDate.now());
        viewModel.setEndDate(LocalDate.now().plusDays(3));
        viewModel.setCurrencyIds(Set.of(currency.getId()));
        viewModel.setBankAccountIds(Set.of(bankAccount.getId()));
        return viewModel;
    }
}
