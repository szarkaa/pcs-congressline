(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('BankAccountController', BankAccountController);

    BankAccountController.$inject = ['$scope', '$state', 'BankAccount', 'ClTable'];

    function BankAccountController ($scope, $state, BankAccount, ClTable) {
        var vm = this;

        vm.table = ClTable.createState({
            key: 'bank-account',
            defaultSortField: 'name',
            defaultSortDir: 'asc',
            fetch: fetchPage
        });

        vm.table.load();

        function fetchPage (params) {
            BankAccount.queryPage(params, function (result, headers) {
                vm.table.applyResult(result, Number(headers('X-Total-Count')));
            });
        }
    }
})();
