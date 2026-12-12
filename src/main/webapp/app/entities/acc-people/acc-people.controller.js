(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('AccPeopleController', AccPeopleController);

    AccPeopleController.$inject = ['registration', 'registrationRegistrationType', 'accPeoples'];

    function AccPeopleController (registration, registrationRegistrationType, accPeoples) {
        var vm = this;

        vm.registration = registration;
        vm.registrationRegistrationType = registrationRegistrationType;
        vm.accPeoples = accPeoples;
        vm.canAdd = canAdd;

        // a registration type only covers as many accompanying people as were booked on it
        function canAdd () {
            return vm.registrationRegistrationType.accPeople > vm.accPeoples.length;
        }
    }
})();
