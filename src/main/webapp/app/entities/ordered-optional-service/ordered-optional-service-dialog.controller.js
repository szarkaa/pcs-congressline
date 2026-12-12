(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('OrderedOptionalServiceDialogController', OrderedOptionalServiceDialogController);

    OrderedOptionalServiceDialogController.$inject = ['$scope', '$uibModalInstance', 'entity', 'registrationCurrency', 'OrderedOptionalService', 'OptionalService', 'PayingGroupItem', 'Registration', 'CongressSelector'];

    function OrderedOptionalServiceDialogController ($scope, $uibModalInstance, entity, registrationCurrency, OrderedOptionalService, OptionalService, PayingGroupItem, Registration, CongressSelector) {
        var vm = this;
        vm.selectedOptionalService = null;
        vm.orderedOptionalService = {
            id: entity.id,
            participant: entity.participant,
            optionalServiceId: entity.optionalServiceId,
            payingGroupItemId: entity.payingGroupItemId,
            registrationId: entity.registrationId
        };
        vm.clear = clear;
        vm.save = save;
        vm.optionalServiceSelectionChanged = optionalServiceSelectionChanged;
        vm.payingGroupCurrency = payingGroupCurrency;

        vm.optionalServices = OptionalService.queryByCongress({id: CongressSelector.getSelectedCongress().id});
        vm.payingGroupItems = PayingGroupItem.queryByCongressAndItemType({id: CongressSelector.getSelectedCongress().id, itemType: 'OPTIONAL_SERVICE'});
        vm.registrationCurrency = registrationCurrency;

        function clear () {
            $uibModalInstance.dismiss('cancel');
        }

        function save () {
            vm.isSaving = true;
            vm.serverError = null;
            if (vm.orderedOptionalService.id !== null) {
                OrderedOptionalService.update(vm.orderedOptionalService, onSaveSuccess, onSaveError);
            } else {
                OrderedOptionalService.save(vm.orderedOptionalService, onSaveSuccess, onSaveError);
            }
        }

        function onSaveSuccess (result) {
            $scope.$emit('pcsApp:orderedOptionalServiceUpdate', result);
            $uibModalInstance.close(result);
            /*vm.isSaving = false;*/
        }

        function onSaveError (httpResponse) {
            vm.isSaving = false;
            vm.serverError = (httpResponse && httpResponse.headers && httpResponse.headers('X-pcsApp-error')) || 'error.internalServerError';
        }

        function optionalServiceSelectionChanged () {
            vm.orderedOptionalService.participant = null;
            for (var i = 0; i < vm.optionalServices.length; i++) {
                if (vm.optionalServices[i].id === vm.orderedOptionalService.optionalServiceId) {
                    vm.selectedOptionalService = vm.optionalServices[i];
                    break;
                }
            }
        }

        // groups are offered in the currency of the selected service (all items of a
        // registration share one currency, so fall back to that one when editing)
        function payingGroupCurrency () {
            return vm.selectedOptionalService && vm.selectedOptionalService.currency ?
                vm.selectedOptionalService.currency.currency : vm.registrationCurrency;
        }
    }
})();
