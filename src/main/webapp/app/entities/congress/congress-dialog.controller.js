(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('CongressDialogController', CongressDialogController);

    CongressDialogController.$inject = ['$timeout', '$scope', '$stateParams', '$uibModalInstance', 'entity', 'Congress', 'Country', 'Currency', 'BankAccount', 'User', 'AlertService', '$translate'];

    function CongressDialogController ($timeout, $scope, $stateParams, $uibModalInstance, entity, Congress, Country, Currency, BankAccount, User, AlertService, $translate) {
        var vm = this;

        vm.congress = {
            id: entity.id,
            meetingCode: entity.meetingCode,
            name: entity.name,
            startDate: entity.startDate,
            endDate: entity.endDate,
            contactPerson: entity.contactPerson,
            contactEmail: entity.contactEmail,
            website: entity.website,
            programNumber: entity.programNumber,
            defaultCountryId: entity.defaultCountry ? entity.defaultCountry.id : null,
            additionalBillingTextHu: entity.additionalBillingTextHu,
            additionalBillingTextEn: entity.additionalBillingTextEn,
            archive: entity.archive,
            migratedFromCongressCode: entity.migratedFromCongressCode,
            currencies: entity.currencies,
            onlineRegCurrencies: entity.onlineRegCurrencies,
            bankAccounts: entity.bankAccounts
        };

        vm.migrateFromCongress;
        vm.migrateWorkplace = true;
        vm.migrateRegType = false;
        vm.migrateHotel = false;
        vm.migrateRoom = false;
        vm.migrateOptionalService = false;
        vm.migrateOptionalText = false;

        vm.datePickerOpenStatus = {};
        vm.countries = Country.query();
        vm.currencies = Currency.query();
        vm.congresses = Congress.query();
        vm.bankAccounts = BankAccount.query();
        vm.users = User.query();
        vm.bankAccountByCurrency = {};

        vm.clear = clear;
        vm.openCalendar = openCalendar;
        vm.setCongressEndDate = setCongressEndDate;
        vm.onMigrateHotelChange = onMigrateHotelChange;
        vm.onMigrateRoomChange = onMigrateRoomChange;
        vm.save = save;

        initBankAccountsForCurrencies();

        $timeout(function (){
            angular.element('.form-group:eq(0)>input').focus();
        });

        function clear () {
            $uibModalInstance.dismiss('cancel');
        }

        function initBankAccountsForCurrencies () {
            for (var i = 0; i < vm.congress.currencies.length; i++) {
                vm.bankAccountByCurrency[vm.congress.currencies[i].currency] = null;
                for (var j = 0; j < vm.congress.bankAccounts.length; j++) {
                    if (vm.congress.bankAccounts[j].currency.currency === vm.congress.currencies[i].currency) {
                        vm.bankAccountByCurrency[vm.congress.currencies[i].currency] = vm.congress.bankAccounts[j];
                    }
                }
            }
        }

        function preProcessBankAccountsForCurrencies () {
            vm.congress.bankAccounts = [];
            for (var prop in vm.bankAccountByCurrency) {
                if (vm.bankAccountByCurrency.hasOwnProperty(prop) || vm.bankAccountByCurrency[prop]) {
                    vm.congress.bankAccounts.push(vm.bankAccountByCurrency[prop]);
                }
            }
        }

        function idOf (item) {
            return item.id;
        }

        function save () {
            vm.isSaving = true;
            vm.errorMessage = null;
            preProcessBankAccountsForCurrencies();

            vm.congress.currencyIds = vm.congress.currencies ? vm.congress.currencies.map(idOf) : [];
            // delete vm.congress.currencies;
            vm.congress.onlineRegCurrencyIds = vm.congress.onlineRegCurrencies ? vm.congress.onlineRegCurrencies.map(idOf) : [];
            // delete vm.congress.onlineRegCurrencies;
            vm.congress.bankAccountIds = vm.congress.bankAccounts ? vm.congress.bankAccounts.map(idOf) : [];
            // delete vm.congress.bankAccounts;
            if (vm.congress.id !== null) {
                Congress.update(vm.congress, onSaveSuccess, onSaveError);
            } else {
                Congress.save(vm.congress, onSaveSuccess, onSaveError);
            }
        }

        function onSaveSuccess (result) {
            $scope.$emit('pcsApp:congressUpdate', result);
            if (vm.migrateFromCongress) {
                Congress.migrateItems({from: vm.migrateFromCongress.id, to: result.id, migrateWorkplace: vm.migrateWorkplace, migrateRegType: vm.migrateRegType,
                    migrateHotel: vm.migrateHotel, migrateRoom: vm.migrateRoom, migrateOptionalService: vm.migrateOptionalService, migrateOptionalText: vm.migrateOptionalText},
                    function () {
                        notifyMigratedItems();
                        vm.congressFromCopyWp = null;
                    }, function () {
                        vm.congressFromCopyWp = null;
                    });
            }
            $uibModalInstance.close(result);
            //vm.isSaving = false;
        }

        function onSaveError (httpResponse) {
            vm.isSaving = false;
            var errorKey = httpResponse && httpResponse.headers && httpResponse.headers('X-pcsApp-error');
            vm.errorMessage = errorKey || 'error.internalServerError';
        }

        vm.datePickerOpenStatus.startDate = false;
        vm.datePickerOpenStatus.endDate = false;

        function openCalendar (date) {
            vm.datePickerOpenStatus[date] = true;
        }

        function setCongressEndDate() {
            if (!vm.congress.endDate) {
                vm.congress.endDate = vm.congress.startDate;
            }
        }

        function onMigrateHotelChange() {
            if (!vm.migrateHotel) {
                vm.migrateRoom = false;
            }
        }

        function onMigrateRoomChange() {
            if (vm.migrateRoom) {
                vm.migrateHotel = true;
            }
        }

        function notifyMigratedItems() {
            var migratedItemKeys = [];
            if (vm.migrateWorkplace) { migratedItemKeys.push('pcsApp.congress.migrate.itemWorkplace'); }
            if (vm.migrateRegType) { migratedItemKeys.push('pcsApp.congress.migrate.itemRegType'); }
            if (vm.migrateHotel) { migratedItemKeys.push('pcsApp.congress.migrate.itemHotel'); }
            if (vm.migrateRoom) { migratedItemKeys.push('pcsApp.congress.migrate.itemRoom'); }
            if (vm.migrateOptionalService) { migratedItemKeys.push('pcsApp.congress.migrate.itemOptionalService'); }
            if (vm.migrateOptionalText) { migratedItemKeys.push('pcsApp.congress.migrate.itemOptionalText'); }
            if (migratedItemKeys.length === 0) {
                return;
            }
            var items = migratedItemKeys.map(function (key) {
                return $translate.instant(key);
            }).join(', ');
            AlertService.success('pcsApp.congress.migrate.items', {items: items});
        }
    }
})();
