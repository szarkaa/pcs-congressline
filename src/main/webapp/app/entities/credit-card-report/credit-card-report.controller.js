(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('CreditCardReportController', CreditCardReportController);

    CreditCardReportController.$inject = ['$window', 'reportFilter', 'CreditCardReport', 'ClTable', 'DateUtils', 'B64Encoder'];

    function CreditCardReportController ($window, reportFilter, CreditCardReport, ClTable, DateUtils, B64Encoder) {
        var vm = this;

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

        // each name is both the row property and its translation key
        vm.columns = [
            {name: 'dateOfPayment'}, {name: 'regId'}, {name: 'name'}, {name: 'amount', amount: true}, {name: 'currency'},
            {name: 'cardNumber'}, {name: 'transactionId'}, {name: 'congressName'}, {name: 'programNumber'}, {name: 'comment'}
        ];

        // the server returns every matching payment at once, so the keyword search, sort and paging run client-side
        vm.table = ClTable.createLocalState({
            key: 'credit-card-report',
            defaultSortField: 'dateOfPayment',
            defaultSortDir: 'desc',
            pageSize: 20,
            rows: function () {
                return vm.reportList;
            },
            searchFields: ['regId', 'name', 'cardNumber', 'transactionId', 'congressName', 'programNumber', 'comment']
        });

        // without criteria the server returns the latest payments only, so the page can open with them
        search();

        function encodedFilter() {
            return B64Encoder.encode(angular.toJson({
                transactionId: vm.reportFilter.transactionId || null,
                programNumber: vm.reportFilter.programNumber || null,
                fromDate: DateUtils.convertLocalDateToServer(vm.reportFilter.fromDate),
                toDate: DateUtils.convertLocalDateToServer(vm.reportFilter.toDate)
            }));
        }

        function search() {
            var latestOnly = !isAnyFilterSet();
            var query = encodedFilter();
            vm.isLoading = true;
            CreditCardReport.query({query: query}, function (result) {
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
            vm.reportFilter.programNumber = null;
            vm.reportFilter.fromDate = null;
            vm.reportFilter.toDate = null;
            search();
        }

        function isAnyFilterSet() {
            return !!(vm.reportFilter.transactionId || vm.reportFilter.programNumber || vm.reportFilter.fromDate || vm.reportFilter.toDate);
        }

        function openCalendar (date) {
            vm.datePickerOpenStatus[date] = true;
        }

        function downloadReportXls () {
            $window.location.href = '/api/credit-card-report/download-report?query=' + vm.lastQuery;
        }
    }
})();
