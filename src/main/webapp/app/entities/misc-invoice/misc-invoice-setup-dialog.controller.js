(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('MiscInvoiceSetupDialogController', MiscInvoiceSetupDialogController);

    MiscInvoiceSetupDialogController.$inject = ['$state', '$log', 'miscInvoice', 'MiscInvoice', 'Country',
        'OptionalText', 'CongressSelector', 'BankAccount', 'InvoiceUtils', 'Workplace', 'PublicCompanyData', 'EmailAddressModal', 'PdfTab'];

    function MiscInvoiceSetupDialogController ($state, $log, miscInvoice, MiscInvoice, Country, OptionalText, CongressSelector, BankAccount, InvoiceUtils, Workplace, PublicCompanyData, EmailAddressModal, PdfTab) {
        var vm = this;
        var pdfTab; // new tab the invoice PDF is shown in, opened when printing starts
        vm.invoice = miscInvoice;
        if (!vm.invoice.miscInvoiceItems.length) {
            // no items yet (e.g. the setup URL was opened directly) - back to the item list,
            // and stop here: everything below needs the items' currency
            $state.go('misc-invoice-item');
            return;
        }

        vm.datePickerOpenStatus = {};
        vm.optionalTexts = [];
        vm.bankAccounts = [];
        vm.partners = [];
        vm.publicCompanyDatas = [];
        vm.datePickerOpenStatus.startDate = false;
        vm.datePickerOpenStatus.endDate = false;
        vm.datePickerOpenStatus.dateOfFulfilment = false;
        vm.datePickerOpenStatus.paymentDeadline = false;
        vm.taxNumberPattern = '';

        vm.dummyValuePartner = null;
        vm.dummyValueCompanyData = null;

        vm.openCalendar = openCalendar;
        vm.setOptionalTextMessage = setOptionalTextMessage;
        vm.clear = clear;
        vm.openSendByEmailDialog = openSendByEmailDialog;
        vm.sendAndPrintInvoice = sendAndPrintInvoice;
        vm.printInvoice = printInvoice;
        vm.getCurrency = getCurrency;
        vm.selectPartner = selectPartner;
        vm.changeBillingMethod = changeBillingMethod;
        vm.navVatCategoryChanged = navVatCategoryChanged;
        vm.invoiceTypeChanged = invoiceTypeChanged;
        vm.isTaxNumberDisabled = isTaxNumberDisabled;
        vm.isTaxNumberRequired = isTaxNumberRequired;
        vm.searchPublicCompanyData = searchPublicCompanyData;
        vm.selectPublicCompanyData = selectPublicCompanyData;

        vm.countries = Country.query();
        Workplace.queryForCongress({id: CongressSelector.getSelectedCongress().id}, function (result) {
            vm.partners = result;
        });

        OptionalText.queryByCongress({id: CongressSelector.getSelectedCongress().id}, function (result) {
            vm.optionalTexts = result;
        });

        function setOptionalTextMessage(text) {
            vm.invoice.optionalText = text;
        }

        function selectPartner(partner) {
            vm.invoice.savePartner = false;
            vm.invoice.workplaceId = partner.id;
            vm.invoice.name1 = partner.name;
            vm.invoice.vatRegNumber = partner.vatRegNumber;
            vm.invoice.country = partner.country ? partner.country.code : '';
            vm.invoice.department = partner.department;
            vm.invoice.zipCode = partner.zipCode;
            vm.invoice.city = partner.city;
            vm.invoice.street = partner.street;
            vm.invoice.phone = partner.phone;
            vm.invoice.email = partner.email;
        }

        function getCurrency() {
            if (vm.invoice.miscInvoiceItems.length) {
                return vm.invoice.miscInvoiceItems[0].miscService.currency.currency;
            }
            return null;
        }

        InvoiceUtils.hasValidRate(vm.getCurrency())
            .then(function (response) {
                if (response.hasValidRate) {
                    vm.hasValidRate = true;
                } else {
                    vm.hasValidRate = false;
                }
            })
            .catch(function () {
                vm.hasValidRate = false;
            });


        BankAccount.queryByCongressId({congressId: CongressSelector.getSelectedCongress().id, currency: vm.getCurrency()}, function (result) {
            vm.bankAccounts = result;
            if (vm.bankAccounts.length === 1) {
                vm.invoice.bankAccountId = vm.bankAccounts[0].id;
            }
        });

        function clear() {
            vm.invoice.workplaceId = null;
            vm.invoice.invoiceType = null;
            vm.invoice.name1 = null;
            vm.invoice.name2 = null;
            vm.invoice.name3 = null;
            vm.invoice.vatRegNumber = null;
            vm.invoice.street = null;
            vm.invoice.city = null;
            vm.invoice.zipCode = null;
            vm.invoice.country = null;
            vm.invoice.optionalText = null;
            vm.invoice.startDate = new Date(CongressSelector.getSelectedCongress().startDate);
            vm.invoice.endDate = new Date(CongressSelector.getSelectedCongress().endDate);
            vm.invoice.dateOfFulfilment = new Date();
            vm.invoice.paymentDeadline = (new Date()).setDate((new Date()).getDate() + 10);
            vm.invoice.billingMethod = 'TRANSFER';
            vm.invoice.language = 'hu';
            vm.invoice.bankAccountId = null;
        }

        // asks for the address in a modal (was an inline panel below the buttons), then sends as before
        function openSendByEmailDialog() {
            EmailAddressModal.open({
                titleKey: 'pcsApp.invoice.sendInvoiceByMail',
                labelKey: 'pcsApp.miscInvoice.confirmation.email',
                email: vm.invoice.customInvoiceEmail || vm.invoice.email
            }).then(function (email) {
                vm.invoice.customInvoiceEmail = email;
                sendAndPrintInvoice();
            });
        }

        function onSaveSuccess(result) {
            if (result && result.invoiceCongressId) {
                var pdfLink = '/api/misc-invoices/' + result.invoiceCongressId + '/pdf';
                pdfTab.showUrl(pdfLink);
            } else {
                // Defensive: avoid ever opening a window.open('.../undefined/pdf') link - if the id is
                // ever missing from the save response, fall back to the invoice list below instead of
                // navigating to a broken URL. The newly created invoice can still be printed from there.
                $log.error('Misc invoice save succeeded but response had no invoiceCongressId; skipping PDF open.', result);
                pdfTab.close();
            }
            $state.go('misc-invoice', {}, {reload: true, notify: true});
        }

        function onSaveError(result) {
            pdfTab.close();
            $state.go('misc-invoice', {}, {reload: true, notify: true});
            vm.isSaving = false;
        }

        function printInvoice() {
            vm.isSaving = true;
            pdfTab = PdfTab.open();
            transformInvoice();
            MiscInvoice.save(vm.invoice, onSaveSuccess, onSaveError);
        }

        function sendAndPrintInvoice() {
            vm.isSaving = true;
            pdfTab = PdfTab.open();
            transformInvoice();
            MiscInvoice.saveAndSendEmail(vm.invoice, onSaveSuccess, onSaveError);
        }

        function transformInvoice() {
            for (var i = 0; i < vm.invoice.miscInvoiceItems.length; i++) {
                vm.invoice.miscInvoiceItems[i].miscServiceId = vm.invoice.miscInvoiceItems[i].miscService.id;
                delete vm.invoice.miscInvoiceItems[i].miscService;
                delete vm.invoice.miscInvoiceItems[i].id;
            }
        }

        function openCalendar(date) {
            vm.datePickerOpenStatus[date] = true;
        }

        function changeBillingMethod() {
            if (vm.invoice.billingMethod === 'TRANSFER') {
                vm.invoice.dateOfFulfilment = vm.invoice.startDate;
                vm.invoice.paymentDeadline = (new Date()).setDate((new Date()).getDate() + 10);
            } else {
                vm.invoice.dateOfFulfilment = new Date();
                vm.invoice.paymentDeadline = new Date();
            }
        }

        function isTaxNumberDisabled() {
            if (vm.invoice.navVatCategory === 'PRIVATE_PERSON') {
                return true;
            } else {
                return false;
            }
        }

        function isTaxNumberRequired() {
            if (vm.invoice.navVatCategory === 'DOMESTIC_NORMAL_VAT_TAX_NUMBER' ||
                vm.invoice.navVatCategory === 'DOMESTIC_GROUP_VAT_TAX_NUMBER') {
                return true;
            } else {
                return false;
            }
        }

        function invoiceTypeChanged() {
            if (vm.invoice.invoiceType === 'PRO_FORMA') {
                vm.invoice.navVatCategory = 'DOMESTIC_NORMAL_VAT_TAX_NUMBER';
            } else {
                vm.invoice.navVatCategory = null;
            }
        }

        function navVatCategoryChanged() {
            if (vm.invoice.navVatCategory === 'PRIVATE_PERSON') {
                vm.invoice.vatRegNumber = null;
            }

            if (vm.invoice.navVatCategory === 'DOMESTIC_NORMAL_VAT_TAX_NUMBER') {
                vm.taxNumberPattern = /^[0-9]{8}-[0-9]{1}-[0-9]{2}$/;
            } else if (vm.invoice.navVatCategory === 'EU_NO_VAT_EU_TAX_NUMBER' || vm.invoice.navVatCategory === 'EU_VAT_EU_TAX_NUMBER') {
                vm.taxNumberPattern = /^[A-Z]{2}[0-9A-Z]{2,13}$/;
            } else {
                vm.taxNumberPattern = '';
            }
        }

        function searchPublicCompanyData(keyword) {
            if (!keyword || keyword.length < 4) {
                return;
            }

            PublicCompanyData.search({keyword: keyword}).$promise.then(function (result) {
                vm.publicCompanyDatas = result;
            });
        }

        function selectPublicCompanyData(companyData) {
            if (companyData) {
                PublicCompanyData.detail({id: companyData.id}).$promise.then(function (result) {
                    vm.invoice.savePartner = true;
                    vm.invoice.name1 = result.shortName ? result.shortName : result.fullName;
                    vm.invoice.vatRegNumber = result.vatNumber ? result.vatNumber.replace(/^(\d{8})(\d)(\d{2})$/, '$1-$2-$3') : null;
                    vm.invoice.country = result.addressCounty;
                    vm.invoice.department = null;
                    vm.invoice.zipCode = result.addressPostalCode;
                    vm.invoice.city = result.addressCity;
                    vm.invoice.street = result.addressStreet;
                    vm.invoice.country = 'HU';
                    vm.invoice.phone = result.phoneNumber;
                    vm.invoice.email = result.emailAddress;
                });
            }
        }
    }
})();
