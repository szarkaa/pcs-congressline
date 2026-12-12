(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('GroupDiscountPaymentController', GroupDiscountPaymentController);

    GroupDiscountPaymentController.$inject = ['$scope', '$state', 'GroupDiscountPayment', 'ClTable', 'CongressSelector'];

    function GroupDiscountPaymentController ($scope, $state, GroupDiscountPayment, ClTable, CongressSelector) {
        var vm = this;

        vm.table = ClTable.createState({
            key: 'group-discount-payment',
            defaultSortField: 'dateOfPayment',
            defaultSortDir: 'desc',
            fetch: fetchPage
        });

        vm.table.load();

        function fetchPage (params) {
            GroupDiscountPayment.queryPage({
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
