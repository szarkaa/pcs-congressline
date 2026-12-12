(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('RegFeeDetailsController', RegFeeDetailsController);

    RegFeeDetailsController.$inject = ['$window', 'RegFeeDetails', 'ClTable', 'CongressSelector'];

    function RegFeeDetailsController ($window, RegFeeDetails, ClTable, CongressSelector) {
        var vm = this;
        var SUM_FIELDS = ['firstCount', 'secondCount', 'thirdCount', 'firstFee', 'secondFee', 'thirdFee', 'total',
            'paidByPerson', 'paidByGroup'];
        var totalsCache = {rows: null, result: []};

        vm.reportList = [];
        vm.isLoading = false;
        vm.totals = totals;
        vm.downloadReportXls = downloadReportXls;

        // each name is both the row property and its translation key
        vm.columns = [
            {name: 'code'}, {name: 'name'}, {name: 'currency'},
            {name: 'firstCount', num: true}, {name: 'secondCount', num: true}, {name: 'thirdCount', num: true},
            {name: 'firstFee', num: true}, {name: 'secondFee', num: true}, {name: 'thirdFee', num: true},
            {name: 'total', num: true}, {name: 'paidByPerson', num: true}, {name: 'paidByGroup', num: true}
        ];

        // one row per registration type, all returned at once: search, sort and paging run client-side
        vm.table = ClTable.createLocalState({
            key: 'regfee-details',
            defaultSortField: 'name',
            pageSize: 20,
            rows: function () {
                return vm.reportList;
            },
            searchFields: ['code', 'name', 'currency']
        });

        loadReport();

        function loadReport() {
            vm.isLoading = true;
            RegFeeDetails.query({congressId: CongressSelector.getSelectedCongress().id}, function (result) {
                vm.reportList = result;
                vm.isLoading = false;
                vm.table.page = 1;
                vm.table.load();
            }, function () {
                vm.isLoading = false;
            });
        }

        // one totals row per currency (amounts in different currencies can't be added up), over every row
        // matching the search; recomputed only when the filtered rows change, so digests get a stable array
        function totals() {
            var rows = vm.table.filteredRows || [];
            if (totalsCache.rows === rows) {
                return totalsCache.result;
            }
            var byCurrency = {};
            rows.forEach(function (row) {
                var currency = row.currency || '';
                var sum = byCurrency[currency];
                if (!sum) {
                    sum = byCurrency[currency] = {currency: currency};
                    SUM_FIELDS.forEach(function (field) {
                        sum[field] = 0;
                    });
                }
                SUM_FIELDS.forEach(function (field) {
                    sum[field] += row[field] || 0;
                });
            });
            totalsCache = {
                rows: rows,
                result: Object.keys(byCurrency).sort().map(function (currency) {
                    return byCurrency[currency];
                })
            };
            return totalsCache.result;
        }

        function downloadReportXls () {
            $window.location.href = '/api/regfee-details/' + CongressSelector.getSelectedCongress().id + '/download-report';
        }
    }
})();
