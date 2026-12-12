(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('GeneralRegistrationReportController', GeneralRegistrationReportController);

    GeneralRegistrationReportController.$inject = ['$window', 'reportFilter', 'GeneralRegistrationReport', 'Confirmation', 'ClTable',
        'CongressSelector', 'RegistrationType', 'Workplace', 'PayingGroup', 'OptionalService', 'Country', 'CongressHotel', 'B64Encoder'];

    function GeneralRegistrationReportController ($window, reportFilter, GeneralRegistrationReport, Confirmation, ClTable,
        CongressSelector, RegistrationType, Workplace, PayingGroup, OptionalService, Country, CongressHotel, B64Encoder) {
        var vm = this;

        // the report endpoint returns every matching registration at once, so sort and paging run client-side
        vm.table = ClTable.createLocalState({
            key: 'general-registration-report',
            defaultSortField: 'lastName',
            pageSize: 15,
            rows: function () {
                return vm.reportList;
            },
            searchFields: []
        });
        vm.table.keyword = '';

        // table columns around the dynamic "Reg. type: X" columns; each name is both the row property and its translation key
        vm.columnsBeforeRegTypes = ['regId', 'lastName', 'firstName', 'shortName', 'invoiceName', 'title', 'position',
            'zipCode', 'city', 'street', 'country', 'phone', 'email', 'workplaceName', 'workplaceDepartment', 'workplaceZipCode',
            'workplaceCity', 'workplaceStreet', 'workplaceCountry', 'workplacePhone', 'workplaceEmail'];
        vm.columnsAfterRegTypes = ['accompanyingNum', 'accompanyingNames', 'otherData', 'hotelNames', 'remark'];

        // advanced filter fields (the quick bar holds regId / names / invoiceName / email)
        vm.statusFilters = ['presenter', 'onSpot', 'etiquette', 'closed', 'cancelled', 'noShow'];
        vm.triStates = [{label: 'any', value: null}, {label: 'yes', value: true}, {label: 'no', value: false}];
        var ADVANCED_FIELDS = ['workplace', 'registrationType', 'position', 'otherData', 'country', 'payingGroup', 'hotel',
            'accPeopleLastName', 'accPeopleFirstName', 'noOptionalService', 'noHotel'].concat(vm.statusFilters);

        RegistrationType.queryByCongress({id: CongressSelector.getSelectedCongress().id}, function(result) {
            vm.registrationTypes = result;
        });
        Workplace.queryByCongress({id: CongressSelector.getSelectedCongress().id}, function (result) {
            vm.workplaces = result;
        });
        PayingGroup.queryByCongress({id: CongressSelector.getSelectedCongress().id}, function (result) {
            vm.payingGroups = result;
        });
        OptionalService.queryByCongress({id: CongressSelector.getSelectedCongress().id}, function(result) {
            vm.optionalServices = result;
        });
        CongressHotel.queryByCongress({id: CongressSelector.getSelectedCongress().id}, function(result) {
            vm.hotels = result;
        });

        vm.positions = null;
        vm.otherDatas = null;
        vm.countries = Country.query();
        vm.reportFilter = reportFilter;
        vm.isFiltered = false;
        vm.isLoading = false;
        vm.showAdvanced = false;
        vm.selectedRegIds = {};

        vm.search = search;
        vm.clear = clear;
        vm.onNoOptionalServiceChange = onNoOptionalServiceChange;
        vm.onNoHotelChange = onNoHotelChange;
        vm.toggleAdvanced = toggleAdvanced;
        vm.advancedFilterCount = advancedFilterCount;
        vm.isAnyRegIdSelected = isAnyRegIdSelected;
        vm.getSelectedRegIds = getSelectedRegIds;
        vm.selectedCount = selectedCount;
        vm.isPageSelected = isPageSelected;
        vm.togglePageSelection = togglePageSelection;
        vm.selectAll = selectAll;
        vm.clearRegIdSelection = clearRegIdSelection;
        vm.refresh = refresh;
        vm.downloadReportXls = downloadReportXls;
        vm.downloadReportXlsWithQRCode = downloadReportXlsWithQRCode;
        vm.getAvailableRegType = getAvailableRegType;
        vm.printConfirmation = printConfirmation;
        vm.showRegistrationDetails = showRegistrationDetails;

        vm.reportList = [];
        vm.regTypeColumnList = [];

        search();

        function clear() {
            vm.reportFilter.regId = null;
            vm.reportFilter.lastName = null;
            vm.reportFilter.firstName = null;
            vm.reportFilter.invoiceName = null;
            vm.reportFilter.email = null;
            vm.reportFilter.accPeopleLastName = null;
            vm.reportFilter.accPeopleFirstName = null;
            vm.reportFilter.position = null;
            vm.reportFilter.otherData = null;
            vm.reportFilter.registrationType = null;
            vm.reportFilter.workplace = null;
            vm.reportFilter.country = null;
            vm.reportFilter.payingGroup = null;
            vm.reportFilter.optionalServices = [];
            vm.reportFilter.noOptionalService = false;
            vm.reportFilter.hotel = null;
            vm.reportFilter.noHotel = false;
            vm.reportFilter.countryNegation = false;
            vm.reportFilter.presenter = null;
            vm.reportFilter.etiquette = null;
            vm.reportFilter.noShow = null;
            vm.reportFilter.closed = null;
            vm.reportFilter.onSpot = null;
            vm.reportFilter.cancelled = null;
            search();
        }

        function onNoOptionalServiceChange() {
            if (vm.reportFilter.noOptionalService) {
                vm.reportFilter.optionalServices = [];
            }
        }

        function onNoHotelChange() {
            if (vm.reportFilter.noHotel) {
                vm.reportFilter.hotel = null;
            }
        }

        function buildReportFilter(reportFilter) {
            return B64Encoder.encode(JSON.stringify({
                regId: reportFilter.regId,
                lastName: reportFilter.lastName,
                firstName: reportFilter.firstName,
                invoiceName: reportFilter.invoiceName,
                email: reportFilter.email,
                position: reportFilter.position,
                otherData: reportFilter.otherData,
                accPeopleLastName: reportFilter.accPeopleLastName,
                accPeopleFirstName: reportFilter.accPeopleFirstName,
                registrationType: reportFilter.registrationType ? reportFilter.registrationType.id : null,
                workplace: reportFilter.workplace ? reportFilter.workplace.id : null,
                payingGroup: reportFilter.payingGroup ? reportFilter.payingGroup.id : null,
                optionalServices: reportFilter.optionalServices && reportFilter.optionalServices.length ? reportFilter.optionalServices.map(function (o) { return o.id; }) : [],
                noOptionalService: reportFilter.noOptionalService,
                hotelId: reportFilter.hotel ? reportFilter.hotel.hotelId : null,
                noHotel: reportFilter.noHotel,
                country: reportFilter.country ? reportFilter.country.id : null,
                countryNegation: reportFilter.countryNegation,
                presenter: reportFilter.presenter,
                etiquette: reportFilter.etiquette,
                noShow: reportFilter.noShow,
                closed: reportFilter.closed,
                onSpot: reportFilter.onSpot,
                cancelled: reportFilter.cancelled,
                congressId: reportFilter.congressId
            }));
        }

        function search() {
            load(false);
        }

        // reload with the same filter but keep the selection (e.g. after a bulk action on the selected rows)
        function refresh() {
            load(true);
        }

        function load(keepSelection) {
            vm.isLoading = true;
            GeneralRegistrationReport.query({
                    query: buildReportFilter(vm.reportFilter)
                },
                function (result) {
                    vm.reportList = result;
                    vm.isLoading = false;
                    createFiltersFromReportList();
                    createRegTypeColumns();
                    checkListIsFiltered();
                    if (keepSelection) {
                        dropSelectionNotIn(result);
                    } else {
                        clearRegIdSelection();
                        vm.table.page = 1;
                    }
                    vm.table.load();
                },
                function () {
                    vm.isLoading = false;
                }
            );
        }

        function toggleAdvanced() {
            vm.showAdvanced = !vm.showAdvanced;
        }

        function advancedFilterCount() {
            var count = 0;
            angular.forEach(ADVANCED_FIELDS, function (field) {
                var value = vm.reportFilter[field];
                if (value !== null && angular.isDefined(value) && value !== '' && value !== false) {
                    count++;
                }
            });
            if (vm.reportFilter.optionalServices && vm.reportFilter.optionalServices.length) {
                count++;
            }
            return count;
        }

        function createFiltersFromReportList() {
            if (!vm.positions || !vm.otherDatas) {
                var positionSet = new Set();
                var otherDataSet = new Set();
                for (var i = 0; i < vm.reportList.length; i++) {
                    if (vm.reportList[i].position) {
                        positionSet.add(vm.reportList[i].position);
                    }
                    if (vm.reportList[i].otherData) {
                        otherDataSet.add(vm.reportList[i].otherData);
                    }
                }
                vm.positions = Array.from(positionSet);
                vm.positions.sort();

                vm.otherDatas = Array.from(otherDataSet);
                vm.otherDatas.sort();
            }
        }

        function createRegTypeColumns() {
            var rtSet = new Set();
            for (var i = 0; i < vm.reportList.length; i++) {
                for (var j = 0; j < vm.reportList[i].registrationTypes.length; j++) {
                    var rt = vm.reportList[i].registrationTypes[j];
                    rtSet.add(rt.code);
                }
            }
            vm.regTypeColumnList = Array.from(rtSet);
            vm.regTypeColumnList.sort();
        }

        function getAvailableRegType(grr, regTypeColumn) {
            for (var i = 0; i < grr.registrationTypes.length; i++) {
                if (grr.registrationTypes[i].code === regTypeColumn) {
                    return regTypeColumn;
                }
            }
            return "";
        }

        function printConfirmation(registrationId, countryCode) {
            Confirmation.printConfirmation(createConfirmationForPrinting(registrationId, countryCode, ''));
        }

        function createConfirmationForPrinting(registrationId, countryCode, customConfirmationEmail) {
            var conf = {};
            conf.language = countryCode && countryCode !== 'HU' ? 'en' : 'hu';
            conf.confirmationTitleType = 'CONFIRMATION';
            conf.optionalText = '';
            conf.registrationId = registrationId;
            conf.customConfirmationEmail = customConfirmationEmail;
            conf.ignoredChargeableItemIdList = [];
            conf.ignoredChargedServiceIdList = [];
            return conf;
        }

        function downloadReportXls () {
            $window.location.href = '/api/general-registration-report/download-report?query=' + buildReportFilter(vm.reportFilter);
        }

        function downloadReportXlsWithQRCode () {
            $window.location.href = '/api/general-registration-report/download-report-with-qrcode?query=' + buildReportFilter(vm.reportFilter);
        }

        function showRegistrationDetails(id) {
            $window.open('/#/administration/registrations/' + id, '_blank');
        }

        function checkListIsFiltered() {
            vm.isFiltered = vm.reportFilter.regId ||
            vm.reportFilter.lastName ||
            vm.reportFilter.firstName||
            vm.reportFilter.invoiceName||
            vm.reportFilter.email ||
            vm.reportFilter.position ||
            vm.reportFilter.otherData ||
            vm.reportFilter.accPeopleLastName ||
            vm.reportFilter.accPeopleFirstName ||
            vm.reportFilter.registrationType ||
            vm.reportFilter.workplace ||
            vm.reportFilter.country ||
            vm.reportFilter.payingGroup ||
            (vm.reportFilter.optionalServices && vm.reportFilter.optionalServices.length) ||
            vm.reportFilter.noOptionalService ||
            vm.reportFilter.hotel ||
            vm.reportFilter.noHotel ||
            vm.reportFilter.countryNegation ||
            vm.statusFilters.some(function (status) {
                return vm.reportFilter[status] !== null && angular.isDefined(vm.reportFilter[status]);
            });
            vm.isFiltered = !!vm.isFiltered;
        }

        function getSelectedRegIds() {
            var regIdList = [];
            angular.forEach(vm.selectedRegIds, function (selected, id) {
                if (selected) {
                    regIdList.push(parseInt(id, 10));
                }
            });
            return regIdList;
        }

        function selectedCount() {
            return getSelectedRegIds().length;
        }

        function isAnyRegIdSelected() {
            return selectedCount() > 0;
        }

        function clearRegIdSelection() {
            vm.selectedRegIds = {};
        }

        function dropSelectionNotIn(rows) {
            var present = {};
            angular.forEach(rows, function (row) {
                present[row.id.toString()] = true;
            });
            angular.forEach(Object.keys(vm.selectedRegIds), function (id) {
                if (!present[id]) {
                    delete vm.selectedRegIds[id];
                }
            });
        }

        function isPageSelected() {
            var rows = vm.table.pageRows;
            if (!rows || !rows.length) {
                return false;
            }
            return rows.every(function (row) {
                return vm.selectedRegIds[row.id.toString()];
            });
        }

        // the header checkbox works on the visible page; "select all" in the selection bar extends it to every page
        function togglePageSelection() {
            var select = !isPageSelected();
            angular.forEach(vm.table.pageRows, function (row) {
                if (select) {
                    vm.selectedRegIds[row.id.toString()] = true;
                } else {
                    delete vm.selectedRegIds[row.id.toString()];
                }
            });
        }

        function selectAll() {
            angular.forEach(vm.reportList, function (row) {
                vm.selectedRegIds[row.id.toString()] = true;
            });
        }
    }
})();
