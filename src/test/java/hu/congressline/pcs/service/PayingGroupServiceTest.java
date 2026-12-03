package hu.congressline.pcs.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Optional;

import hu.congressline.pcs.domain.Congress;
import hu.congressline.pcs.domain.Country;
import hu.congressline.pcs.domain.Currency;
import hu.congressline.pcs.domain.PayingGroup;
import hu.congressline.pcs.repository.CountryRepository;
import hu.congressline.pcs.repository.CurrencyRepository;
import hu.congressline.pcs.repository.PayingGroupItemRepository;
import hu.congressline.pcs.repository.PayingGroupRepository;
import hu.congressline.pcs.web.rest.vm.PayingGroupVM;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PayingGroupServiceTest {

    private static final String GROUP_NAME = "Sponsor Kft.";

    @Mock
    private PayingGroupItemRepository payingGroupItemRepository;
    @Mock
    private PayingGroupRepository repository;
    @Mock
    private CountryRepository countryRepository;
    @Mock
    private CurrencyRepository currencyRepository;
    @Mock
    private CongressService congressService;

    @InjectMocks
    private PayingGroupService payingGroupService;

    @Test
    void save_fromViewModel_whenNew_resolvesCountryCurrencyAndCongress() {
        PayingGroupVM viewModel = new PayingGroupVM();
        viewModel.setName(GROUP_NAME);
        viewModel.setCountryId(1L);
        viewModel.setCurrencyId(2L);
        viewModel.setCongressId(3L);

        Country country = new Country();
        country.setId(1L);
        Currency currency = new Currency();
        currency.setId(2L);
        Congress congress = new Congress();
        congress.setId(3L);
        when(countryRepository.findById(1L)).thenReturn(Optional.of(country));
        when(currencyRepository.findById(2L)).thenReturn(Optional.of(currency));
        when(congressService.getById(3L)).thenReturn(congress);
        when(repository.save(any(PayingGroup.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PayingGroup result = payingGroupService.save(viewModel);

        assertThat(result.getName()).isEqualTo(GROUP_NAME);
        assertThat(result.getCountry()).isEqualTo(country);
        assertThat(result.getCurrency()).isEqualTo(currency);
        assertThat(result.getCongress()).isEqualTo(congress);
    }

    @Test
    void save_fromViewModel_whenUpdatingExisting_doesNotLookUpCongressAgain() {
        Congress congress = new Congress();
        congress.setId(3L);
        PayingGroup existing = new PayingGroup();
        existing.setId(10L);
        existing.setCongress(congress);
        when(repository.findById(10L)).thenReturn(Optional.of(existing));
        when(repository.save(any(PayingGroup.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PayingGroupVM viewModel = new PayingGroupVM();
        viewModel.setId(10L);
        viewModel.setName(GROUP_NAME);
        viewModel.setCongressId(3L);

        payingGroupService.save(viewModel);

        verify(congressService, never()).getById(any());
    }

    @Test
    void getById_whenNotFound_throwsIllegalArgumentException() {
        when(repository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> payingGroupService.getById(404L));
    }

    @Test
    void delete_cascadesToPayingGroupItemsThenDeletesTheGroupItself() {
        payingGroupService.delete(5L);

        verify(payingGroupItemRepository).deleteAllByPayingGroupId(5L);
        verify(repository).deleteById(5L);
    }

    @Test
    void findAllForCongressId_delegatesToRepository() {
        List<PayingGroup> expected = List.of(new PayingGroup());
        when(repository.findByCongressIdOrderByName(3L)).thenReturn(expected);

        assertThat(payingGroupService.findAllForCongressId(3L)).isEqualTo(expected);
    }
}
