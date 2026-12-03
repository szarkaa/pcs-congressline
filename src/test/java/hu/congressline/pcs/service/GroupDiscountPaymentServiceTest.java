package hu.congressline.pcs.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import hu.congressline.pcs.domain.Congress;
import hu.congressline.pcs.domain.Currency;
import hu.congressline.pcs.domain.GroupDiscountPayment;
import hu.congressline.pcs.domain.PayingGroup;
import hu.congressline.pcs.domain.enumeration.ChargeableItemType;
import hu.congressline.pcs.repository.CurrencyRepository;
import hu.congressline.pcs.repository.GroupDiscountPaymentRepository;
import hu.congressline.pcs.repository.PayingGroupRepository;
import hu.congressline.pcs.service.dto.GroupDiscountPaymentDTO;
import hu.congressline.pcs.web.rest.vm.GroupDiscountPaymentVM;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GroupDiscountPaymentServiceTest {

    private static final String GROUP_NAME = "Sponsor Kft.";
    private static final String MEETING_CODE = "CONGRESS-3";

    @Mock
    private GroupDiscountPaymentRepository repository;
    @Mock
    private PayingGroupRepository payingGroupRepository;
    @Mock
    private CurrencyRepository currencyRepository;
    @Mock
    private CongressService congressService;

    @InjectMocks
    private GroupDiscountPaymentService groupDiscountPaymentService;

    @Test
    void save_fromViewModel_whenNew_resolvesPayingGroupCurrencyAndCongress() {
        GroupDiscountPaymentVM viewModel = new GroupDiscountPaymentVM();
        viewModel.setPaymentType(ChargeableItemType.REGISTRATION);
        viewModel.setPayingGroupId(1L);
        viewModel.setDateOfPayment(LocalDate.now());
        viewModel.setAmount(new BigDecimal("500"));
        viewModel.setCurrencyId(2L);
        viewModel.setCongressId(3L);

        PayingGroup payingGroup = new PayingGroup();
        payingGroup.setId(1L);
        payingGroup.setName(GROUP_NAME);
        Currency currency = new Currency();
        currency.setId(2L);
        currency.setCurrency("HUF");
        Congress congress = new Congress();
        congress.setId(3L);
        congress.setMeetingCode(MEETING_CODE);
        when(payingGroupRepository.findById(1L)).thenReturn(Optional.of(payingGroup));
        when(currencyRepository.findById(2L)).thenReturn(Optional.of(currency));
        when(congressService.getById(3L)).thenReturn(congress);
        when(repository.save(any(GroupDiscountPayment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        GroupDiscountPaymentDTO result = groupDiscountPaymentService.save(viewModel);

        assertThat(result.getPayingGroupId()).isEqualTo(1L);
        assertThat(result.getCurrency().getId()).isEqualTo(2L);
        assertThat(result.getCongress().getMeetingCode()).isEqualTo(MEETING_CODE);
    }

    @Test
    void findByCongressId_mapsToDto() {
        when(repository.findByCongressIdOrderByDateOfPaymentDesc(3L)).thenReturn(List.of(groupDiscountPaymentFixture()));

        List<GroupDiscountPaymentDTO> result = groupDiscountPaymentService.findByCongressId(3L);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getId()).isEqualTo(1L);
    }

    @Test
    void findByPayingGroupId_mapsToDto() {
        when(repository.findByPayingGroupIdOrderByDateOfPaymentDesc(1L)).thenReturn(List.of(groupDiscountPaymentFixture()));

        List<GroupDiscountPaymentDTO> result = groupDiscountPaymentService.findByPayingGroupId(1L);

        assertThat(result).hasSize(1);
    }

    private GroupDiscountPayment groupDiscountPaymentFixture() {
        PayingGroup payingGroup = new PayingGroup();
        payingGroup.setId(1L);
        payingGroup.setName(GROUP_NAME);
        Congress congress = new Congress();
        congress.setId(3L);
        Currency currency = new Currency();
        currency.setId(2L);

        GroupDiscountPayment payment = new GroupDiscountPayment();
        payment.setId(1L);
        payment.setPayingGroup(payingGroup);
        payment.setCongress(congress);
        payment.setCurrency(currency);
        return payment;
    }

    @Test
    void getById_whenNotFound_throwsIllegalArgumentException() {
        when(repository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> groupDiscountPaymentService.getById(404L));
    }

    @Test
    void delete_delegatesToRepository() {
        groupDiscountPaymentService.delete(5L);

        verify(repository).deleteById(5L);
    }
}
