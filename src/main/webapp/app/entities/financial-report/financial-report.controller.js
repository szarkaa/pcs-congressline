(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('FinancialReportController', FinancialReportController);

    FinancialReportController.$inject = ['$window', 'reportFilter', 'FinancialReport', 'ClTable', 'B64Encoder', 'Confirmation'];

    function FinancialReportController ($window, reportFilter, FinancialReport, ClTable, B64Encoder, Confirmation) {
        var vm = this;

        vm.reportFilter = reportFilter;
        vm.financialReports = [];
        vm.selectedRegIds = {};
        vm.isLoading = false;

        // sortable columns after the checkbox / action columns; name is the row property,
        // label (when different) the translation key
        vm.columns = [
            {name: 'regId'}, {name: 'name'}, {name: 'regTypes'}, {name: 'payingGroupName'}, {name: 'country'}, {name: 'city'},
            {name: 'workplace', label: 'workingPlace'}, {name: 'phone'}, {name: 'email'},
            {name: 'personCost', amount: true}, {name: 'personPaid', amount: true}, {name: 'personToPay', amount: true},
            {name: 'groupCost', amount: true}, {name: 'groupPaid', amount: true}, {name: 'groupToPay', amount: true},
            {name: 'totalCost', amount: true}, {name: 'totalPaid', amount: true}, {name: 'totalToPay', amount: true},
            {name: 'currency'}, {name: 'remark'}
        ];

        // the report endpoint returns every row at once, so sort and paging run client-side
        vm.table = ClTable.createLocalState({
            key: 'financial-report',
            defaultSortField: 'name',
            pageSize: 20,
            rows: function () {
                return vm.financialReports;
            },
            searchFields: []
        });
        vm.table.keyword = '';

        vm.loadAll = loadAll;
        vm.setParticipantsToPay = setParticipantsToPay;
        vm.downloadReportXls = downloadReportXls;
        vm.printConfirmation = printConfirmation;
        vm.showRegistrationDetails = showRegistrationDetails;
        vm.balanceClass = balanceClass;
        vm.getSelectedRegIds = getSelectedRegIds;
        vm.selectedCount = selectedCount;
        vm.isAnyRegIdSelected = isAnyRegIdSelected;
        vm.isPageSelected = isPageSelected;
        vm.togglePageSelection = togglePageSelection;
        vm.selectAll = selectAll;
        vm.clearRegIdSelection = clearRegIdSelection;

        loadAll();

        function loadAll() {
            vm.isLoading = true;
            FinancialReport.query({query: encodedFilter()}, function (result) {
                vm.financialReports = result;
                vm.isLoading = false;
                clearRegIdSelection();
                vm.table.page = 1;
                vm.table.load();
            }, function () {
                vm.isLoading = false;
            });
        }

        function setParticipantsToPay(value) {
            if (vm.reportFilter.participantsToPay !== value) {
                vm.reportFilter.participantsToPay = value;
                loadAll();
            }
        }

        function encodedFilter() {
            return B64Encoder.encode(angular.toJson({
                participantsToPay: vm.reportFilter.participantsToPay,
                congressId: vm.reportFilter.congressId,
                registrationIds: []
            }));
        }

        function downloadReportXls () {
            $window.location.href = '/api/financial-report/download?query=' + encodedFilter();
        }

        function showRegistrationDetails(id) {
            $window.open('/#/administration/registrations/' + id, '_blank');
        }

        // outstanding amounts in pink, overpayments in teal
        function balanceClass(amount) {
            if (amount > 0) {
                return 'cl-amount--due';
            }
            return amount < 0 ? 'cl-amount--over' : '';
        }

        function printConfirmation(registrationId, countryCode) {
            Confirmation.printConfirmation(createConfirmationForPrinting(registrationId, countryCode, ''));
        }

        function createConfirmationForPrinting(registrationId, countryCode, customConfirmationEmail) {
            var conf = {};
            conf.language = countryCode && countryCode !== 'HU' ? 'en' : 'hu';
            conf.confirmationTitleType = 'CONFIRMATION';
            conf.optionalText = '';
            conf.registrationId = registrationId;
            conf.customConfirmationEmail = customConfirmationEmail;
            conf.ignoredChargeableItemIdList = [];
            conf.ignoredChargedServiceIdList = [];
            return conf;
        }

        function getSelectedRegIds() {
            var regIdList = [];
            angular.forEach(vm.selectedRegIds, function (selected, id) {
                if (selected) {
                    regIdList.push(parseInt(id, 10));
                }
            });
            return regIdList;
        }

        function selectedCount() {
            return getSelectedRegIds().length;
        }

        function isAnyRegIdSelected() {
            return selectedCount() > 0;
        }

        function clearRegIdSelection() {
            vm.selectedRegIds = {};
        }

        function isPageSelected() {
            var rows = vm.table.pageRows;
            if (!rows || !rows.length) {
                return false;
            }
            return rows.every(function (row) {
                return vm.selectedRegIds[row.id.toString()];
            });
        }

        // the header checkbox works on the visible page; "select all" in the selection bar extends it to every page
        function togglePageSelection() {
            var select = !isPageSelected();
            angular.forEach(vm.table.pageRows, function (row) {
                if (select) {
                    vm.selectedRegIds[row.id.toString()] = true;
                } else {
                    delete vm.selectedRegIds[row.id.toString()];
                }
            });
        }

        function selectAll() {
            angular.forEach(vm.financialReports, function (row) {
                vm.selectedRegIds[row.id.toString()] = true;
            });
        }
    }
})();
