(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('OptionalProgramsMembersController', OptionalProgramsMembersController);

    OptionalProgramsMembersController.$inject = ['$window', 'OptionalProgramsMembers', 'ClTable', 'CongressSelector'];

    function OptionalProgramsMembersController ($window, OptionalProgramsMembers, ClTable, CongressSelector) {
        var vm = this;

        vm.rows = [];
        vm.isLoading = false;
        vm.downloadReportXls = downloadReportXls;
        vm.occupancy = occupancy;
        vm.occupancyClass = occupancyClass;

        // name is the row property sorted by, label (when different) the translation key
        vm.columns = [
            {name: 'program'}, {name: 'name'}, {name: 'startDate', label: 'start'}, {name: 'endDate', label: 'end'},
            {name: 'price', amount: true}, {name: 'currency'},
            {name: 'numberOfApplicants', label: 'applicantsNumber', amount: true}, {name: 'maxPerson', label: 'maxCapacity', amount: true}
        ];

        // the report endpoint returns every optional service at once, so search, sort and paging run client-side
        vm.table = ClTable.createLocalState({
            key: 'optional-programs-members',
            defaultSortField: 'name',
            pageSize: 20,
            rows: function () {
                return vm.rows;
            },
            searchFields: ['program', 'name', 'currency']
        });

        loadAll();

        function loadAll() {
            vm.isLoading = true;
            OptionalProgramsMembers.query({congressId: CongressSelector.getSelectedCongress().id}, function (result) {
                vm.rows = result;
                vm.isLoading = false;
                vm.table.page = 1;
                vm.table.load();
            }, function () {
                vm.isLoading = false;
            });
        }

        function downloadReportXls () {
            $window.location.href = '/api/optional-program-members/' + CongressSelector.getSelectedCongress().id.toString() + '/download-report';
        }

        // applicants as a percentage of the capacity (rows without a capacity show no meter)
        function occupancy(row) {
            return Math.round(100 * (row.numberOfApplicants || 0) / row.maxPerson);
        }

        function occupancyClass(row) {
            var percent = occupancy(row);
            if (percent >= 100) {
                return 'cl-meter__fill--full';
            }
            return percent >= 80 ? 'cl-meter__fill--high' : '';
        }
    }
})();
