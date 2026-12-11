(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('HotelDialogController', HotelDialogController);

    HotelDialogController.$inject = ['$timeout', '$uibModalInstance', 'entity', 'Hotel', 'Country'];

    function HotelDialogController ($timeout, $uibModalInstance, entity, Hotel, Country) {
        var vm = this;

        vm.hotel = entity;
        vm.clear = clear;
        vm.save = save;
        vm.countries = Country.query(function (result) {
            if (!vm.hotel.id && !vm.hotel.country) {
                vm.hotel.country = result.find(function (country) {
                    return country.code === 'HU';
                });
            }
        });

        $timeout(function (){
            angular.element('.form-group:eq(0)>input').focus();
        });

        function clear () {
            $uibModalInstance.dismiss('cancel');
        }

        function save () {
            vm.isSaving = true;
            vm.errorMessage = null;
            if (vm.hotel.id !== null) {
                Hotel.update(vm.hotel, onSaveSuccess, onSaveError);
            } else {
                Hotel.save(vm.hotel, onSaveSuccess, onSaveError);
            }
        }

        function onSaveSuccess (result) {
            $uibModalInstance.close(result);
            //vm.isSaving = false;
        }

        function onSaveError (httpResponse) {
            vm.isSaving = false;
            var errorKey = httpResponse && httpResponse.headers && httpResponse.headers('X-pcsApp-error');
            vm.errorMessage = errorKey || 'error.internalServerError';
        }


    }
})();
