(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('PayingGroupController', PayingGroupController);

    PayingGroupController.$inject = ['$scope', '$state', 'PayingGroup', 'ClTable', 'CongressSelector'];

    function PayingGroupController ($scope, $state, PayingGroup, ClTable, CongressSelector) {
        var vm = this;

        vm.table = ClTable.createState({
            key: 'paying-group',
            defaultSortField: 'name',
            defaultSortDir: 'asc',
            fetch: fetchPage
        });

        vm.table.load();

        function fetchPage (params) {
            PayingGroup.queryPage({
                congressId: CongressSelector.getSelectedCongress().id,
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
