(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('RoomReservationByRoomSelectionDialogController', RoomReservationByRoomSelectionDialogController);

    RoomReservationByRoomSelectionDialogController.$inject = ['$timeout', '$state', '$scope', '$stateParams', '$uibModalInstance', 'listFilter', 'CongressHotel', 'CongressSelector', 'RoomReservationByRoomFilter'];

    function RoomReservationByRoomSelectionDialogController ($timeout, $state, $scope, $stateParams, $uibModalInstance, listFilter, CongressHotel, CongressSelector, RoomReservationByRoomFilter) {
        var vm = this;

        // edit a copy, so cancelling leaves the page's current hotel untouched
        vm.listFilter = angular.copy(listFilter);
        vm.clear = clear;
        vm.select = select;
        CongressHotel.queryByCongress({id: CongressSelector.getSelectedCongress().id}, function(result) {
            vm.congressHotels = result;
        });

        $timeout(function (){
            angular.element('.form-group:eq(0)>input').focus();
        });

        function clear () {
            $uibModalInstance.dismiss('cancel');
            $state.go('room-reservation-by-room');
        }

        function select () {
            vm.isSaving = true;
            // apply the choice to the filter the page holds (the dialog edited a copy), then store it and reload the page
            listFilter.congressHotel = vm.listFilter.congressHotel;
            RoomReservationByRoomFilter.setRoomReservationByRoomFilter(listFilter);
            $uibModalInstance.close();
            $state.go('room-reservation-by-room', null, {reload: 'room-reservation-by-room'});
            vm.isSaving = false;
        }

    }
})();
