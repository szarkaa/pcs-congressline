(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('PayingGroupItemController', PayingGroupItemController);

    PayingGroupItemController.$inject = ['$scope', '$state', 'PayingGroupItem', 'payingGroup', 'ClTable'];

    function PayingGroupItemController ($scope, $state, PayingGroupItem, payingGroup, ClTable) {
        var vm = this;

        vm.payingGroup = payingGroup;

        vm.table = ClTable.createState({
            key: 'paying-group-item',
            defaultSortField: 'name',
            defaultSortDir: 'asc',
            fetch: fetchPage
        });

        vm.table.load();

        function fetchPage (params) {
            PayingGroupItem.queryPage({
                payingGroupId: vm.payingGroup.id,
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
