(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('GroupDiscountInvoiceController', GroupDiscountInvoiceController);

    GroupDiscountInvoiceController.$inject = ['$scope', '$state', '$window', 'GroupDiscountInvoice', 'ClTable', 'CongressSelector'];

    function GroupDiscountInvoiceController ($scope, $state, $window, GroupDiscountInvoice, ClTable, CongressSelector) {
        var vm = this;

        vm.downloadPdf = downloadPdf;
        vm.downloadXls = downloadXls;

        vm.table = ClTable.createState({
            key: 'group-discount-invoice',
            defaultSortField: 'invoice.invoiceNumber',
            defaultSortDir: 'desc',
            fetch: fetchPage
        });

        vm.table.load();

        function downloadPdf(invoiceId) {
            $window.open('/api/group-discount-invoices/' + invoiceId + '/pdf', '_blank');
        }

        function downloadXls(invoiceId) {
            $window.open('/api/group-discount-invoices/' + invoiceId + '/details/xls', '_blank');
        }

        function fetchPage (params) {
            GroupDiscountInvoice.queryPage({
                congressId: CongressSelector.getSelectedCongress().id,
                page: params.page,
                size: params.size,
                sort: params.sort,
                keyword: params.keyword
            }, function (result, headers) {
                vm.table.applyResult(result, Number(headers('X-Total-Count')));
            });
        }
    }
})();
