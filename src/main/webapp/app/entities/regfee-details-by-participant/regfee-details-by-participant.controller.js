(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('RegFeeDetailsByParticipantController', RegFeeDetailsByParticipantController);

    RegFeeDetailsByParticipantController.$inject = ['$window', 'RegFeeDetailsByParticipant', 'reportFilter', 'ClTable',
        'CongressSelector', 'B64Encoder'];

    function RegFeeDetailsByParticipantController ($window, RegFeeDetailsByParticipant, reportFilter, ClTable,
        CongressSelector, B64Encoder) {
        var vm = this;

        vm.reportFilter = reportFilter;
        vm.reportList = [];
        vm.isLoading = false;

        vm.total = total;
        vm.downloadReportXls = downloadReportXls;

        // each name is both the row property and its translation key
        vm.columns = [
            {name: 'regId'}, {name: 'name'},
            {name: 'firstFee', amount: true}, {name: 'secondFee', amount: true}, {name: 'thirdFee', amount: true},
            {name: 'paidByPerson', amount: true}, {name: 'payingGroupName'}, {name: 'paidByGroup', amount: true}
        ];

        // the report endpoint returns every participant of the type at once, so search, sort and paging run client-side
        vm.table = ClTable.createLocalState({
            key: 'regfee-details-by-participant',
            defaultSortField: 'name',
            pageSize: 20,
            rows: function () {
                return vm.reportList;
            },
            searchFields: ['regId', 'name', 'payingGroupName']
        });

        // the type comes from the selection dialog (remembered per congress)
        search();

        function encodedFilter() {
            return B64Encoder.encode(angular.toJson({
                congressId: CongressSelector.getSelectedCongress().id,
                registrationTypeId: vm.reportFilter.regType.id
            }));
        }

        function search() {
            if (!vm.reportFilter.regType) {
                return;
            }
            vm.isLoading = true;
            RegFeeDetailsByParticipant.query({query: encodedFilter()}, function (result) {
                vm.reportList = result;
                vm.isLoading = false;
                vm.table.page = 1;
                vm.table.load();
            }, function () {
                vm.isLoading = false;
            });
        }

        // sum of a column over every row matching the search (all pages)
        function total(field) {
            return (vm.table.filteredRows || []).reduce(function (sum, row) {
                return sum + (row[field] || 0);
            }, 0);
        }

        function downloadReportXls () {
            $window.location.href = '/api/regfee-details-by-participant/download-report?query=' + encodedFilter();
        }
    }
})();
