(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('RateController', RateController);

    RateController.$inject = ['$scope', '$state', 'Rate', 'ClTable'];

    function RateController ($scope, $state, Rate, ClTable) {
        var vm = this;

        vm.table = ClTable.createState({
            key: 'rate',
            defaultSortField: 'valid',
            defaultSortDir: 'desc',
            fetch: fetchPage
        });

        vm.table.load();

        function fetchPage (params) {
            Rate.queryPage(params, function (result, headers) {
                vm.table.applyResult(result, Number(headers('X-Total-Count')));
            });
        }
    }
})();
