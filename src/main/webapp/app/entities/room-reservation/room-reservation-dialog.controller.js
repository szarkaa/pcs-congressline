(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('RoomReservationDialogController', RoomReservationDialogController);

    RoomReservationDialogController.$inject = ['$scope', '$stateParams', '$uibModalInstance', 'entity',
        'RoomReservation', 'Room', 'PayingGroupItem', 'CongressSelector', 'registrationCurrency', 'invoicedChargeableItemIds'];

    function RoomReservationDialogController ($scope, $stateParams, $uibModalInstance, entity,
        RoomReservation, Room, PayingGroupItem, CongressSelector, registrationCurrency, invoicedChargeableItemIds) {
        var vm = this;

        vm.roomReservation = {
            id: entity.id,
            roomId: entity.roomId,
            shared: entity.shared,
            arrivalDate: entity.arrivalDate,
            departureDate: entity.departureDate,
            comment: entity.comment,
            payingGroupItemId: entity.payingGroupItemId,
            registrationId: entity.registrationId
        };
        vm.invoicedChargeableItemIds = invoicedChargeableItemIds;
        vm.datePickerOpenStatus = {};
        vm.rooms = Room.queryByCongressId({id: CongressSelector.getSelectedCongress().id});
        vm.payingGroupItems = PayingGroupItem.queryByCongressAndItemType({id: CongressSelector.getSelectedCongress().id, itemType: 'HOTEL'});
        vm.registrationCurrency = registrationCurrency;

        vm.clear = clear;
        vm.save = save;
        vm.filterChargeableItemsByCurrencyCriteria = filterChargeableItemsByCurrencyCriteria;
        vm.isDateEditable = isDateEditable;
        vm.openCalendar = openCalendar;



        function clear () {
            $uibModalInstance.dismiss('cancel');
        }

        function save () {
            vm.isSaving = true;
            vm.serverError = null;
            if (vm.roomReservation.id !== null) {
                RoomReservation.update(vm.roomReservation, onSaveSuccess, onSaveError);
            } else {
                RoomReservation.save(vm.roomReservation, onSaveSuccess, onSaveError);
            }
        }

        function onSaveSuccess (result) {
            $scope.$emit('pcsApp:roomReservationUpdate', result);
            $uibModalInstance.close(result);
            //vm.isSaving = false;
        }

        function onSaveError (httpResponse) {
            vm.isSaving = false;
            vm.serverError = (httpResponse && httpResponse.headers && httpResponse.headers('X-pcsApp-error')) || 'error.internalServerError';
        }

        vm.datePickerOpenStatus.arrivalDate = false;
        vm.datePickerOpenStatus.departureDate = false;

        function openCalendar (date) {
            vm.datePickerOpenStatus[date] = true;
        }

        function filterChargeableItemsByCurrencyCriteria(obj) {
            // the filterChargeableItemsByCurrency filter calls this with its parameters as 'this', not the controller
            var params = this; // eslint-disable-line angular/controller-as-vm
            var re = new RegExp(params.searchText, 'i');
            return (!params.registrationCurrency || params.registrationCurrency === obj.currency.currency) &&
                (!params.searchText || re.test(obj.congressHotel.hotel.name) ||  re.test(obj.roomType));
        }

        function isDateEditable () {
            var editable = true;
            for (var i = 0; i < vm.invoicedChargeableItemIds.length; i++) {
                if (Number(vm.invoicedChargeableItemIds[i]) === vm.roomReservation.id) {
                    editable = false;
                    break;
                }
            }
            return editable;
        }
    }
})();
