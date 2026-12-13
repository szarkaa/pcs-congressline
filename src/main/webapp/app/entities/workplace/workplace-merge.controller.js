(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('WorkplaceMergeController', WorkplaceMergeController);

    WorkplaceMergeController.$inject = ['$stateParams', 'entity', 'selectedWorkplaces', 'Workplace', 'ClTable', 'CongressSelector'];

    function WorkplaceMergeController ($stateParams, entity, selectedWorkplaces, Workplace, ClTable, CongressSelector) {
        var vm = this;

        vm.workplace = entity;
        vm.selectedWorkplaces = selectedWorkplaces;
        vm.isAnyWorkplaceSelected = isAnyWorkplaceSelected;
        // inherited from the workplace list filtered to similar names: offer only those for merging
        vm.similarIds = $stateParams.ids ? $stateParams.ids.split(',') : null;
        vm.table = ClTable.createState({
            key: 'workplace-merge',
            defaultSortField: 'name',
            defaultSortDir: 'asc',
            fetch: fetchPage
        });

        if (vm.similarIds) {
            vm.table.keyword = '';
        }
        vm.table.load();

        function fetchPage (params) {
            Workplace.queryPageExcluding({
                congressId: CongressSelector.getSelectedCongress().id,
                excludeId: vm.workplace.id,
                page: params.page,
                size: params.size,
                sort: params.sort,
                keyword: params.keyword,
                ids: vm.similarIds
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
