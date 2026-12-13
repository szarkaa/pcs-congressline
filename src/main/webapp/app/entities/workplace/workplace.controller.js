(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('WorkplaceController', WorkplaceController);

    WorkplaceController.$inject = ['$scope', '$state', '$stateParams', 'Workplace', 'ClTable', 'CongressSelector', 'isPartner'];

    function WorkplaceController ($scope, $state, $stateParams, Workplace, ClTable, CongressSelector, isPartner) {
        var vm = this;

        vm.isPartner = isPartner;
        // set when coming from the home page's similar workplace names: only those workplaces are listed
        vm.similarIds = !isPartner && $stateParams.ids ? $stateParams.ids.split(',') : null;
        vm.table = ClTable.createState({
            key: isPartner ? 'partner' : 'workplace',
            defaultSortField: 'name',
            defaultSortDir: 'asc',
            fetch: fetchPage
        });

        if (vm.similarIds) {
            vm.table.keyword = ''; // a remembered search would hide some of them
        }
        vm.table.load();

        function fetchPage (params) {
            var congressId = isPartner ? 0 : CongressSelector.getSelectedCongress().id;
            Workplace.queryPage({
                congressId: congressId,
                page: params.page,
                size: params.size,
                sort: params.sort,
                keyword: params.keyword,
                ids: vm.similarIds
            }, function (result, headers) {
                vm.table.applyResult(result, Number(headers('X-Total-Count')));
            });
        }
    }
})();
