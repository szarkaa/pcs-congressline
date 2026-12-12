(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('MiscInvoiceSetPaymentDateDialogController', MiscInvoiceSetPaymentDateDialogController);

    MiscInvoiceSetPaymentDateDialogController.$inject = ['$timeout', '$scope', '$stateParams', '$uibModalInstance', 'entity', 'MiscInvoice'];

    function MiscInvoiceSetPaymentDateDialogController ($timeout, $scope, $stateParams, $uibModalInstance, entity, MiscInvoice) {
        var vm = this;

        vm.miscInvoice = entity;
        vm.clear = clear;
        vm.datePickerOpenStatus = {};
        vm.openCalendar = openCalendar;
        vm.save = save;

        $timeout(function (){
            angular.element('#field_paymentDate').focus();
        });

        function clear () {
            $uibModalInstance.dismiss('cancel');
        }

        function save () {
            vm.isSaving = true;
            vm.errorMessage = null;
            MiscInvoice.savePaymentDate(vm.miscInvoice, onSaveSuccess, onSaveError);
        }

        function onSaveSuccess (result) {
            $scope.$emit('pcsApp:miscInvoiceSetPaymentDate', result);
            $uibModalInstance.close(result);
            vm.isSaving = false;
        }

        function onSaveError (httpResponse) {
            vm.isSaving = false;
            var errorKey = httpResponse && httpResponse.headers && httpResponse.headers('X-pcsApp-error');
            vm.errorMessage = errorKey || 'error.internalServerError';
        }

        vm.datePickerOpenStatus.paymentDate = false;

        function openCalendar (date) {
            vm.datePickerOpenStatus[date] = true;
        }
    }
})();
