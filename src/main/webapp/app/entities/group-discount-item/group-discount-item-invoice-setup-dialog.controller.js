(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('GroupDiscountItemInvoiceSetupDialogController', GroupDiscountItemInvoiceSetupDialogController);

    GroupDiscountItemInvoiceSetupDialogController.$inject = ['$timeout', '$scope', '$state', '$log', '$stateParams', 'invoice', 'GroupDiscountInvoice', 'groupDiscountItemFilter',
        'OptionalText', 'CongressSelector', 'BankAccount', 'Country', 'InvoiceUtils', 'GroupDiscountItemFilter', 'EmailAddressModal', 'PdfTab'];

    function GroupDiscountItemInvoiceSetupDialogController($timeout, $scope, $state, $log, $stateParams, invoice, GroupDiscountInvoice, groupDiscountItemFilter,
              OptionalText, CongressSelector, BankAccount, Country, InvoiceUtils, GroupDiscountItemFilter, EmailAddressModal, PdfTab) {
        var vm = this;
        var pdfTab; // new tab the invoice PDF is shown in, opened when printing starts

        vm.invoice = invoice;
        vm.invoice.payingGroup = groupDiscountItemFilter.payingGroup;
        vm.selectedChargeableItemIds = groupDiscountItemFilter.selectedChargeableItemIds;
        if (!vm.invoice.payingGroup) {
            // nothing selected (e.g. the setup URL was opened directly) - back to the item list,
            // and stop here: everything below needs the paying group's currency
            $state.go('group-discount-item', null, {reload: 'group-discount-item'});
            return;
        }

        vm.datePickerOpenStatus = {};
        vm.isShowInvoicePanel = false;
        vm.printInvoice = printInvoice;
        vm.bankAccounts = [];
        vm.taxNumberPattern = '';

        vm.openCalendar = openCalendar;
        vm.createInvoiceForPrinting = createInvoiceForPrinting;
        vm.setOptionalTextMessage = setOptionalTextMessage;
        vm.openSendByEmailDialog = openSendByEmailDialog;
        vm.sendAndPrintInvoice = sendAndPrintInvoice;
        vm.isAnyItemSelectedForInvoicing = isAnyItemSelectedForInvoicing;
        vm.changeBillingMethod = changeBillingMethod;
        vm.navVatCategoryChanged = navVatCategoryChanged;
        vm.isTaxNumberDisabled = isTaxNumberDisabled;
        vm.isTaxNumberRequired = isTaxNumberRequired;

        vm.countries = Country.query();
        OptionalText.queryByCongress({id: CongressSelector.getSelectedCongress().id}, function(result) {
            vm.optionalTexts = result;
        });

        function setOptionalTextMessage(text) {
            vm.invoice.optionalText = text;
        }

        InvoiceUtils.hasValidRate(vm.invoice.payingGroup.currency.currency)
            .then(function (response) {
                if (response.hasValidRate) {
                    vm.hasValidRate = true;
                }
                else {
                    vm.hasValidRate = false;
                }
            })
            .catch(function() {
                vm.hasValidRate = false;
            });

        BankAccount.queryByCongressId({congressId: CongressSelector.getSelectedCongress().id, currency: vm.invoice.payingGroup.currency.currency }, function(result) {
            vm.bankAccounts = result;
            if (vm.bankAccounts.length === 1) {
                vm.invoice.bankAccount = vm.bankAccounts[0];
            }
        });

        // asks for the address in a modal (was an inline panel below the buttons), then sends as before
        function openSendByEmailDialog() {
            EmailAddressModal.open({
                titleKey: 'pcsApp.groupDiscountInvoice.sendInvoiceByMail',
                labelKey: 'pcsApp.groupDiscountInvoice.confirmation.email',
                email: vm.invoice.payingGroup.email
            }).then(function (email) {
                vm.invoiceEmail = email;
                sendAndPrintInvoice();
            });
        }

        function onSaveSuccess(result) {
            GroupDiscountItemFilter.resetSelectedItems();
            if (result && result.invoicePayingGroupId) {
                var pdfLink = '/api/group-discount-invoices/' + result.invoicePayingGroupId + '/pdf';
                pdfTab.showUrl(pdfLink);
            } else {
                // Defensive: avoid ever opening a window.open('.../undefined/pdf') link - if the id is
                // ever missing from the save response, fall back to the invoice list below instead of
                // navigating to a broken URL. The newly created invoice can still be printed from there.
                $log.error('Group discount invoice save succeeded but response had no invoicePayingGroupId; skipping PDF open.', result);
                pdfTab.close();
            }
            $state.transitionTo('group-discount-item', $stateParams, {
                reload: true, inherit: false, notify: true
            });
            //vm.isSaving = false;
        }

        function onSaveError(result) {
            pdfTab.close();
            $state.transitionTo('group-discount-item', $stateParams, {
                reload: true, inherit: false, notify: true
            });
            vm.isSaving = false;
        }

        function printInvoice() {
            vm.isSaving = true;
            pdfTab = PdfTab.open();
            GroupDiscountInvoice.save(createInvoiceForPrinting(), onSaveSuccess, onSaveError);
        }

        function sendAndPrintInvoice() {
            vm.isSaving = true;
            pdfTab = PdfTab.open();
            GroupDiscountInvoice.saveAndSendEmail(createInvoiceForPrinting(), onSaveSuccess, onSaveError);
        }

        function createInvoiceForPrinting() {
            var invoice = {};
            invoice.name = vm.invoice.name;
            invoice.taxNumber = vm.invoice.taxNumber;
            invoice.city = vm.invoice.city;
            invoice.zipCode = vm.invoice.zipCode;
            invoice.street = vm.invoice.street;
            invoice.country = vm.invoice.country;
            invoice.startDate = vm.invoice.startDate;
            invoice.endDate = vm.invoice.endDate;
            invoice.dateOfFulfilment = vm.invoice.dateOfFulfilment;
            invoice.paymentDeadline = vm.invoice.paymentDeadline;
            invoice.billingMethod = vm.invoice.billingMethod;
            invoice.language = vm.invoice.language;
            invoice.navVatCategory = vm.invoice.navVatCategory;
            invoice.optionalText = vm.invoice.optionalText;
            invoice.bankAccountId = vm.invoice.bankAccount.id;
            invoice.payingGroupId = vm.invoice.payingGroup.id;
            invoice.customInvoiceEmail = vm.invoiceEmail;

            // alter ignored items from obj properties to list of numbers
            invoice.chargeableItemIdList = [];
            for (var prop in vm.selectedChargeableItemIds) {
                if (vm.selectedChargeableItemIds.hasOwnProperty(prop) && vm.selectedChargeableItemIds[prop]) {
                    invoice.chargeableItemIdList.push(parseInt(prop, 10));
                }
            }
            return invoice;
        }

        vm.datePickerOpenStatus.startDate = false;
        vm.datePickerOpenStatus.endDate = false;
        vm.datePickerOpenStatus.dateOfFulfilment = false;
        vm.datePickerOpenStatus.paymentDeadline = false;

        function openCalendar (date) {
            vm.datePickerOpenStatus[date] = true;
        }

        function isAnyItemSelectedForInvoicing () {
            for (var prop in vm.selectedChargeableItemIds) {
                if (vm.selectedChargeableItemIds.hasOwnProperty(prop)) {
                    return true;
                }
            }
            return false;
        }

        function changeBillingMethod () {
            if (vm.invoice.billingMethod === 'TRANSFER') {
                vm.invoice.dateOfFulfilment = new Date();
                vm.invoice.paymentDeadline = (new Date()).setDate((new Date()).getDate() + 10);
            }
            else {
                vm.invoice.dateOfFulfilment = new Date();
                vm.invoice.paymentDeadline = new Date();
            }
        }

        function isTaxNumberDisabled() {
            if (vm.invoice.navVatCategory === 'PRIVATE_PERSON') {
                return true;
            }
            else {
                return false;
            }
        }

        function isTaxNumberRequired() {
            if (vm.invoice.navVatCategory === 'DOMESTIC_NORMAL_VAT_TAX_NUMBER' ||
                vm.invoice.navVatCategory === 'DOMESTIC_GROUP_VAT_TAX_NUMBER') {
                return true;
            }
            else {
                return false;
            }
        }

        function navVatCategoryChanged() {
            if (vm.invoice.navVatCategory === 'PRIVATE_PERSON') {
                vm.invoice.vatRegNumber = null;
            }

            if (vm.invoice.navVatCategory === 'DOMESTIC_NORMAL_VAT_TAX_NUMBER') {
                vm.taxNumberPattern = /^[0-9]{8}-[0-9]{1}-[0-9]{2}$/;
            }
            else if (vm.invoice.navVatCategory === 'EU_NO_VAT_EU_TAX_NUMBER' || vm.invoice.navVatCategory === 'EU_VAT_EU_TAX_NUMBER') {
                vm.taxNumberPattern = /^[A-Z]{2}[0-9A-Z]{2,13}$/;
            }
            else {
                vm.taxNumberPattern = '';
            }
        }
    }

})();
