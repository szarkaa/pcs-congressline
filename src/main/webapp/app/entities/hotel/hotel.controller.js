(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('HotelController', HotelController);

    HotelController.$inject = ['Hotel', 'ClTable'];

    function HotelController (Hotel, ClTable) {
        var vm = this;

        vm.table = ClTable.createState({
            key: 'hotel',
            defaultSortField: 'name',
            defaultSortDir: 'asc',
            fetch: fetchPage
        });

        vm.table.load();

        function fetchPage (params) {
            Hotel.queryPage(params, function (result, headers) {
                vm.table.applyResult(result, Number(headers('X-Total-Count')));
            });
        }
    }
})();
