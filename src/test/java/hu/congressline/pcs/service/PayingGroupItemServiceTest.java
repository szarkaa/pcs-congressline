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

import hu.congressline.pcs.domain.PayingGroup;
import hu.congressline.pcs.domain.PayingGroupItem;
import hu.congressline.pcs.domain.enumeration.ChargeableItemType;
import hu.congressline.pcs.repository.PayingGroupItemRepository;
import hu.congressline.pcs.web.rest.vm.PayingGroupItemVM;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PayingGroupItemServiceTest {

    private static final String ITEM_NAME = "Early bird discount";

    @Mock
    private PayingGroupItemRepository repository;
    @Mock
    private PayingGroupService payingGroupService;

    @InjectMocks
    private PayingGroupItemService payingGroupItemService;

    @Test
    void save_fromViewModel_whenNew_resolvesPayingGroup() {
        PayingGroupItemVM viewModel = new PayingGroupItemVM();
        viewModel.setName(ITEM_NAME);
        viewModel.setChargeableItemType(ChargeableItemType.REGISTRATION);
        viewModel.setPayingGroupId(7L);

        PayingGroup payingGroup = new PayingGroup();
        payingGroup.setId(7L);
        when(payingGroupService.getById(7L)).thenReturn(payingGroup);
        when(repository.save(any(PayingGroupItem.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PayingGroupItem result = payingGroupItemService.save(viewModel);

        assertThat(result.getPayingGroup()).isEqualTo(payingGroup);
        assertThat(result.getName()).isEqualTo(ITEM_NAME);
    }

    @Test
    void save_fromViewModel_whenUpdatingExisting_doesNotLookUpPayingGroupAgain() {
        PayingGroup payingGroup = new PayingGroup();
        payingGroup.setId(7L);
        PayingGroupItem existing = new PayingGroupItem();
        existing.setId(20L);
        existing.setPayingGroup(payingGroup);
        when(repository.findById(20L)).thenReturn(Optional.of(existing));
        when(repository.save(any(PayingGroupItem.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PayingGroupItemVM viewModel = new PayingGroupItemVM();
        viewModel.setId(20L);
        viewModel.setName(ITEM_NAME);
        viewModel.setChargeableItemType(ChargeableItemType.REGISTRATION);
        viewModel.setPayingGroupId(7L);

        payingGroupItemService.save(viewModel);

        verify(payingGroupService, never()).getById(any());
    }

    @Test
    void getById_whenNotFound_throwsIllegalArgumentException() {
        when(repository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> payingGroupItemService.getById(404L));
    }

    @Test
    void delete_delegatesToRepository() {
        payingGroupItemService.delete(5L);

        verify(repository).deleteById(5L);
    }

    @Test
    void findAllByPayingGroupId_delegatesToRepository() {
        List<PayingGroupItem> expected = List.of(new PayingGroupItem());
        when(repository.findAllByPayingGroupId(7L)).thenReturn(expected);

        assertThat(payingGroupItemService.findAllByPayingGroupId(7L)).isEqualTo(expected);
    }

    @Test
    void findAllByItemTypeAndCongressId_delegatesToRepository() {
        List<PayingGroupItem> expected = List.of(new PayingGroupItem());
        when(repository.findAllByChargeableItemTypeAndPayingGroupCongressId(ChargeableItemType.HOTEL, 3L)).thenReturn(expected);

        assertThat(payingGroupItemService.findAllByItemTypeAndCongressId(ChargeableItemType.HOTEL, 3L)).isEqualTo(expected);
    }
}
