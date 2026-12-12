(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('ShowPaymentRefundTransactionDialogController', ShowPaymentRefundTransactionDialogController);

    ShowPaymentRefundTransactionDialogController.$inject = ['$uibModalInstance', 'refunds'];

    function ShowPaymentRefundTransactionDialogController($uibModalInstance, refunds) {
        var vm = this;

        vm.refunds = refunds;
        vm.clear = clear;

        function clear () {
            $uibModalInstance.dismiss('cancel');
        }
    }
})();
