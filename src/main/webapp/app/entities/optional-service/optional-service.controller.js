(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('OptionalServiceController', OptionalServiceController);

    OptionalServiceController.$inject = ['$scope', '$state', 'OptionalService', 'ClTable', 'CongressSelector'];

    function OptionalServiceController ($scope, $state, OptionalService, ClTable, CongressSelector) {
        var vm = this;

        vm.table = ClTable.createState({
            key: 'optional-service',
            defaultSortField: 'name',
            defaultSortDir: 'asc',
            fetch: fetchPage
        });

        vm.table.load();

        function fetchPage (params) {
            OptionalService.queryPage({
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
