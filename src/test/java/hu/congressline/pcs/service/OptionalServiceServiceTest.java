package hu.congressline.pcs.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import hu.congressline.pcs.domain.Congress;
import hu.congressline.pcs.domain.Currency;
import hu.congressline.pcs.domain.OptionalService;
import hu.congressline.pcs.repository.CurrencyRepository;
import hu.congressline.pcs.repository.OptionalServiceRepository;
import hu.congressline.pcs.repository.VatInfoRepository;
import hu.congressline.pcs.web.rest.vm.OptionalServiceVM;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OptionalServiceServiceTest {

    private static final Long CONGRESS_ID = 3L;
    private static final String SERVICE_NAME = "Gala dinner";
    private static final String SERVICE_CODE = "GALA";

    @Mock
    private OptionalServiceRepository repository;
    @Mock
    private VatInfoRepository vatInfoRepository;
    @Mock
    private CurrencyRepository currencyRepository;
    @Mock
    private CongressService congressService;

    private OptionalServiceService optionalServiceService;

    @BeforeEach
    void setUp() {
        optionalServiceService = new OptionalServiceService(repository, vatInfoRepository, currencyRepository, congressService);
    }

    @Test
    void save_fromViewModel_whenNew_resolvesCongress() {
        OptionalServiceVM viewModel = new OptionalServiceVM();
        viewModel.setCode(SERVICE_CODE);
        viewModel.setName(SERVICE_NAME);
        viewModel.setPrice(BigDecimal.TEN);
        viewModel.setMaxPerson(100);
        viewModel.setCongressId(CONGRESS_ID);

        Congress congress = new Congress();
        congress.setId(CONGRESS_ID);
        when(congressService.getById(CONGRESS_ID)).thenReturn(congress);
        when(repository.save(any(OptionalService.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OptionalService result = optionalServiceService.save(viewModel);

        assertThat(result.getCongress()).isEqualTo(congress);
        assertThat(result.getName()).isEqualTo(SERVICE_NAME);
    }

    @Test
    void save_fromViewModel_whenUpdatingExisting_doesNotLookUpCongressAgain() {
        Congress congress = new Congress();
        congress.setId(CONGRESS_ID);
        OptionalService existing = new OptionalService();
        existing.setId(20L);
        existing.setCongress(congress);
        when(repository.findById(20L)).thenReturn(Optional.of(existing));
        when(repository.save(any(OptionalService.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OptionalServiceVM viewModel = new OptionalServiceVM();
        viewModel.setId(20L);
        viewModel.setCode(SERVICE_CODE);
        viewModel.setName(SERVICE_NAME);
        viewModel.setPrice(BigDecimal.TEN);
        viewModel.setMaxPerson(100);
        viewModel.setCongressId(CONGRESS_ID);

        optionalServiceService.save(viewModel);

        verify(congressService, never()).getById(any());
    }

    @Test
    void getById_whenNotFound_throwsIllegalArgumentException() {
        when(repository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> optionalServiceService.getById(404L));
    }

    @Test
    void findByCongressId_delegatesToRepository() {
        List<OptionalService> expected = List.of(new OptionalService());
        when(repository.findByCongressIdOrderByName(CONGRESS_ID)).thenReturn(expected);

        assertThat(optionalServiceService.findByCongressId(CONGRESS_ID)).isEqualTo(expected);
    }

    @Test
    void delete_delegatesToRepository() {
        optionalServiceService.delete(5L);

        verify(repository).deleteById(5L);
    }

    @Test
    void migrate_onlyCopiesOptionalServicesWithMatchingCurrency() {
        Currency huf = new Currency();
        huf.setId(1L);
        Currency usd = new Currency();
        usd.setId(2L);

        Congress toCongress = new Congress();
        toCongress.setId(99L);
        toCongress.setCurrencies(new HashSet<>(Set.of(huf)));
        when(congressService.getById(99L)).thenReturn(toCongress);

        OptionalService matching = new OptionalService();
        matching.setCurrency(huf);
        OptionalService nonMatching = new OptionalService();
        nonMatching.setCurrency(usd);
        when(repository.findByCongressIdOrderByName(1L)).thenReturn(List.of(matching, nonMatching));

        optionalServiceService.migrate(1L, 99L);

        verify(repository, times(1)).save(any(OptionalService.class));
    }
}
