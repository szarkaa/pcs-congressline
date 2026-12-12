(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('OptionalServiceApplicantSelectionDialogController', OptionalServiceApplicantSelectionDialogController);

    OptionalServiceApplicantSelectionDialogController.$inject = ['$timeout', '$state', '$scope', '$stateParams', '$uibModalInstance', 'listFilter', 'OptionalService', 'CongressSelector', 'OptionalServiceApplicantFilter'];

    function OptionalServiceApplicantSelectionDialogController ($timeout, $state, $scope, $stateParams, $uibModalInstance, listFilter, OptionalService, CongressSelector, OptionalServiceApplicantFilter) {
        var vm = this;

        // edit a copy, so cancelling leaves the page's current selection untouched
        vm.listFilter = angular.copy(listFilter);
        vm.clear = clear;
        vm.select = select;
        OptionalService.queryByCongress({id: CongressSelector.getSelectedCongress().id}, function(result) {
            vm.optionalServices = result;
        });

        $timeout(function (){
            angular.element('.form-group:eq(0)>input').focus();
        });

        function clear () {
            $uibModalInstance.dismiss('cancel');
            $state.go('optional-service-applicant');
        }

        function select () {
            vm.isSaving = true;
            // apply the choice to the filter the page holds (the dialog edited a copy), then store it and reload the page
            listFilter.optionalServices = vm.listFilter.optionalServices;
            OptionalServiceApplicantFilter.setOptionalServiceApplicantFilter(listFilter);
            $uibModalInstance.close();
            $state.go('optional-service-applicant', null, {reload: 'optional-service-applicant'});
            vm.isSaving = false;
        }

    }
})();
