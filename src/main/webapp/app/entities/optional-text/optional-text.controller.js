(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('OptionalTextController', OptionalTextController);

    OptionalTextController.$inject = ['$scope', '$state', 'OptionalText', 'ClTable', 'CongressSelector'];

    function OptionalTextController ($scope, $state, OptionalText, ClTable, CongressSelector) {
        var vm = this;

        vm.table = ClTable.createState({
            key: 'optional-text',
            defaultSortField: 'name',
            defaultSortDir: 'asc',
            fetch: fetchPage
        });

        vm.table.load();

        function fetchPage (params) {
            OptionalText.queryPage({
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
