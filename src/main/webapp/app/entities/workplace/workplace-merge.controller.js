(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('WorkplaceMergeController', WorkplaceMergeController);

    WorkplaceMergeController.$inject = ['entity', 'selectedWorkplaces', 'Workplace', 'ClTable', 'CongressSelector'];

    function WorkplaceMergeController (entity, selectedWorkplaces, Workplace, ClTable, CongressSelector) {
        var vm = this;

        vm.workplace = entity;
        vm.selectedWorkplaces = selectedWorkplaces;
        vm.isAnyWorkplaceSelected = isAnyWorkplaceSelected;
        vm.table = ClTable.createState({
            key: 'workplace-merge',
            defaultSortField: 'name',
            defaultSortDir: 'asc',
            fetch: fetchPage
        });

        vm.table.load();

        function fetchPage (params) {
            Workplace.queryPageExcluding({
                congressId: CongressSelector.getSelectedCongress().id,
                excludeId: vm.workplace.id,
                page: params.page,
                size: params.size,
                sort: params.sort,
                keyword: params.keyword
            }, function (result, headers) {
                vm.table.applyResult(result, Number(headers('X-Total-Count')));
            });
        }

        function isAnyWorkplaceSelected () {
            for (var prop in vm.selectedWorkplaces) {
                if (vm.selectedWorkplaces.hasOwnProperty(prop)) {
                    return true;
                }
            }
            return false;
        }
    }
})();
