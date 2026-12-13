(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('RoomReservationByRoomController', RoomReservationByRoomController);

    RoomReservationByRoomController.$inject = ['$state', '$window', 'RoomReservationByRoom', 'ClTable', 'CongressSelector', 'listFilter', 'RoomReservationByRoomFilter'];

    function RoomReservationByRoomController ($state, $window, RoomReservationByRoom, ClTable, CongressSelector, listFilter, RoomReservationByRoomFilter) {
        var vm = this;

        vm.listFilter = listFilter;
        vm.rows = [];
        vm.isLoading = false;
        vm.downloadReportXls = downloadReportXls;
        vm.resetReport = resetReport;
        vm.balanceClass = balanceClass;

        // name is the row property sorted by and its translation key
        vm.columns = [
            {name: 'roomType'}, {name: 'regId'}, {name: 'name'}, {name: 'email'}, {name: 'country'},
            {name: 'arrivalDate'}, {name: 'departureDate'}, {name: 'nights', amount: true},
            {name: 'personCost', amount: true}, {name: 'personPaid', amount: true}, {name: 'personToPay', amount: true},
            {name: 'groupCost', amount: true}, {name: 'groupPaid', amount: true}, {name: 'groupToPay', amount: true},
            {name: 'totalCost', amount: true}, {name: 'totalPaid', amount: true}, {name: 'totalToPay', amount: true},
            {name: 'currency'}, {name: 'payingGroupName'}, {name: 'comment'}
        ];

        // the report endpoint returns every room of the hotel at once, so search, sort and paging run client-side
        vm.table = ClTable.createLocalState({
            key: 'room-reservation-by-room',
            defaultSortField: 'name',
            rows: function () {
                return vm.rows;
            },
            searchFields: ['regId', 'name', 'email', 'country', 'roomType', 'payingGroupName', 'comment']
        });

        loadAll();

        function loadAll() {
            if (!vm.listFilter.congressHotel) {
                return;
            }
            vm.isLoading = true;
            RoomReservationByRoom.query({
                meetingCode: CongressSelector.getSelectedCongress().meetingCode,
                hotelId: vm.listFilter.congressHotel.hotelId
            }, function (result) {
                vm.rows = result;
                vm.isLoading = false;
                vm.table.page = 1;
                vm.table.load();
            }, function () {
                vm.isLoading = false;
            });
        }

        function downloadReportXls () {
            $window.location.href = '/api/room-reservation-by-rooms/' + CongressSelector.getSelectedCongress().meetingCode
                + '/' + vm.listFilter.congressHotel.hotelId.toString() + '/download-report';
        }

        // outstanding amounts in pink, overpayments in teal
        function balanceClass(amount) {
            if (amount > 0) {
                return 'cl-amount--due';
            }
            return amount < 0 ? 'cl-amount--over' : '';
        }

        // back to the default: forget the remembered selection and show the empty "select first" state
        function resetReport () {
            RoomReservationByRoomFilter.setRoomReservationByRoomFilter(null);
            $state.go('room-reservation-by-room', null, {reload: 'room-reservation-by-room'});
        }
    }
})();
