package hu.congressline.pcs.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import hu.congressline.pcs.domain.Congress;
import hu.congressline.pcs.domain.Currency;
import hu.congressline.pcs.domain.RegistrationRegistrationType;
import hu.congressline.pcs.domain.RegistrationType;
import hu.congressline.pcs.repository.CurrencyRepository;
import hu.congressline.pcs.repository.RegistrationRegistrationTypeRepository;
import hu.congressline.pcs.repository.RegistrationTypeRepository;
import hu.congressline.pcs.repository.VatInfoRepository;
import hu.congressline.pcs.web.rest.vm.RegistrationTypeVM;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RegistrationTypeServiceTest {

    private static final Long CONGRESS_ID = 3L;
    private static final String REG_CODE = "REG1";
    private static final String REG_NAME = "Main registration";

    @Mock
    private RegistrationRegistrationTypeRepository rrtRepository;
    @Mock
    private RegistrationTypeRepository repository;
    @Mock
    private RegistrationRegistrationTypeService rrtService;
    @Mock
    private CongressService congressService;
    @Mock
    private VatInfoRepository vatInfoRepository;
    @Mock
    private CurrencyRepository currencyRepository;

    private RegistrationTypeService registrationTypeService;

    @BeforeEach
    void setUp() {
        registrationTypeService = new RegistrationTypeService(rrtRepository, repository, rrtService, congressService, vatInfoRepository, currencyRepository);
    }

    @Test
    void save_entityWithoutId_doesNotRecalculateRegFee() {
        RegistrationType registrationType = new RegistrationType();
        when(repository.save(registrationType)).thenReturn(registrationType);

        registrationTypeService.save(registrationType);

        verify(rrtRepository, never()).findAllByRegistrationTypeId(any());
    }

    @Test
    void save_entityWithId_recalculatesRegFeeForAllAssociatedRrts() {
        RegistrationType registrationType = new RegistrationType();
        registrationType.setId(9L);
        when(repository.save(registrationType)).thenReturn(registrationType);

        RegistrationRegistrationType rrt = new RegistrationRegistrationType();
        rrt.setRegFee(BigDecimal.TEN);
        when(rrtRepository.findAllByRegistrationTypeId(9L)).thenReturn(List.of(rrt));

        registrationTypeService.save(registrationType);

        assertThat(rrt.getRegFee()).isNull();
        verify(rrtService).calculateRegFee(rrt);
        verify(rrtService).save(List.of(rrt));
    }

    @Test
    void save_fromViewModel_whenNew_resolvesVatInfoCurrencyAndCongress() {
        RegistrationTypeVM viewModel = new RegistrationTypeVM();
        viewModel.setCode(REG_CODE);
        viewModel.setName(REG_NAME);
        viewModel.setFirstRegFee(BigDecimal.TEN);
        viewModel.setVatInfoId(1L);
        viewModel.setCurrencyId(2L);
        viewModel.setCongressId(CONGRESS_ID);

        Congress congress = new Congress();
        congress.setId(CONGRESS_ID);
        when(congressService.getById(CONGRESS_ID)).thenReturn(congress);
        when(repository.save(any(RegistrationType.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RegistrationType result = registrationTypeService.save(viewModel);

        assertThat(result.getCongress()).isEqualTo(congress);
        assertThat(result.getCode()).isEqualTo(REG_CODE);
    }

    @Test
    void save_fromViewModel_whenUpdatingExisting_doesNotLookUpCongressAgain() {
        Congress congress = new Congress();
        congress.setId(CONGRESS_ID);
        RegistrationType existing = new RegistrationType();
        existing.setId(20L);
        existing.setCongress(congress);
        when(repository.findById(20L)).thenReturn(Optional.of(existing));
        when(repository.save(any(RegistrationType.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RegistrationTypeVM viewModel = new RegistrationTypeVM();
        viewModel.setId(20L);
        viewModel.setCode(REG_CODE);
        viewModel.setName(REG_NAME);
        viewModel.setFirstRegFee(BigDecimal.TEN);
        viewModel.setCongressId(CONGRESS_ID);

        registrationTypeService.save(viewModel);

        verify(congressService, never()).getById(any());
    }

    @Test
    void findByCongressId_sortsResultsByName() {
        RegistrationType regB = new RegistrationType();
        regB.setName("B registration");
        RegistrationType regA = new RegistrationType();
        regA.setName("A registration");
        when(repository.findByCongressId(CONGRESS_ID)).thenReturn(new ArrayList<>(List.of(regB, regA)));

        List<RegistrationType> result = registrationTypeService.findByCongressId(CONGRESS_ID);

        assertThat(result).containsExactly(regA, regB);
    }

    @Test
    void getById_whenNotFound_throwsIllegalArgumentException() {
        when(repository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> registrationTypeService.getById(404L));
    }

    @Test
    void migrate_whenToCongressNotFound_throws() {
        when(congressService.getById(99L)).thenThrow(new IllegalArgumentException("Congress not found by id: 99"));

        assertThrows(IllegalArgumentException.class, () -> registrationTypeService.migrate(1L, 99L));
    }

    @Test
    void migrate_onlyCopiesRegistrationTypesWithMatchingCurrency() {
        Currency huf = new Currency();
        huf.setId(1L);
        Currency usd = new Currency();
        usd.setId(2L);

        Congress toCongress = new Congress();
        toCongress.setId(99L);
        toCongress.setCurrencies(new HashSet<>(Set.of(huf)));
        when(congressService.getById(99L)).thenReturn(toCongress);

        RegistrationType matching = new RegistrationType();
        matching.setCurrency(huf);
        RegistrationType nonMatching = new RegistrationType();
        nonMatching.setCurrency(usd);
        when(repository.findByCongressId(1L)).thenReturn(List.of(matching, nonMatching));

        registrationTypeService.migrate(1L, 99L);

        verify(repository, times(1)).save(any(RegistrationType.class));
    }
}
