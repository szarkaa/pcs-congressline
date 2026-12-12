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

        // same order and colours as the Properties card on the registration page
        vm.propertyList = [{name: 'presenter', color: 'orange'}, {name: 'etiquette', color: 'orange'}, {name: 'closed', color: 'teal'},
            {name: 'cancelled', color: 'pink'}, {name: 'onSpot', color: 'teal'}, {name: 'noShow', color: 'pink'}];

        vm.clear = clear;
        vm.toggleProperty = toggleProperty;

        function clear () {
            $uibModalInstance.dismiss('cancel');
        }

        function toggleProperty (property) {
            vm.properties[property] = !vm.properties[property];
            vm.isSaving = true;
            vm.serverError = null;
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
            return function (httpResponse) {
                vm.isSaving = false;
                vm.properties[property] = !vm.properties[property];
                vm.serverError = (httpResponse && httpResponse.headers && httpResponse.headers('X-pcsApp-error')) || 'error.internalServerError';
            };
        }
    }
})();
