(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('CountryController', CountryController);

    CountryController.$inject = ['$scope', '$state', 'Country', 'ClTable'];

    function CountryController ($scope, $state, Country, ClTable) {
        var vm = this;

        vm.table = ClTable.createState({
            key: 'country',
            defaultSortField: 'name',
            defaultSortDir: 'asc',
            fetch: fetchPage
        });

        vm.table.load();

        function fetchPage (params) {
            Country.queryPage(params, function (result, headers) {
                vm.table.applyResult(result, Number(headers('X-Total-Count')));
            });
        }
    }
})();
