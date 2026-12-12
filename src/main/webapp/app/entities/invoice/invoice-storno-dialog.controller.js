(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('InvoiceStornoController', InvoiceStornoController);

    InvoiceStornoController.$inject = ['$window', '$uibModalInstance', 'entity', 'Invoice'];

    function InvoiceStornoController ($window, $uibModalInstance, entity, Invoice) {
        var vm = this;
        vm.invoice = entity;
        vm.clear = clear;
        vm.confirmStorno = confirmStorno;

        function clear() {
            $uibModalInstance.dismiss('cancel');
        }

        function confirmStorno() {
            vm.isSaving = true;
            Invoice.storno({id: vm.invoice.id},
                function (result) {
                    $window.open('/api/invoices/' + result.id + '/pdf', '_blank');
                    $uibModalInstance.close(true);
                },
                function () {
                    vm.isSaving = false;
                });
        }
    }
})();
