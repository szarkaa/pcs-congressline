(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('CongressHotelSelectionController', CongressHotelSelectionController);

    CongressHotelSelectionController.$inject = ['CongressHotel', 'CongressSelector', 'Hotel', 'ClTable'];

    function CongressHotelSelectionController (CongressHotel, CongressSelector, Hotel, ClTable) {
        var vm = this;

        // checkbox state per hotel id; a hotel is selected when the congress has a congress hotel for it
        vm.selectedHotels = {};
        vm.congressHotels = [];
        vm.toggleHotelSelection = toggleHotelSelection;

        // every hotel (paged, searchable, sortable) - the congress' own hotels are loaded in full once,
        // they only drive the checkboxes
        vm.table = ClTable.createState({
            key: 'congress-hotel-selection',
            defaultSortField: 'name',
            defaultSortDir: 'asc',
            fetch: fetchPage
        });

        CongressHotel.queryByCongress({id: CongressSelector.getSelectedCongress().id}, function (result) {
            vm.congressHotels = result;
            for (var i = 0; i < vm.congressHotels.length; i++) {
                vm.selectedHotels[vm.congressHotels[i].hotelId.toString()] = true;
            }
        });

        vm.table.load();

        function fetchPage (params) {
            Hotel.queryPage(params, function (result, headers) {
                vm.table.applyResult(result, Number(headers('X-Total-Count')));
            });
        }

        // called after the checkbox already flipped its model - the real state is vm.congressHotels,
        // and the checkbox is put back to it if the request fails
        function toggleHotelSelection(hotelId) {
            var congressHotel = getCongressHotel(hotelId);
            if (congressHotel) {
                CongressHotel.delete({id: congressHotel.id},
                    function () {
                        removeCongressHotel(hotelId);
                        vm.selectedHotels[hotelId.toString()] = false;
                    },
                    function () {
                        vm.selectedHotels[hotelId.toString()] = true;
                    });
            } else {
                CongressHotel.save({id: null, congressId: CongressSelector.getSelectedCongress().id, hotelId: hotelId},
                    function (result) {
                        vm.congressHotels.push(result);
                        vm.selectedHotels[hotelId.toString()] = true;
                    },
                    function () {
                        vm.selectedHotels[hotelId.toString()] = false;
                    });
            }
        }

        function getCongressHotel(hotelId) {
            for (var i = 0; i < vm.congressHotels.length; i++) {
                if (vm.congressHotels[i].hotelId === hotelId) {
                    return vm.congressHotels[i];
                }
            }
            return null;
        }

        function removeCongressHotel(hotelId) {
            for (var i = 0; i < vm.congressHotels.length; i++) {
                if (vm.congressHotels[i].hotelId === hotelId) {
                    vm.congressHotels.splice(i, 1);
                    break;
                }
            }
        }
    }
})();
