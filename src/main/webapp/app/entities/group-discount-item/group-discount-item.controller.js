(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('GroupDiscountItemController', GroupDiscountItemController);

    GroupDiscountItemController.$inject = ['$scope', '$state', '$window', 'GroupDiscountItem', 'ClTable',
        'CongressSelector', 'groupDiscountItemFilter', 'Rate', 'GroupDiscountPayment'];

    function GroupDiscountItemController ($scope, $state, $window, GroupDiscountItem, ClTable,
                                          CongressSelector, groupDiscountItemFilter, Rate, GroupDiscountPayment) {
        var vm = this;

        // fields matched by the search box (client-side, case-insensitive "contains")
        var SEARCH_FIELDS = ['regId', 'lastName', 'firstName', 'payingGroupItemName', 'invoiceNumber', 'hotelName', 'roomType', 'roomMates'];

        vm.allChargeableItemIdSelected = false;
        vm.toggleAllGroupDiscountSelection = toggleAllGroupDiscountSelection;
        vm.groupDiscountItemFilter = groupDiscountItemFilter;
        // the totals are in the paying group's currency (group payments in other currencies are left out of them)
        vm.currency = groupDiscountItemFilter.payingGroup && groupDiscountItemFilter.payingGroup.currency
            ? groupDiscountItemFilter.payingGroup.currency.currency : '';
        vm.isAnyChargeableItemIdSelected = isAnyChargeableItemIdSelected;
        vm.groupDiscountItems = [];
        vm.groupDiscountPayments = [];
        vm.loaded = false;
        vm.sumRegistration = 0;
        vm.sumHotel = 0;
        vm.sumOptionalService = 0;
        vm.groupPaidRegistration = 0;
        vm.groupPaidHotel = 0;
        vm.groupPaidOptionalService = 0;

        vm.downloadReportXls = downloadReportXls;
        vm.downloadProFormaGroupInvoiceReportXls = downloadProFormaGroupInvoiceReportXls;
        vm.isSelectedPayingGroupInvoiceable = isSelectedPayingGroupInvoiceable;
        vm.hasSummary = hasSummary;
        vm.isTypeInScope = isTypeInScope;
        vm.hasValidCurrencyRate = true;

        // The whole item list of the selected paying group is loaded at once (the totals and the
        // "select all" checkbox work on every item, not just the visible page), so the table state
        // sorts, filters and pages that in-memory list instead of asking the server for a page.
        vm.table = ClTable.createState({
            key: 'group-discount-item',
            defaultSortField: 'lastName',
            defaultSortDir: 'asc',
            fetch: fetchPage
        });

        checkValidCurrencyRate();
        loadAll();

        function loadAll() {
            if (!vm.groupDiscountItemFilter.payingGroup) {
                vm.table.applyResult([], 0);
                return;
            }

            var params = {
                meetingCode: CongressSelector.getSelectedCongress().meetingCode,
                payingGroupId: groupDiscountItemFilter.payingGroup.id
            };
            if (vm.groupDiscountItemFilter.chargeableItemType !== 'ALL') {
                params.chargeableItemType = groupDiscountItemFilter.chargeableItemType;
            }

            vm.table.loading = true;
            GroupDiscountItem.query(params, function (result) {
                vm.groupDiscountItems = result;
                vm.loaded = true;
                calculateSumAmountByChargeableItemType();
                vm.table.load();
            });

            GroupDiscountPayment.queryByPayingGroupId({id: groupDiscountItemFilter.payingGroup.id}, function(result) {
                vm.groupDiscountPayments = result;
                calculateGroupPaidAmountByChargeableItemType();
            });
        }

        function fetchPage (params) {
            var keyword = (params.keyword || '').toLowerCase();
            var rows = vm.groupDiscountItems.filter(function (item) {
                return !keyword || SEARCH_FIELDS.some(function (field) {
                    var value = item[field];
                    return value !== null && angular.isDefined(value) && String(value).toLowerCase().indexOf(keyword) !== -1;
                });
            });

            var sortParts = params.sort.split(',');
            var field = sortParts[0];
            var direction = sortParts[1] === 'desc' ? -1 : 1;
            rows.sort(function (a, b) {
                return compareValues(readField(a, field), readField(b, field)) * direction;
            });

            var start = params.page * params.size;
            vm.table.applyResult(rows.slice(start, start + params.size), rows.length);
        }

        function readField (item, path) {
            return path.split('.').reduce(function (value, key) {
                return value === null || angular.isUndefined(value) ? value : value[key];
            }, item);
        }

        function compareValues (a, b) {
            var aEmpty = a === null || angular.isUndefined(a) || a === '';
            var bEmpty = b === null || angular.isUndefined(b) || b === '';
            if (aEmpty || bEmpty) {
                // empty values always sort last within the ascending order
                return aEmpty === bEmpty ? 0 : (aEmpty ? 1 : -1);
            }
            if (angular.isNumber(a) && angular.isNumber(b)) {
                return a - b;
            }
            return String(a).localeCompare(String(b), undefined, {numeric: true, sensitivity: 'base'});
        }

        function toggleAllGroupDiscountSelection() {
            if (!vm.allChargeableItemIdSelected) {
                vm.groupDiscountItemFilter.selectedChargeableItemIds = {};
            }
            else {
                for (var i = 0; i < vm.groupDiscountItems.length; i++) {
                    if (!vm.groupDiscountItems[i].invoiceNumber) {
                        vm.groupDiscountItemFilter.selectedChargeableItemIds[vm.groupDiscountItems[i].chargeableItemId.toString()] = true;
                    }
                }
            }
        }

        function isAnyChargeableItemIdSelected() {
            for (var prop in vm.groupDiscountItemFilter.selectedChargeableItemIds) {
                if (vm.groupDiscountItemFilter.selectedChargeableItemIds.hasOwnProperty(prop) && vm.groupDiscountItemFilter.selectedChargeableItemIds[prop]) {
                    return true;
                }
            }
            return false;
        }

        function isSelectedPayingGroupInvoiceable() {
            if (groupDiscountItemFilter.payingGroup && groupDiscountItemFilter.payingGroup.currency
                && groupDiscountItemFilter.payingGroup.currency.currency === 'HUF' && !groupDiscountItemFilter.payingGroup.taxNumber) {
                return false;
            }
            return true;
        }

        // The item list only holds the item type chosen in the selection dialog (or every type for ALL),
        // while the group payments always come for every type - so a type's totals, and its tile, only
        // make sense when that type is part of the current selection. Counting e.g. the optional service
        // payments while only registrations are listed gave "to be paid" values like 0 - 500 = -500.
        function isTypeInScope(type) {
            var selectedType = vm.groupDiscountItemFilter.chargeableItemType;
            return selectedType === 'ALL' || selectedType === type;
        }

        function hasSummary() {
            return vm.sumRegistration || vm.sumHotel || vm.sumOptionalService || hasGroupPayment();
        }

        function hasGroupPayment() {
            return vm.groupPaidRegistration || vm.groupPaidHotel || vm.groupPaidOptionalService;
        }

        function calculateSumAmountByChargeableItemType() {
            vm.sumRegistration = 0;
            vm.sumHotel = 0;
            vm.sumOptionalService = 0;
            for (var i = 0; i < vm.groupDiscountItems.length; i++) {
                var item = vm.groupDiscountItems[i];
                switch (item.chargeableItemType) {
                case 'REGISTRATION':
                    vm.sumRegistration += item.amount;
                    break;
                case 'HOTEL':
                    vm.sumHotel += item.amount;
                    break;
                case 'OPTIONAL_SERVICE':
                    vm.sumOptionalService += item.amount;
                    break;
                }
            }
        }

        function calculateGroupPaidAmountByChargeableItemType() {
            vm.groupPaidRegistration = 0;
            vm.groupPaidHotel = 0;
            vm.groupPaidOptionalService = 0;
            for (var i = 0; i < vm.groupDiscountPayments.length; i++) {
                var item = vm.groupDiscountPayments[i];
                if (vm.groupDiscountItemFilter.payingGroup && vm.groupDiscountItemFilter.payingGroup.currency.currency === item.currency.currency
                    && isTypeInScope(item.paymentType)) {
                    switch (item.paymentType) {
                    case 'REGISTRATION':
                        vm.groupPaidRegistration += item.amount;
                        break;
                    case 'HOTEL':
                        vm.groupPaidHotel += item.amount;
                        break;
                    case 'OPTIONAL_SERVICE':
                        vm.groupPaidOptionalService += item.amount;
                        break;
                    }
                }
            }
        }

        function checkValidCurrencyRate() {
            var currency;
            if (vm.groupDiscountItemFilter && vm.groupDiscountItemFilter.payingGroup) {
                currency = vm.groupDiscountItemFilter.payingGroup.currency.currency;
            }

            if (currency && currency !== 'HUF') {
                Rate.getCurrentRate({currency: currency}, function () {
                    vm.hasValidCurrencyRate = true;
                }, function () {
                    vm.hasValidCurrencyRate = false;
                });
            }
            else {
                vm.hasValidCurrencyRate = true;
            }
        }

        function downloadReportXls () {
            $window.location.href = '/api/group-discount-items/' +
                CongressSelector.getSelectedCongress().meetingCode + '/' +
                groupDiscountItemFilter.payingGroup.id + '/' +
                groupDiscountItemFilter.chargeableItemType + '/' +
                'download-report';
        }

        function downloadProFormaGroupInvoiceReportXls () {
            $window.location.href = '/api/group-discount-items/' +
                CongressSelector.getSelectedCongress().meetingCode + '/' +
                groupDiscountItemFilter.payingGroup.id + '/' +
                groupDiscountItemFilter.chargeableItemType + '/' +
                'download-pro-forma-group-invoice-report';
        }

    }
})();
