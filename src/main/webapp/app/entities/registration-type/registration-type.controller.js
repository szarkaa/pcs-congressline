(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('RegistrationTypeController', RegistrationTypeController);

    RegistrationTypeController.$inject = ['$scope', '$state', 'RegistrationType', 'ClTable', 'CongressSelector'];

    function RegistrationTypeController ($scope, $state, RegistrationType, ClTable, CongressSelector) {
        var vm = this;

        vm.table = ClTable.createState({
            key: 'registration-type',
            defaultSortField: 'name',
            defaultSortDir: 'asc',
            fetch: fetchPage
        });

        vm.table.load();

        function fetchPage (params) {
            RegistrationType.queryPage({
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
