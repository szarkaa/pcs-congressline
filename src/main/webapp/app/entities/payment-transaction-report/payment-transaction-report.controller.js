(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('PaymentTransactionReportController', PaymentTransactionReportController);

    PaymentTransactionReportController.$inject = ['$scope', '$window', 'reportFilter', 'PaymentTransactionReport', 'ClTable',
        'DateUtils', 'B64Encoder'];

    function PaymentTransactionReportController ($scope, $window, reportFilter, PaymentTransactionReport, ClTable,
        DateUtils, B64Encoder) {
        var vm = this;
        var SUCCESS_STATUSES = ['PAYMENT_SETTLED', 'PAYMENT_CONFIRMED'];
        var FAILED_STATUSES = ['PAYMENT_CANCELLED', 'PAYMENT_DENIED', 'PAYMENT_REVERSED', 'PAYMENT_RETURNED'];

        vm.reportFilter = reportFilter;
        vm.reportList = [];
        vm.isLoading = false;
        vm.searched = false;
        vm.latestOnly = false;
        vm.datePickerOpenStatus = {fromDate: false, toDate: false};

        vm.search = search;
        vm.clear = clear;
        vm.isAnyFilterSet = isAnyFilterSet;
        vm.openCalendar = openCalendar;
        vm.downloadReportXls = downloadReportXls;
        vm.statusClass = statusClass;
        vm.statusLabel = statusLabel;

        // name = row property and translation key (field overrides the property)
        vm.columns = [
            {name: 'paymentTrxDate'}, {name: 'transactionStatus'}, {name: 'lastName'}, {name: 'firstName'},
            {name: 'orderNumber'}, {name: 'transactionId'}, {name: 'amount', amount: true}, {name: 'currency'}, {name: 'congressName'}
        ];

        // the server returns every matching transaction at once, so the keyword search, sort and paging run client-side
        vm.table = ClTable.createLocalState({
            key: 'payment-transaction-report',
            defaultSortField: 'paymentTrxDate',
            defaultSortDir: 'desc',
            pageSize: 20,
            rows: function () {
                return vm.reportList;
            },
            searchFields: ['lastName', 'firstName', 'orderNumber', 'transactionId', 'transactionStatus', 'congressName']
        });

        // without criteria the server returns the latest transactions only, so the page can open with them
        search();

        // a refund changes the transaction (status, refund list): refresh the rows on screen
        $scope.$on('pcsApp:paymentRefunded', function () {
            search(vm.lastQuery);
        });

        function encodedFilter() {
            return B64Encoder.encode(angular.toJson({
                transactionId: vm.reportFilter.transactionId || null,
                orderNumber: vm.reportFilter.orderNumber || null,
                fromDate: DateUtils.convertLocalDateToServer(vm.reportFilter.fromDate),
                toDate: DateUtils.convertLocalDateToServer(vm.reportFilter.toDate)
            }));
        }

        // repeatQuery: re-run an earlier search as it was (fields edited since are ignored)
        function search(repeatQuery) {
            var query = angular.isString(repeatQuery) ? repeatQuery : encodedFilter();
            var latestOnly = angular.isString(repeatQuery) ? vm.latestOnly : !isAnyFilterSet();
            vm.isLoading = true;
            PaymentTransactionReport.query({query: query}, function (result) {
                vm.latestOnly = latestOnly;
                // the download uses the filter of the rows on screen, not fields edited since
                vm.lastQuery = query;
                vm.reportList = result;
                vm.isLoading = false;
                vm.searched = true;
                vm.table.page = 1;
                vm.table.load();
            }, function () {
                vm.isLoading = false;
            });
        }

        function clear() {
            vm.reportFilter.transactionId = null;
            vm.reportFilter.orderNumber = null;
            vm.reportFilter.fromDate = null;
            vm.reportFilter.toDate = null;
            search();
        }

        function isAnyFilterSet() {
            return !!(vm.reportFilter.transactionId || vm.reportFilter.orderNumber || vm.reportFilter.fromDate || vm.reportFilter.toDate);
        }

        function openCalendar (date) {
            vm.datePickerOpenStatus[date] = true;
        }

        function downloadReportXls () {
            $window.location.href = '/api/payment-transaction-report/download-report?query=' + vm.lastQuery;
        }

        function statusClass(status) {
            if (SUCCESS_STATUSES.indexOf(status) !== -1) {
                return 'cl-pill--teal';
            }
            if (FAILED_STATUSES.indexOf(status) !== -1) {
                return 'cl-pill--pink';
            }
            return 'cl-pill--orange';
        }

        // PAYMENT_WAITING_FOR_SETTLEMENT -> WAITING FOR SETTLEMENT
        function statusLabel(status) {
            return (status || '').replace(/^PAYMENT_/, '').replace(/_/g, ' ');
        }
    }
})();
