package hu.congressline.pcs.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import hu.congressline.pcs.domain.Congress;
import hu.congressline.pcs.domain.Currency;
import hu.congressline.pcs.domain.MiscService;
import hu.congressline.pcs.domain.VatInfo;
import hu.congressline.pcs.repository.CurrencyRepository;
import hu.congressline.pcs.repository.MiscServiceRepository;
import hu.congressline.pcs.repository.VatInfoRepository;
import hu.congressline.pcs.web.rest.vm.MiscServiceVM;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MiscServiceServiceTest {

    private static final String SERVICE_NAME = "Exhibition space";
    private static final String MEASURE = "m2";
    private static final BigDecimal PRICE = new BigDecimal("1000");

    @Mock
    private MiscServiceRepository repository;
    @Mock
    private VatInfoRepository vatInfoRepository;
    @Mock
    private CurrencyRepository currencyRepository;
    @Mock
    private CongressService congressService;

    @InjectMocks
    private MiscServiceService miscServiceService;

    @Test
    void save_fromViewModel_whenNew_resolvesVatInfoCurrencyAndCongress() {
        MiscServiceVM viewModel = new MiscServiceVM();
        viewModel.setName(SERVICE_NAME);
        viewModel.setMeasure(MEASURE);
        viewModel.setPrice(PRICE);
        viewModel.setVatInfoId(1L);
        viewModel.setCurrencyId(2L);
        viewModel.setCongressId(3L);

        VatInfo vatInfo = new VatInfo();
        vatInfo.setId(1L);
        Currency currency = new Currency();
        currency.setId(2L);
        Congress congress = new Congress();
        congress.setId(3L);
        when(vatInfoRepository.findById(1L)).thenReturn(Optional.of(vatInfo));
        when(currencyRepository.findById(2L)).thenReturn(Optional.of(currency));
        when(congressService.getById(3L)).thenReturn(congress);
        when(repository.save(any(MiscService.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MiscService result = miscServiceService.save(viewModel);

        assertThat(result.getVatInfo()).isEqualTo(vatInfo);
        assertThat(result.getCurrency()).isEqualTo(currency);
        assertThat(result.getCongress()).isEqualTo(congress);
    }

    @Test
    void save_fromViewModel_whenUpdatingExisting_doesNotLookUpCongressAgain() {
        Congress congress = new Congress();
        congress.setId(3L);
        MiscService existing = new MiscService();
        existing.setId(9L);
        existing.setCongress(congress);
        when(repository.findById(9L)).thenReturn(Optional.of(existing));
        when(repository.save(any(MiscService.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MiscServiceVM viewModel = new MiscServiceVM();
        viewModel.setId(9L);
        viewModel.setName(SERVICE_NAME);
        viewModel.setMeasure(MEASURE);
        viewModel.setPrice(PRICE);
        viewModel.setCongressId(3L);

        miscServiceService.save(viewModel);

        verify(congressService, never()).getById(any());
    }

    @Test
    void getById_whenNotFound_throwsIllegalArgumentException() {
        when(repository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> miscServiceService.getById(404L));
    }

    @Test
    void delete_delegatesToRepository() {
        miscServiceService.delete(5L);

        verify(repository).deleteById(5L);
    }

    @Test
    void findByCongressId_delegatesToRepository() {
        List<MiscService> expected = List.of(new MiscService());
        when(repository.findByCongressIdOrderByName(3L)).thenReturn(expected);

        assertThat(miscServiceService.findByCongressId(3L)).isEqualTo(expected);
    }
}
