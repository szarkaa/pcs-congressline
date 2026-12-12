(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('RegistrationController', RegistrationController);

    RegistrationController.$inject = ['$scope', '$rootScope', '$stateParams', 'registration', 'registrationRegistrationTypes',
        'roomReservations', 'orderedOptionalServices', 'chargedServices', 'Registration', 'registrationArray'];

    function RegistrationController ($scope, $rootScope, $stateParams, registration, registrationRegistrationTypes,
                                     roomReservations, orderedOptionalServices, chargedServices, Registration, registrationArray) {
        var vm = this;
        vm.registration = registration;
        vm.registrationArray = registrationArray;
        vm.registrationRegistrationTypes = registrationRegistrationTypes;
        vm.roomReservations = roomReservations;
        vm.orderedOptionalServices = orderedOptionalServices;
        vm.chargedServices = chargedServices;
        vm.isSaving = false;
        vm.isSavingRemark = false;
        // boolean flags shown as tag toggles; the colour is used while a flag is on
        vm.properties = [
            {name: 'presenter', color: 'orange'},
            {name: 'etiquette', color: 'orange'},
            {name: 'closed', color: 'teal'},
            {name: 'cancelled', color: 'pink'},
            {name: 'onSpot', color: 'teal'},
            {name: 'noShow', color: 'pink'}
        ];
        vm.currency = registrationCurrency();

        vm.saveCheckboxProperties = saveCheckboxProperties;
        vm.toggleProperty = toggleProperty;
        vm.save = save;
        vm.displayRRTAccPeople = displayRRTAccPeople;
        vm.firstRegId = firstRegId;
        vm.prevRegId = prevRegId;
        vm.nextRegId = nextRegId;
        vm.lastRegId = lastRegId;
        vm.hasPrevRegId = hasPrevRegId;
        vm.hasNextRegId = hasNextRegId;
        vm.currentPosition = currentPosition;
        vm.sum = sum;
        vm.grandTotal = grandTotal;
        vm.addressOf = addressOf;

        function toggleProperty(propertyName) {
            vm.registration[propertyName] = !vm.registration[propertyName];
            saveCheckboxProperties(propertyName);
        }

        function saveCheckboxProperties(propertyName) {
            vm.isSaving = true;
            Registration.update(vm.registration,
                function onSaveSuccess(result) {
                    vm.isSaving = false;
                },
                function onSaveError(result) {
                    vm.isSaving = false;
                    vm.registration[propertyName] = !vm.registration[propertyName];
                }
            );
        }

        function save() {
            vm.isSavingRemark = true;
            Registration.update(vm.registration, function () {
                vm.isSavingRemark = false;
            }, function () {
                vm.isSavingRemark = false;
            });
        }

        function registrationCurrency() {
            var lists = [vm.registrationRegistrationTypes, vm.roomReservations, vm.orderedOptionalServices], i;
            for (i = 0; i < lists.length; i++) {
                if (lists[i] && lists[i].length) {
                    return lists[i][0].chargeableItemCurrency;
                }
            }
            return '';
        }

        function sum(list, key) {
            var i, total = 0;
            for (i = 0; list && i < list.length; i++) {
                total += Number(list[i][key]) || 0;
            }
            return total;
        }

        function grandTotal() {
            return sum(vm.registrationRegistrationTypes, 'chargeableItemPrice') +
                sum(vm.roomReservations, 'chargeableItemPrice') +
                sum(vm.orderedOptionalServices, 'chargeableItemPrice');
        }

        function addressOf(zipCode, city, street, country) {
            return [zipCode, city, street, country && country.name].filter(function (part) {
                return !!part;
            }).join(', ');
        }

        function currentPosition() {
            return indexOfRegistrationId(vm.registration.id) + 1;
        }

        function displayRRTAccPeople(rrt) {
            return rrt.registrationTypeType === 'ACCOMPANYING_FEE' ? rrt.accPeople : '';
        }

        function firstRegId() {
            return vm.registrationArray[0] && vm.registrationArray[0].id;
        }

        function prevRegId() {
            return vm.registration && vm.registrationArray[indexOfRegistrationId(vm.registration.id) - 1] && vm.registrationArray[indexOfRegistrationId(vm.registration.id) - 1].id;
        }

        function nextRegId() {
            if (!vm.registration && vm.registrationArray.length) {
                return vm.registrationArray[0].id;
            } else {
                return vm.registration && vm.registrationArray[indexOfRegistrationId(vm.registration.id) + 1] && vm.registrationArray[indexOfRegistrationId(vm.registration.id) + 1].id;
            }
        }

        function lastRegId() {
            return vm.registrationArray[vm.registrationArray.length - 1] && vm.registrationArray[vm.registrationArray.length - 1].id;
        }

        function hasPrevRegId() {
            return vm.registration && indexOfRegistrationId(vm.registration.id) > 0;
        }

        function hasNextRegId() {
            return (!vm.registration && vm.registrationArray.length) || (vm.registration && indexOfRegistrationId(vm.registration.id) < vm.registrationArray.length - 1);
        }

        function indexOfRegistrationId(id) {
            var i, idx = -1;
            for (i = 0; i < vm.registrationArray.length; i++) {
                if (id === vm.registrationArray[i].id) {
                    idx = i;
                    break;
                }
            }
            return idx;
        }

    }

})();
