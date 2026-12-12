(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('SharedRoomReservationDialogController', SharedRoomReservationDialogController);

    SharedRoomReservationDialogController.$inject = ['$scope', '$stateParams', '$uibModalInstance', 'roomReservations', 'RoomReservation', 'registrationCurrency', 'ClTable'];

    function SharedRoomReservationDialogController($scope, $stateParams, $uibModalInstance, roomReservations, RoomReservation, registrationCurrency, ClTable) {
        var vm = this;

        vm.save = save;
        vm.clear = clear;

        // the shared reservations of the congress are loaded in one go, so search /
        // sort / paging run client-side; only rooms in the registration's currency can be joined
        vm.table = ClTable.createLocalState({
            key: 'shared-room-reservation',
            defaultSortField: 'id',
            pageSize: 10,
            rows: function () {
                return roomReservations.filter(function (rr) {
                    return !registrationCurrency || rr.currency === registrationCurrency;
                });
            },
            searchFields: ['id', 'hotelName', 'roomType', 'roomMates']
        });
        vm.table.keyword = '';
        vm.table.loading = true;
        roomReservations.$promise.then(vm.table.load, function () {
            vm.table.applyResult([], 0);
        });

        function save (rrId) {
            vm.isSaving = true;
            vm.serverError = null;
            RoomReservation.saveShared({
                registrationId: $stateParams.registrationId,
                rrId: rrId
            }, onSaveSuccess, onSaveError);
        }

        function onSaveSuccess (result) {
            $scope.$emit('pcsApp:sharedRoomReservationUpdate', result);
            $uibModalInstance.close(result);
        }

        function onSaveError (httpResponse) {
            vm.isSaving = false;
            vm.serverError = (httpResponse && httpResponse.headers && httpResponse.headers('X-pcsApp-error')) || 'error.internalServerError';
        }

        function clear () {
            $uibModalInstance.dismiss('cancel');
        }
    }
})();
