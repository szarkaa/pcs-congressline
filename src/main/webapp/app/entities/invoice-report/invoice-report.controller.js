(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('InvoiceReportController', InvoiceReportController);

    InvoiceReportController.$inject = ['$scope', '$window', 'reportFilter', 'InvoiceReport', 'ClTable', 'DateUtils', 'B64Encoder'];

    function InvoiceReportController ($scope, $window, reportFilter, InvoiceReport, ClTable, DateUtils, B64Encoder) {
        var vm = this;

        vm.reportFilter = reportFilter;
        vm.reportList = [];
        vm.vatRates = [];
        vm.isLoading = false;
        vm.searched = false;
        vm.latestOnly = false;
        vm.datePickerOpenStatus = {fromDate: false, toDate: false};

        vm.search = search;
        vm.clear = clear;
        vm.setProforma = setProforma;
        vm.isAnyFilterSet = isAnyFilterSet;
        vm.openCalendar = openCalendar;
        vm.downloadPdf = downloadPdf;
        vm.downloadReportXls = downloadReportXls;
        vm.downloadAccountantReportXls = downloadAccountantReportXls;
        vm.downloadNavXmlArchive = downloadNavXmlArchive;
        vm.isSendToNavButtonVisible = isSendToNavButtonVisible;
        vm.hasInvoiceSendingStatus = hasInvoiceSendingStatus;
        vm.navStatusClass = navStatusClass;

        // columns before the per-VAT-rate ones; name = row property and translation key (field overrides the property)
        vm.columnsBeforeVat = [
            {name: 'navStatus'}, {name: 'invoiceNumber'}, {name: 'stornoInvoiceNumber'}, {name: 'invoiceReportType'},
            {name: 'invoiceType'}, {name: 'name1'}, {name: 'name2'}, {name: 'optionalName'},
            {name: 'taxNumber', field: 'vatRegNumber'}, {name: 'zipCode'}, {name: 'city'}, {name: 'street'}, {name: 'country'},
            {name: 'congressName'}, {name: 'programNumber'}, {name: 'createdDate'}, {name: 'dateOfFulfilment'},
            {name: 'paymentDeadline'}, {name: 'billingMethod'}
        ];

        // the server returns every matching invoice at once, so the keyword search, sort and paging run client-side
        vm.table = ClTable.createLocalState({
            key: 'invoice-report',
            defaultSortField: 'invoiceNumber',
            defaultSortDir: 'desc',
            pageSize: 20,
            rows: function () {
                return vm.reportList;
            },
            searchFields: ['invoiceNumber', 'stornoInvoiceNumber', 'name1', 'name2', 'optionalName', 'vatRegNumber',
                'city', 'country', 'congressName', 'programNumber']
        });

        // without criteria the server returns the latest invoices only, so the page can open with them
        search();

        // a successful "Send to NAV" changes the invoice's NAV status: refresh the list
        $scope.$on('pcsApp:invoiceSentToNav', function () {
            if (vm.searched) {
                search();
            }
        });

        function encodedFilter() {
            return B64Encoder.encode(angular.toJson({
                programNumber: vm.reportFilter.programNumber || null,
                invoiceNumber: vm.reportFilter.invoiceNumber || null,
                fromDate: DateUtils.convertLocalDateToServer(vm.reportFilter.fromDate),
                toDate: DateUtils.convertLocalDateToServer(vm.reportFilter.toDate),
                filterProforma: vm.reportFilter.filterProforma
            }));
        }

        function search() {
            var latestOnly = !isAnyFilterSet();
            var query = encodedFilter();
            vm.isLoading = true;
            InvoiceReport.query({query: query}, function (result) {
                vm.latestOnly = latestOnly;
                // downloads use the filter of the rows on screen, not fields edited since
                vm.lastQuery = query;
                var rates = {};
                result.forEach(function (invoice) {
                    prepareRow(invoice, rates);
                });
                vm.vatRates = Object.keys(rates).map(Number).sort(function (a, b) {
                    return a - b;
                });
                vm.reportList = result;
                vm.isLoading = false;
                vm.searched = true;
                vm.table.page = 1;
                vm.table.load();
            }, function () {
                vm.isLoading = false;
            });
        }

        // per-rate netto/VAT values and the row totals, computed once so the table can show and sort them
        function prepareRow(invoice, rates) {
            invoice.vatBases = {};
            invoice.vatValues = {};
            invoice.nettoTotal = 0;
            invoice.vatTotal = 0;
            (invoice.items || []).forEach(function (item) {
                rates[item.vat] = true;
                invoice.vatBases[item.vat] = item.vatBase;
                invoice.vatValues[item.vat] = item.vatValue;
                invoice.nettoTotal += item.vatBase || 0;
                invoice.vatTotal += item.vatValue || 0;
                invoice.currency = invoice.currency || item.currency;
            });
        }

        // switching between regular and pro forma invoices re-runs a search already made
        function setProforma(regular) {
            if (vm.reportFilter.filterProforma === regular) {
                return;
            }
            vm.reportFilter.filterProforma = regular;
            if (vm.searched) {
                search();
            }
        }

        function clear() {
            vm.reportFilter.programNumber = null;
            vm.reportFilter.invoiceNumber = null;
            vm.reportFilter.fromDate = null;
            vm.reportFilter.toDate = null;
            search();
        }

        function isAnyFilterSet() {
            return !!(vm.reportFilter.programNumber || vm.reportFilter.invoiceNumber || vm.reportFilter.fromDate || vm.reportFilter.toDate);
        }

        function openCalendar (date) {
            vm.datePickerOpenStatus[date] = true;
        }

        function downloadPdf (invoiceId) {
            $window.open('/api/invoice-report/' + invoiceId + '/pdf', '_blank');
        }

        function downloadReportXls () {
            $window.location.href = '/api/invoice-report/download-report?query=' + vm.lastQuery;
        }

        function downloadAccountantReportXls () {
            $window.location.href = '/api/invoice-report/download-accountant-report?query=' + vm.lastQuery;
        }

        function downloadNavXmlArchive () {
            $window.location.href = '/api/invoice-report/download-nav-xml-archive?query=' + vm.lastQuery;
        }

        function isSendToNavButtonVisible(invoiceType, status) {
            return invoiceType !== 'PRO_FORMA' && status !== 'DONE' && status !== 'SENT';
        }

        function hasInvoiceSendingStatus(status) {
            return status === 'ABORTED' || status === 'DONE' || status === 'SAVED';
        }

        function navStatusClass(status) {
            if (status === 'DONE') {
                return 'cl-pill--teal';
            }
            if (status === 'ABORTED') {
                return 'cl-pill--pink';
            }
            return 'cl-pill--orange';
        }
    }
})();
