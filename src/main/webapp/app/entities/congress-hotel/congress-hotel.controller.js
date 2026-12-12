(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('CongressHotelController', CongressHotelController);

    CongressHotelController.$inject = ['CongressHotel', 'CongressSelector', 'ClTable'];

    function CongressHotelController (CongressHotel, CongressSelector, ClTable) {
        var vm = this;

        vm.table = ClTable.createState({
            key: 'congress-hotel',
            defaultSortField: 'hotel.name',
            defaultSortDir: 'asc',
            fetch: fetchPage
        });

        vm.table.load();

        function fetchPage (params) {
            CongressHotel.queryPage({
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
