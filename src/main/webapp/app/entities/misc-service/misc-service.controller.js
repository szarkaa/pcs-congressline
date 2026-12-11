(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('MiscServiceController', MiscServiceController);

    MiscServiceController.$inject = ['$scope', '$state', 'MiscService', 'ClTable', 'CongressSelector'];

    function MiscServiceController ($scope, $state, MiscService, ClTable, CongressSelector) {
        var vm = this;

        vm.table = ClTable.createState({
            key: 'misc-service',
            defaultSortField: 'name',
            defaultSortDir: 'asc',
            fetch: fetchPage
        });

        vm.table.load();

        function fetchPage (params) {
            MiscService.queryPage({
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
