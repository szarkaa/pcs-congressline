(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('RegistrationDialogController', RegistrationDialogController);

    RegistrationDialogController.$inject = ['$timeout', '$scope', '$state', 'registration', 'Registration',
        'workplaces', 'countries', 'registrationRegistrationTypes', 'roomReservations', 'orderedOptionalServices', 'chargedServices'];

    function RegistrationDialogController ($timeout, $scope, $state, registration, Registration,
       workplaces, countries, registrationRegistrationTypes, roomReservations, orderedOptionalServices, chargedServices) {
        var vm = this;
        vm.registration = registration;

        vm.clear = clear;
        vm.datePickerOpenStatus = {};
        vm.openCalendar = openCalendar;
        vm.save = save;
        vm.setShortName = setShortName;
        vm.copyWorkplace = copyWorkplace;
        vm.copyInvoiceDataFromReg = copyInvoiceDataFromReg;
        vm.copyInvoiceDataFromWorkplace = copyInvoiceDataFromWorkplace;
        vm.isDateOfAppLocked = isDateOfAppLocked;
        vm.workplaces = workplaces;
        vm.countries = countries;
        vm.registrationRegistrationTypes = registrationRegistrationTypes;
        vm.roomReservations = roomReservations;
        vm.orderedOptionalServices = orderedOptionalServices;
        vm.chargedServices = chargedServices;

        $timeout(function (){
            angular.element('#field_title').focus();
        });

        function save () {
            vm.isSaving = true;
            vm.serverError = null;
            // send a copy: the selected workplace / countries stay on the form if the save fails
            var payload = toViewModel(vm.registration);
            if (payload.id !== null) {
                Registration.update(payload, onSaveSuccess, onSaveError);
            } else {
                Registration.save(payload, onSaveSuccess, onSaveError);
            }
        }

        function isDateOfAppLocked() {
            return !!vm.registration.regId && !!(vm.registrationRegistrationTypes.length || vm.roomReservations.length ||
                vm.orderedOptionalServices.length || vm.chargedServices.length);
        }

        function clear() {
            $state.go('registration');
        }

        function onSaveSuccess (result) {
            $scope.$emit('pcsApp:registrationUpdate', result);
            //vm.isSaving = false;
            $state.go('registration', {registrationId: result.id}, { reload: true });
        }

        function onSaveError (httpResponse) {
            vm.isSaving = false;
            vm.serverError = (httpResponse && httpResponse.headers && httpResponse.headers('X-pcsApp-error')) || 'error.internalServerError';
        }

        function toViewModel(registration) {
            var payload = angular.copy(registration);
            payload.workplaceId = payload.workplace ? payload.workplace.id : null;
            payload.countryId = payload.country ? payload.country.id : null;
            payload.invoiceCountryId = payload.invoiceCountry ? payload.invoiceCountry.id : null;
            delete payload.workplace;
            delete payload.country;
            delete payload.invoiceCountry;
            return payload;
        }

        function copyWorkplace() {
            if (vm.registration.workplace) {
                var workplace = vm.registration.workplace;
                // the country ui-select binds the whole country object, not its id
                vm.registration.country = workplace.country ? workplace.country : null;
                vm.registration.zipCode = workplace.zipCode;
                vm.registration.city = workplace.city;
                vm.registration.street = workplace.street;
                vm.registration.email = workplace.email;
            }
        }

        vm.datePickerOpenStatus.dateOfApp = false;

        function openCalendar (date) {
            vm.datePickerOpenStatus[date] = true;
        }

        function setShortName() {
            if (!vm.registration.shortName && vm.registration.firstName) {
                vm.registration.shortName = vm.registration.firstName.charAt(0).toUpperCase() + '.';
            }
        }

        function copyInvoiceDataFromReg() {
            vm.registration.invoiceName = vm.registration.lastName + ' ' + vm.registration.firstName;
            vm.registration.invoiceCountry = vm.registration.country;
            vm.registration.invoiceZipCode = vm.registration.zipCode;
            vm.registration.invoiceCity = vm.registration.city;
            vm.registration.invoiceAddress = vm.registration.street;
        }

        function copyInvoiceDataFromWorkplace() {
            if (vm.registration.workplace) {
                var workplace = vm.registration.workplace;
                vm.registration.invoiceName = workplace.name;
                vm.registration.invoiceCountry = workplace.country ? workplace.country : null;
                vm.registration.invoiceZipCode = workplace.zipCode;
                vm.registration.invoiceCity = workplace.city;
                vm.registration.invoiceAddress = workplace.street;
                vm.registration.invoiceTaxNumber = workplace.vatRegNumber;
            }
        }
    }
})();
