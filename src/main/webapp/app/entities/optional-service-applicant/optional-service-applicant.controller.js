(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('OptionalServiceApplicantController', OptionalServiceApplicantController);

    OptionalServiceApplicantController.$inject = ['$window', 'OptionalServiceApplicant', 'ClTable', 'listFilter'];

    function OptionalServiceApplicantController ($window, OptionalServiceApplicant, ClTable, listFilter) {
        var vm = this;

        vm.listFilter = listFilter;
        vm.rows = [];
        vm.isLoading = false;
        vm.hasSelection = hasSelection;
        vm.downloadReportXls = downloadReportXls;

        // name is the row property sorted by, label (when different) the translation key
        vm.columns = [
            {name: 'regId'}, {name: 'optionalService'}, {name: 'lastName'}, {name: 'firstName'}, {name: 'email'},
            {name: 'numOfApplicants', label: 'applicants', amount: true}, {name: 'country'}, {name: 'currency'},
            {name: 'orderedPrice', amount: true}, {name: 'paid', amount: true}, {name: 'hotel'},
            {name: 'payingGroupName', label: 'payingGroup'}, {name: 'groupCost', amount: true}, {name: 'paidByGroup', amount: true}
        ];

        // the report endpoint returns every order at once, so search, sort and paging run client-side
        vm.table = ClTable.createLocalState({
            key: 'optional-service-applicant',
            defaultSortField: 'optionalService',
            pageSize: 20,
            rows: function () {
                return vm.rows;
            },
            searchFields: ['regId', 'optionalService', 'lastName', 'firstName', 'email', 'country', 'hotel', 'payingGroupName']
        });

        loadAll();

        function hasSelection() {
            return !!(vm.listFilter.optionalServices && vm.listFilter.optionalServices.length);
        }

        function selectedIds() {
            return vm.listFilter.optionalServices.map(function (service) {
                return service.id;
            }).join(',');
        }

        function loadAll() {
            if (!hasSelection()) {
                return;
            }
            vm.isLoading = true;
            OptionalServiceApplicant.query({optionalServiceIds: selectedIds()}, function (result) {
                vm.rows = result;
                vm.isLoading = false;
                vm.table.page = 1;
                vm.table.load();
            }, function () {
                vm.isLoading = false;
            });
        }

        function downloadReportXls () {
            $window.location.href = '/api/optional-service-applicants/' + selectedIds() + '/download-report';
        }
    }
})();
