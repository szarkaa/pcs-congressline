(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('OnlineRegDiscountCodeController', OnlineRegDiscountCodeController);

    OnlineRegDiscountCodeController.$inject = ['OnlineRegDiscountCode', 'congress', 'ClTable'];

    function OnlineRegDiscountCodeController (OnlineRegDiscountCode, congress, ClTable) {
        var vm = this;

        vm.congress = congress;

        vm.table = ClTable.createState({
            key: 'online-reg-discount-code',
            defaultSortField: 'code',
            defaultSortDir: 'asc',
            fetch: fetchPage
        });

        vm.table.load();

        function fetchPage (params) {
            OnlineRegDiscountCode.queryPageByCongressId(angular.extend({id: congress.id}, params), function (result, headers) {
                vm.table.applyResult(result, Number(headers('X-Total-Count')));
            });
        }
    }
})();
