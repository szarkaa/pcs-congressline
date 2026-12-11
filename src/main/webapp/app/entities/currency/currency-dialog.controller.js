(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('CurrencyDialogController', CurrencyDialogController);

    CurrencyDialogController.$inject = ['$timeout', '$scope', '$stateParams', '$uibModalInstance', 'entity', 'Currency', 'Congress'];

    function CurrencyDialogController ($timeout, $scope, $stateParams, $uibModalInstance, entity, Currency, Congress) {
        var vm = this;

        vm.currency = entity;
        vm.clear = clear;
        vm.save = save;
        vm.congresses = Congress.query();

        $timeout(function (){
            angular.element('.form-group:eq(1)>input').focus();
        });

        function clear () {
            $uibModalInstance.dismiss('cancel');
        }

        function save () {
            vm.isSaving = true;
            vm.errorMessage = null;
            if (vm.currency.id !== null) {
                Currency.update(vm.currency, onSaveSuccess, onSaveError);
            } else {
                Currency.save(vm.currency, onSaveSuccess, onSaveError);
            }
        }

        function onSaveSuccess (result) {
            $scope.$emit('pcsApp:currencyUpdate', result);
            $uibModalInstance.close(result);
            //vm.isSaving = false;
        }

        function onSaveError (httpResponse) {
            vm.isSaving = false;
            var errorKey = httpResponse && httpResponse.headers && httpResponse.headers('X-pcsApp-error');
            if (errorKey === 'error.currencyexists') {
                $scope.editForm.currency.$setValidity('unique', false);
            }
            vm.errorMessage = errorKey || 'error.internalServerError';
        }


    }
})();
