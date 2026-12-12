(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('GroupDiscountInvoiceSetPaymentDateDialogController', GroupDiscountInvoiceSetPaymentDateDialogController);

    GroupDiscountInvoiceSetPaymentDateDialogController.$inject = ['$timeout', '$scope', '$stateParams', '$uibModalInstance', 'entity', 'GroupDiscountInvoice'];

    function GroupDiscountInvoiceSetPaymentDateDialogController ($timeout, $scope, $stateParams, $uibModalInstance, entity, GroupDiscountInvoice) {
        var vm = this;

        vm.groupDiscountInvoice = entity;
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
            GroupDiscountInvoice.savePaymentDate(vm.groupDiscountInvoice, onSaveSuccess, onSaveError);
        }

        function onSaveSuccess (result) {
            $scope.$emit('pcsApp:groupDiscountInvoiceSetPaymentDate', result);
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
