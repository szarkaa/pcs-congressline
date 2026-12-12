(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('MiscInvoiceItemController', MiscInvoiceItemController);

    MiscInvoiceItemController.$inject = ['miscInvoice', 'selectedCurrency'];

    function MiscInvoiceItemController (miscInvoice, selectedCurrency) {
        var vm = this;
        vm.miscInvoiceItems = miscInvoice.miscInvoiceItems;
        vm.selectedCurrency = selectedCurrency;

        // coming back from the setup page re-resolves selectedCurrency, but the items are kept on
        // the parent state's miscInvoice - restore the currency so new items stay in the same currency
        if (!vm.selectedCurrency.currency && vm.miscInvoiceItems.length) {
            vm.selectedCurrency.currency = vm.miscInvoiceItems[0].miscService.currency.currency;
        }
    }
})();
