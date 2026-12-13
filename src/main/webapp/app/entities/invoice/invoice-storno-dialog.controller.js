(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('InvoiceStornoController', InvoiceStornoController);

    InvoiceStornoController.$inject = ['$uibModalInstance', 'entity', 'Invoice', 'PdfTab'];

    function InvoiceStornoController ($uibModalInstance, entity, Invoice, PdfTab) {
        var vm = this;
        vm.invoice = entity;
        vm.clear = clear;
        vm.confirmStorno = confirmStorno;

        function clear() {
            $uibModalInstance.dismiss('cancel');
        }

        function confirmStorno() {
            vm.isSaving = true;
            var pdfTab = PdfTab.open(); // the storno invoice PDF is shown here
            Invoice.storno({id: vm.invoice.id},
                function (result) {
                    pdfTab.showUrl('/api/invoices/' + result.id + '/pdf');
                    $uibModalInstance.close(true);
                },
                function () {
                    vm.isSaving = false;
                    pdfTab.close();
                });
        }
    }
})();
