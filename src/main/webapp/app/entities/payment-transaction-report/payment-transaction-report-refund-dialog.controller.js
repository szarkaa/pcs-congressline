(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('PaymentTransactionRefundDialogController', PaymentTransactionRefundDialogController);

    PaymentTransactionRefundDialogController.$inject = ['$rootScope', '$uibModalInstance', 'entity', 'PaymentTransactionReport'];

    function PaymentTransactionRefundDialogController($rootScope, $uibModalInstance, entity, PaymentTransactionReport) {
        var vm = this;

        vm.paymentTransaction = entity;
        vm.refundAmount = vm.paymentTransaction.amount;
        vm.clear = clear;
        vm.confirm = confirm;
        vm.isReverse = isReverse;

        function clear() {
            $uibModalInstance.dismiss('cancel');
        }

        function confirm() {
            vm.isSaving = true;
            vm.serverError = null;
            PaymentTransactionReport.refund({
                txId: vm.paymentTransaction.transactionId,
                amount: vm.refundAmount,
                currency: vm.paymentTransaction.currency
            }, function () {
                vm.isSaving = false;
                $rootScope.$broadcast('pcsApp:paymentRefunded', vm.paymentTransaction.transactionId);
                $uibModalInstance.close(true);
            }, function (response) {
                vm.isSaving = false;
                vm.serverError = (response.headers && response.headers('X-pcsApp-error')) || 'error.internalServerError';
            });
        }

        // a payment waiting for settlement can only be reversed, which always returns the full amount
        function isReverse() {
            return vm.paymentTransaction.paymentTrxStatus === 'PAYMENT_WAITING_FOR_SETTLEMENT';
        }
    }
})();
