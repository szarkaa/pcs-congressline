(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('HotelSummarySelectionDialogController', HotelSummarySelectionDialogController);

    HotelSummarySelectionDialogController.$inject = ['$timeout', '$state', '$scope', '$stateParams', '$uibModalInstance', 'listFilter', 'CongressHotel', 'CongressSelector', 'HotelSummaryFilter'];

    function HotelSummarySelectionDialogController ($timeout, $state, $scope, $stateParams, $uibModalInstance, listFilter, CongressHotel, CongressSelector, HotelSummaryFilter) {
        var vm = this;

        // edit a copy, so cancelling leaves the page's current hotel untouched
        vm.listFilter = angular.copy(listFilter);
        vm.clear = clear;
        vm.select = select;
        CongressHotel.queryByCongress({id: CongressSelector.getSelectedCongress().id}, function(result) {
            vm.congressHotels = result;
        });

        function clear () {
            $uibModalInstance.dismiss('cancel');
            $state.go('hotel-summary');
        }

        function select () {
            vm.isSaving = true;
            // apply the choice to the filter the page holds (the dialog edited a copy), then store it and reload the page
            listFilter.congressHotel = vm.listFilter.congressHotel;
            HotelSummaryFilter.setHotelSummaryFilter(listFilter);
            $uibModalInstance.close();
            $state.go('hotel-summary', null, {reload: 'hotel-summary'});
            vm.isSaving = false;
        }

    }
})();
