(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('PayingGroupDialogController', PayingGroupDialogController);

    PayingGroupDialogController.$inject = ['$timeout', '$scope', '$stateParams', '$uibModalInstance', 'entity', 'PayingGroup', 'Country', 'Congress', 'CongressSelector'];

    function PayingGroupDialogController ($timeout, $scope, $stateParams, $uibModalInstance, entity, PayingGroup, Country, Congress, CongressSelector) {
        var vm = this;

        vm.payingGroup = {
            id: entity.id,
            name: entity.name,
            zipCode: entity.zipCode,
            city: entity.city,
            street: entity.street,
            contactName: entity.contactName,
            email: entity.email,
            phone: entity.phone,
            taxNumber: entity.taxNumber,
            countryId: entity.country ? entity.country.id : (CongressSelector.getSelectedCongress().defaultCountry ? CongressSelector.getSelectedCongress().defaultCountry.id : null),
            currencyId: entity.currency ? entity.currency.id : null,
            congressId: CongressSelector.getSelectedCongress().id
        };
        vm.clear = clear;
        vm.save = save;
        vm.countries = Country.query();
        vm.currencies = [];

        Congress.get({id: CongressSelector.getSelectedCongress().id}, function(data) {
            vm.currencies = data.currencies;
        });

        $timeout(function (){
            angular.element('.form-group:eq(0)>input').focus();
        });

        function clear () {
            $uibModalInstance.dismiss('cancel');
        }

        function save () {
            vm.isSaving = true;
            vm.errorMessage = null;
            if (vm.payingGroup.id !== null) {
                PayingGroup.update(vm.payingGroup, onSaveSuccess, onSaveError);
            } else {
                PayingGroup.save(vm.payingGroup, onSaveSuccess, onSaveError);
            }
        }

        function onSaveSuccess (result) {
            $scope.$emit('pcsApp:payingGroupUpdate', result);
            $uibModalInstance.close(result);
            //vm.isSaving = false;
        }

        function onSaveError (httpResponse) {
            vm.isSaving = false;
            var errorKey = httpResponse && httpResponse.headers && httpResponse.headers('X-pcsApp-error');
            vm.errorMessage = errorKey || 'error.internalServerError';
        }


    }
})();
