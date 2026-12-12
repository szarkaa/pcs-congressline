(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('RegFeeDetailsByParticipantSelectionDialogController', RegFeeDetailsByParticipantSelectionDialogController);

    RegFeeDetailsByParticipantSelectionDialogController.$inject = ['$state', '$uibModalInstance', 'reportFilter', 'RegistrationType',
        'CongressSelector', 'RegFeeDetailsByParticipantFilter'];

    function RegFeeDetailsByParticipantSelectionDialogController ($state, $uibModalInstance, reportFilter, RegistrationType,
        CongressSelector, RegFeeDetailsByParticipantFilter) {
        var vm = this;

        // edit a copy, so cancelling leaves the page's current registration type untouched
        vm.reportFilter = angular.copy(reportFilter);
        vm.clear = clear;
        vm.select = select;
        vm.registrationTypes = RegistrationType.queryByCongress({id: CongressSelector.getSelectedCongress().id});

        function clear () {
            $uibModalInstance.dismiss('cancel');
            $state.go('regfee-details-by-participant');
        }

        function select () {
            vm.isSaving = true;
            // apply the choice to the filter the page holds (the dialog edited a copy), then store it and reload the page
            reportFilter.regType = vm.reportFilter.regType;
            RegFeeDetailsByParticipantFilter.setFilter(reportFilter);
            $uibModalInstance.close();
            $state.go('regfee-details-by-participant', null, {reload: 'regfee-details-by-participant'});
            vm.isSaving = false;
        }
    }
})();
