(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('MiscInvoiceStornoController', MiscInvoiceStornoController);

    MiscInvoiceStornoController.$inject = ['$uibModalInstance', 'entity', 'MiscInvoice', 'PdfTab'];

    function MiscInvoiceStornoController ($uibModalInstance, entity, MiscInvoice, PdfTab) {
        var vm = this;

        vm.miscInvoice = entity;
        vm.clear = clear;
        vm.confirmStorno = confirmStorno;

        function clear () {
            $uibModalInstance.dismiss('cancel');
        }

        function confirmStorno () {
            vm.isSaving = true;
            var pdfTab = PdfTab.open(); // the storno invoice PDF is shown here
            MiscInvoice.storno({id: vm.miscInvoice.invoiceId}, function (result) {
                pdfTab.showUrl('/api/misc-invoices/' + result.invoiceCongressId + '/pdf');
                $uibModalInstance.close(true);
            }, function () {
                vm.isSaving = false;
                pdfTab.close();
            });
        }
    }
})();
