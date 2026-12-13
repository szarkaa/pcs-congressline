(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('InvoiceReportSendToNavConfirmController', InvoiceReportSendToNavConfirmController);

    InvoiceReportSendToNavConfirmController.$inject = ['$rootScope', '$uibModalInstance', 'entity', 'InvoiceReport'];

    function InvoiceReportSendToNavConfirmController($rootScope, $uibModalInstance, entity, InvoiceReport) {
        var vm = this;

        vm.invoiceId = entity.id;
        vm.clear = clear;
        vm.confirmSend = confirmSend;

        function clear () {
            $uibModalInstance.dismiss('cancel');
        }

        function confirmSend (id) {
            vm.isSending = true;
            vm.serverError = null;
            InvoiceReport.sendToNav({id: id}, function () {
                vm.isSending = false;
                $rootScope.$broadcast('pcsApp:invoiceSentToNav', id);
                $uibModalInstance.close(true);
            }, function (response) {
                vm.isSending = false;
                vm.serverError = (response.headers && response.headers('X-pcsApp-error')) || 'error.internalServerError';
            });
        }
    }
})();
