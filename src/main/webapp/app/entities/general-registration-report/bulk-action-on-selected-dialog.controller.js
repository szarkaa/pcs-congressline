(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('BulkActionOnSelectedDialogController', BulkActionOnSelectedDialogController);

    BulkActionOnSelectedDialogController.$inject = ['$uibModalInstance', 'GeneralRegistrationReport', 'CongressSelector', 'registrationSettings'];

    function BulkActionOnSelectedDialogController ($uibModalInstance, GeneralRegistrationReport, CongressSelector, registrationSettings) {
        var vm = this;

        vm.registrationIds = registrationSettings.registrationIds;
        vm.congressId = CongressSelector.getSelectedCongress().id;
        vm.isSaving = false;
        vm.properties = {
            presenter: false,
            etiquette: false,
            closed: false,
            cancelled: false,
            onSpot: false,
            noShow: false
        };

        vm.clear = clear;
        vm.toggleProperty = toggleProperty;

        function clear () {
            $uibModalInstance.dismiss('cancel');
        }

        function toggleProperty (property) {
            vm.isSaving = true;
            GeneralRegistrationReport.bulkUpdateProperties({
                congressId: vm.congressId,
                registrationIds: vm.registrationIds,
                property: property,
                value: vm.properties[property]
            }, onSaveSuccess, onSaveError(property));
        }

        function onSaveSuccess () {
            vm.isSaving = false;
        }

        function onSaveError (property) {
            return function () {
                vm.isSaving = false;
                vm.properties[property] = !vm.properties[property];
            };
        }
    }
})();
