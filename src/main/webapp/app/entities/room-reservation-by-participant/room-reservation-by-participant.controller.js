(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('RoomReservationByParticipantController', RoomReservationByParticipantController);

    RoomReservationByParticipantController.$inject = ['$window', 'RoomReservationByParticipant', 'ClTable', 'CongressSelector', 'listFilter'];

    function RoomReservationByParticipantController ($window, RoomReservationByParticipant, ClTable, CongressSelector, listFilter) {
        var vm = this;

        vm.listFilter = listFilter;
        vm.rows = [];
        vm.isLoading = false;
        vm.downloadReportXls = downloadReportXls;
        vm.balanceClass = balanceClass;

        // name is the row property sorted by, label (when different) the translation key
        vm.columns = [
            {name: 'regId'}, {name: 'lastName', label: 'name'}, {name: 'email'}, {name: 'roomType'},
            {name: 'arrivalDate'}, {name: 'departureDate'}, {name: 'nights', amount: true},
            {name: 'personCost', amount: true}, {name: 'personPaid', amount: true}, {name: 'personToPay', amount: true},
            {name: 'groupCost', amount: true}, {name: 'groupPaid', amount: true}, {name: 'groupToPay', amount: true},
            {name: 'totalCost', amount: true}, {name: 'totalPaid', amount: true}, {name: 'totalToPay', amount: true},
            {name: 'currency'}, {name: 'payingGroupName'}, {name: 'comment'}
        ];

        // the report endpoint returns every row of the hotel at once, so search, sort and paging run client-side
        vm.table = ClTable.createLocalState({
            key: 'room-reservation-by-participant',
            defaultSortField: 'lastName',
            pageSize: 20,
            rows: function () {
                return vm.rows;
            },
            searchFields: ['regId', 'lastName', 'firstName', 'email', 'roomType', 'payingGroupName', 'comment']
        });

        loadAll();

        function loadAll() {
            if (!vm.listFilter.congressHotel) {
                return;
            }
            vm.isLoading = true;
            RoomReservationByParticipant.query({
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
            $window.location.href = '/api/room-reservation-by-participants/' + CongressSelector.getSelectedCongress().meetingCode
                + '/' + vm.listFilter.congressHotel.hotelId.toString() + '/download-report';
        }

        // outstanding amounts in pink, overpayments in teal
        function balanceClass(amount) {
            if (amount > 0) {
                return 'cl-amount--due';
            }
            return amount < 0 ? 'cl-amount--over' : '';
        }
    }
})();
