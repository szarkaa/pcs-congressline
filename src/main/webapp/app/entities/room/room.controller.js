(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('RoomController', RoomController);

    RoomController.$inject = ['Room', 'congressHotel', 'ClTable'];

    function RoomController (Room, congressHotel, ClTable) {
        var vm = this;

        vm.congressHotel = congressHotel;
        vm.occupancyPercent = occupancyPercent;
        vm.occupancyLevel = occupancyLevel;
        vm.hasReservations = hasReservations;

        vm.table = ClTable.createState({
            key: 'room',
            defaultSortField: 'roomType',
            defaultSortDir: 'asc',
            fetch: fetchPage
        });

        vm.table.load();

        function hasReservations (room) {
            return !!room.reservations && Object.keys(room.reservations).length > 0;
        }

        // share of the room quantity reserved on a day, capped at 100 for the fill bar
        function occupancyPercent (reserved, quantity) {
            if (!quantity) {
                return reserved ? 100 : 0;
            }
            return Math.min(100, Math.round(reserved / quantity * 100));
        }

        // chip colour: '' (teal, rooms left), 'high' (orange, 75% or more) or 'full' (pink, none left)
        function occupancyLevel (reserved, quantity) {
            var percent = occupancyPercent(reserved, quantity);
            if (percent >= 100) {
                return 'full';
            }
            return percent >= 75 ? 'high' : '';
        }

        function fetchPage (params) {
            Room.queryPage({
                congressHotelId: vm.congressHotel.id,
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
