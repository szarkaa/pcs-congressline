(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('MiscInvoiceStornoController', MiscInvoiceStornoController);

    MiscInvoiceStornoController.$inject = ['$window', '$uibModalInstance', 'entity', 'MiscInvoice'];

    function MiscInvoiceStornoController ($window, $uibModalInstance, entity, MiscInvoice) {
        var vm = this;

        vm.miscInvoice = entity;
        vm.clear = clear;
        vm.confirmStorno = confirmStorno;

        function clear () {
            $uibModalInstance.dismiss('cancel');
        }

        function confirmStorno () {
            vm.isSaving = true;
            MiscInvoice.storno({id: vm.miscInvoice.invoiceId}, function (result) {
                $window.open('/api/misc-invoices/' + result.invoiceCongressId + '/pdf', '_blank');
                $uibModalInstance.close(true);
            }, function () {
                vm.isSaving = false;
            });
        }
    }
})();
