package hu.congressline.pcs.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import hu.congressline.pcs.domain.BankAccount;
import hu.congressline.pcs.domain.Congress;
import hu.congressline.pcs.domain.Country;
import hu.congressline.pcs.domain.Currency;
import hu.congressline.pcs.domain.OnlineRegConfig;
import hu.congressline.pcs.domain.User;
import hu.congressline.pcs.repository.BankAccountRepository;
import hu.congressline.pcs.repository.CongressRepository;
import hu.congressline.pcs.repository.CountryRepository;
import hu.congressline.pcs.repository.OnlineRegConfigRepository;
import hu.congressline.pcs.repository.OnlineRegCustomQuestionRepository;
import hu.congressline.pcs.repository.OnlineRegDiscountCodeRepository;
import hu.congressline.pcs.repository.OptionalServiceRepository;
import hu.congressline.pcs.repository.OptionalTextRepository;
import hu.congressline.pcs.repository.RegistrationTypeRepository;
import hu.congressline.pcs.repository.UserRepository;
import hu.congressline.pcs.repository.WorkplaceRepository;
import hu.congressline.pcs.service.dto.OnlineRegConfigDTO;
import hu.congressline.pcs.web.rest.vm.CongressVM;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CongressServiceTest {

    private static final Long CONGRESS_ID = 42L;
    private static final String RENAMED_CONGRESS = "Renamed Congress";
    private static final String UNKNOWN_MEETING_CODE = "UNKNOWN";
    private static final String COLOR_CODE = "#fff";

    @Mock
    private CongressRepository congressRepository;
    @Mock
    private CongressHotelService congressHotelService;
    @Mock
    private OnlineRegConfigRepository onlineRegConfigRepository;
    @Mock
    private OnlineRegCustomQuestionRepository onlineRegCustomQuestionRepository;
    @Mock
    private OnlineRegDiscountCodeRepository onlineRegDiscountCodeRepository;
    @Mock
    private BankAccountRepository bankAccountRepository;
    @Mock
    private CurrencyService currencyService;
    @Mock
    private CountryRepository countryRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private RegistrationTypeRepository registrationTypeRepository;
    @Mock
    private OptionalServiceRepository optionalServiceRepository;
    @Mock
    private OptionalTextRepository optionalTextRepository;
    @Mock
    private WorkplaceRepository workplaceRepository;

    private CongressService congressService;

    @BeforeEach
    void setUp() {
        congressService = new CongressService(congressRepository, congressHotelService, onlineRegConfigRepository, onlineRegCustomQuestionRepository,
            onlineRegDiscountCodeRepository, bankAccountRepository, currencyService, countryRepository, userRepository, registrationTypeRepository,
            optionalServiceRepository, workplaceRepository, optionalTextRepository);
    }

    private CongressVM baseViewModel() {
        CongressVM viewModel = new CongressVM();
        viewModel.setMeetingCode("CONG-1");
        viewModel.setName("Congress 1");
        return viewModel;
    }

    @Test
    void persist_resolvesCurrenciesOnlineRegCurrenciesAndBankAccounts() {
        CongressVM viewModel = baseViewModel();
        viewModel.setCurrencyIds(Set.of(1L));
        viewModel.setOnlineRegCurrencyIds(Set.of(2L));
        viewModel.setBankAccountIds(Set.of(3L));

        Currency currency = new Currency();
        currency.setId(1L);
        Currency onlineRegCurrency = new Currency();
        onlineRegCurrency.setId(2L);
        BankAccount bankAccount = new BankAccount();
        bankAccount.setId(3L);

        when(currencyService.getAllByIds(Set.of(1L))).thenReturn(Set.of(currency));
        when(currencyService.getAllByIds(Set.of(2L))).thenReturn(Set.of(onlineRegCurrency));
        when(bankAccountRepository.findAllById(Set.of(3L))).thenReturn(List.of(bankAccount));
        when(congressRepository.save(any(Congress.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Congress result = congressService.persist(viewModel);

        assertThat(result.getCurrencies()).containsExactly(currency);
        assertThat(result.getOnlineRegCurrencies()).containsExactly(onlineRegCurrency);
        assertThat(result.getBankAccounts()).containsExactly(bankAccount);
        assertThat(result.getUuid()).isNotBlank();
        verify(onlineRegConfigRepository).save(any(OnlineRegConfig.class));
    }

    @Test
    void persist_withoutMigrateCongressId_createsFreshOnlineRegConfig() {
        CongressVM viewModel = baseViewModel();
        when(congressRepository.save(any(Congress.class))).thenAnswer(invocation -> invocation.getArgument(0));

        congressService.persist(viewModel);

        verify(onlineRegConfigRepository, never()).findOneByCongressId(any());
    }

    @Test
    void persist_withMigrateCongressId_copiesExistingOnlineRegConfig() {
        CongressVM viewModel = baseViewModel();
        viewModel.setMigrateCongressId(99L);
        OnlineRegConfig existingConfig = new OnlineRegConfig();
        when(onlineRegConfigRepository.findOneByCongressId(99L)).thenReturn(Optional.of(existingConfig));
        when(congressRepository.save(any(Congress.class))).thenAnswer(invocation -> invocation.getArgument(0));

        congressService.persist(viewModel);

        verify(onlineRegConfigRepository).findOneByCongressId(99L);
        verify(onlineRegConfigRepository).save(any(OnlineRegConfig.class));
    }

    @Test
    void persist_withMigrateCongressId_whenConfigNotFound_throws() {
        CongressVM viewModel = baseViewModel();
        viewModel.setMigrateCongressId(99L);
        when(onlineRegConfigRepository.findOneByCongressId(99L)).thenReturn(Optional.empty());
        when(congressRepository.save(any(Congress.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThrows(IllegalArgumentException.class, () -> congressService.persist(viewModel));
    }

    @Test
    void persist_withDefaultCountryId_resolvesCountry() {
        CongressVM viewModel = baseViewModel();
        viewModel.setDefaultCountryId(5L);
        Country country = new Country();
        country.setId(5L);
        when(countryRepository.findById(5L)).thenReturn(Optional.of(country));
        when(congressRepository.save(any(Congress.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Congress result = congressService.persist(viewModel);

        assertThat(result.getDefaultCountry()).isEqualTo(country);
    }

    @Test
    void update_resolvesCurrenciesAndBankAccountsAndAppliesChanges() {
        Congress existing = new Congress();
        existing.setId(CONGRESS_ID);
        when(congressRepository.findById(CONGRESS_ID)).thenReturn(Optional.of(existing));

        CongressVM viewModel = baseViewModel();
        viewModel.setId(CONGRESS_ID);
        viewModel.setName(RENAMED_CONGRESS);
        when(congressRepository.save(any(Congress.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Congress result = congressService.update(viewModel);

        assertThat(result.getName()).isEqualTo(RENAMED_CONGRESS);
        assertThat(result.getCurrencies()).isEmpty();
        assertThat(result.getBankAccounts()).isEmpty();
    }

    @Test
    void getById_whenNotFound_throwsIllegalArgumentException() {
        when(congressRepository.findById(CONGRESS_ID)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> congressService.getById(CONGRESS_ID));
    }

    @Test
    void getEagerById_whenNotFound_throwsIllegalArgumentException() {
        when(congressRepository.findOneEagerlyById(CONGRESS_ID)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> congressService.getEagerById(CONGRESS_ID));
    }

    @Test
    void getEagerById_whenFound_returnsCongress() {
        Congress congress = new Congress();
        congress.setId(CONGRESS_ID);
        when(congressRepository.findOneEagerlyById(CONGRESS_ID)).thenReturn(Optional.of(congress));

        assertThat(congressService.getEagerById(CONGRESS_ID)).isEqualTo(congress);
    }

    @Test
    void getByMeetingCode_whenNotFound_throwsIllegalArgumentException() {
        when(congressRepository.findOneByMeetingCode(UNKNOWN_MEETING_CODE)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> congressService.getByMeetingCode(UNKNOWN_MEETING_CODE));
    }

    @Test
    void delete_cascadesToAllRelatedRepositoriesAndUnlinksUsers() {
        User user = new User();
        Congress congress = new Congress();
        congress.setId(CONGRESS_ID);
        Set<Congress> userCongresses = new HashSet<>();
        userCongresses.add(congress);
        user.setCongresses(userCongresses);
        when(userRepository.findAllEagerlyByCongressId(CONGRESS_ID)).thenReturn(List.of(user));

        congressService.delete(CONGRESS_ID);

        verify(registrationTypeRepository).deleteAllByCongressId(CONGRESS_ID);
        verify(congressHotelService).deleteByCongressId(CONGRESS_ID);
        verify(optionalServiceRepository).deleteAllByCongressId(CONGRESS_ID);
        verify(workplaceRepository).deleteAllByCongressId(CONGRESS_ID);
        verify(onlineRegDiscountCodeRepository).deleteAllByCongressId(CONGRESS_ID);
        verify(onlineRegCustomQuestionRepository).deleteAllByCongressId(CONGRESS_ID);
        verify(onlineRegConfigRepository).deleteAllByCongressId(CONGRESS_ID);
        verify(userRepository).save(user);
        assertThat(user.getCongresses()).isEmpty();
        verify(congressRepository).deleteById(CONGRESS_ID);
    }

    @Test
    void delete_whenUserHasOtherCongresses_doesNotResaveUnaffectedUsers() {
        User user = new User();
        Congress otherCongress = new Congress();
        otherCongress.setId(1L);
        user.setCongresses(new HashSet<>(Set.of(otherCongress)));
        when(userRepository.findAllEagerlyByCongressId(CONGRESS_ID)).thenReturn(List.of(user));

        congressService.delete(CONGRESS_ID);

        verify(userRepository, never()).save(user);
    }

    @Test
    void getConfigByCongressId_whenNotFound_throwsIllegalArgumentException() {
        when(onlineRegConfigRepository.findOneByCongressId(CONGRESS_ID)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> congressService.getConfigByCongressId(CONGRESS_ID));
    }

    @Test
    void saveOnlineRegConfig_appliesViewModelFieldsAndPersists() {
        OnlineRegConfig existingConfig = new OnlineRegConfig();
        when(onlineRegConfigRepository.findOneByCongressId(CONGRESS_ID)).thenReturn(Optional.of(existingConfig));
        when(onlineRegConfigRepository.save(any(OnlineRegConfig.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OnlineRegConfigDTO viewModel = new OnlineRegConfigDTO();
        viewModel.setCongressId(CONGRESS_ID);
        viewModel.setClosed(true);
        viewModel.setNoPaymentRequired(true);
        viewModel.setColorCode(COLOR_CODE);

        OnlineRegConfig result = congressService.saveOnlineRegConfig(viewModel);

        assertThat(result.getClosed()).isTrue();
        assertThat(result.getNoPaymentRequired()).isTrue();
        assertThat(result.getColorCode()).isEqualTo(COLOR_CODE);
    }

    @Test
    void getOnlineRegCurrenciesByCongressId_whenFound_returnsOnlineRegCurrencies() {
        Congress congress = new Congress();
        Currency currency = new Currency();
        congress.setOnlineRegCurrencies(new HashSet<>(Set.of(currency)));
        when(congressRepository.findOneEagerlyById(CONGRESS_ID)).thenReturn(Optional.of(congress));

        assertThat(congressService.getOnlineRegCurrenciesByCongressId(CONGRESS_ID)).containsExactly(currency);
    }

    @Test
    void getOnlineRegCurrenciesByCongressId_whenNotFound_throwsIllegalArgumentException() {
        when(congressRepository.findOneEagerlyById(CONGRESS_ID)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> congressService.getOnlineRegCurrenciesByCongressId(CONGRESS_ID));
    }
}
