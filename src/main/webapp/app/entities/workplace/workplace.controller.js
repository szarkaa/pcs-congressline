(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('WorkplaceController', WorkplaceController);

    WorkplaceController.$inject = ['$scope', '$state', 'Workplace', 'ClTable', 'CongressSelector', 'isPartner'];

    function WorkplaceController ($scope, $state, Workplace, ClTable, CongressSelector, isPartner) {
        var vm = this;

        vm.isPartner = isPartner;
        vm.table = ClTable.createState({
            key: isPartner ? 'partner' : 'workplace',
            defaultSortField: 'name',
            defaultSortDir: 'asc',
            fetch: fetchPage
        });

        vm.table.load();

        function fetchPage (params) {
            var congressId = isPartner ? 0 : CongressSelector.getSelectedCongress().id;
            Workplace.queryPage({
                congressId: congressId,
                page: params.page,
                size: params.size,
                sort: params.sort,
                keyword: params.keyword
            }, function (result, headers) {
                vm.table.applyResult(result, Number(headers('X-Total-Count')));
            });
        }
    }
})();
