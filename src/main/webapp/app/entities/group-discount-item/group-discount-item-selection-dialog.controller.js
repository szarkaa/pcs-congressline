(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('GroupDiscountItemSelectionDialogController', GroupDiscountItemSelectionDialogController);

    GroupDiscountItemSelectionDialogController.$inject = ['$timeout', '$state', 'CongressSelector', '$uibModalInstance', 'groupDiscountItemFilter', 'PayingGroup', 'GroupDiscountItemFilter'];

    function GroupDiscountItemSelectionDialogController ($timeout, $state, CongressSelector, $uibModalInstance, groupDiscountItemFilter, PayingGroup, GroupDiscountItemFilter) {
        var vm = this;

        vm.clear = clear;
        vm.select = select;
        vm.payingGroups = PayingGroup.queryByCongress({id: CongressSelector.getSelectedCongress().id});
        // The dialog edits a draft, not the filter shared with the list page (resolved once on the
        // abstract 'group-discount' state), so nothing changes on the page until Select is clicked -
        // and Cancel leaves the previous selection untouched.
        vm.groupDiscountItemFilter = {
            payingGroup: groupDiscountItemFilter.payingGroup,
            chargeableItemType: groupDiscountItemFilter.chargeableItemType
        };

        $timeout(function (){
            angular.element('.form-group:eq(0)>input').focus();
        });

        function clear () {
            $uibModalInstance.dismiss('cancel');
            $state.go('group-discount-item');
        }

        function select () {
            vm.isSaving = true;
            // copy the draft into the shared filter object in place: the reload below only re-creates the
            // list page, the parent state's resolved filter object (the one the page reads) stays the same
            groupDiscountItemFilter.payingGroup = vm.groupDiscountItemFilter.payingGroup;
            groupDiscountItemFilter.chargeableItemType = vm.groupDiscountItemFilter.chargeableItemType;
            groupDiscountItemFilter.selectedChargeableItemIds = {};
            GroupDiscountItemFilter.setGroupDiscountItemFilter(groupDiscountItemFilter);
            $uibModalInstance.close();
            $state.go('group-discount-item', null, {reload: 'group-discount-item'});
            vm.isSaving = false;
        }

    }
})();
