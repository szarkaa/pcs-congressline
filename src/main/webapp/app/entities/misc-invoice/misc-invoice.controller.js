(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('MiscInvoiceController', MiscInvoiceController);

    MiscInvoiceController.$inject = ['$window', 'MiscInvoice', 'CongressSelector', 'ClTable'];

    function MiscInvoiceController ($window, MiscInvoice, CongressSelector, ClTable) {
        var vm = this;
        var congressId = CongressSelector.getSelectedCongress().id;

        // id -> true map; kept on the controller so the selection survives paging/sorting/searching
        vm.selectedMiscInvoiceIds = {};
        vm.selectingAll = false;

        vm.selectedCount = selectedCount;
        vm.isAnyMiscInvoiceIdSelected = isAnyMiscInvoiceIdSelected;
        vm.getSelectedMiscInvoiceIds = getSelectedMiscInvoiceIds;
        vm.isPageSelected = isPageSelected;
        vm.togglePageSelection = togglePageSelection;
        vm.selectAllMatching = selectAllMatching;
        vm.clearSelection = clearSelection;
        vm.downloadPdf = downloadPdf;

        vm.table = ClTable.createState({
            key: 'misc-invoice',
            defaultSortField: 'invoice.invoiceNumber',
            defaultSortDir: 'desc',
            fetch: fetchPage
        });

        vm.table.load();

        function fetchPage (params) {
            MiscInvoice.queryPage({
                congressId: congressId,
                page: params.page,
                size: params.size,
                sort: params.sort,
                keyword: params.keyword
            }, function (result, headers) {
                vm.table.applyResult(result, Number(headers('X-Total-Count')));
            });
        }

        function downloadPdf (invoiceCongressId) {
            $window.open('/api/misc-invoices/' + invoiceCongressId + '/pdf', '_blank');
        }

        function getSelectedMiscInvoiceIds () {
            var ids = [];
            for (var prop in vm.selectedMiscInvoiceIds) {
                if (vm.selectedMiscInvoiceIds.hasOwnProperty(prop) && vm.selectedMiscInvoiceIds[prop]) {
                    ids.push(parseInt(prop, 10));
                }
            }
            return ids;
        }

        function selectedCount () {
            return getSelectedMiscInvoiceIds().length;
        }

        function isAnyMiscInvoiceIdSelected () {
            return selectedCount() > 0;
        }

        function isPageSelected () {
            var rows = vm.table.pageRows;
            if (!rows.length) {
                return false;
            }
            for (var i = 0; i < rows.length; i++) {
                if (!vm.selectedMiscInvoiceIds[rows[i].invoiceCongressId.toString()]) {
                    return false;
                }
            }
            return true;
        }

        // the header checkbox works on the visible page; "select all matching" extends it to every page
        function togglePageSelection () {
            var select = !isPageSelected();
            angular.forEach(vm.table.pageRows, function (row) {
                if (select) {
                    vm.selectedMiscInvoiceIds[row.invoiceCongressId.toString()] = true;
                } else {
                    delete vm.selectedMiscInvoiceIds[row.invoiceCongressId.toString()];
                }
            });
        }

        function selectAllMatching () {
            vm.selectingAll = true;
            MiscInvoice.queryIds({congressId: congressId, keyword: vm.table.keyword}, function (ids) {
                angular.forEach(ids, function (id) {
                    vm.selectedMiscInvoiceIds[id.toString()] = true;
                });
                vm.selectingAll = false;
            }, function () {
                vm.selectingAll = false;
            });
        }

        function clearSelection () {
            vm.selectedMiscInvoiceIds = {};
        }
    }
})();
