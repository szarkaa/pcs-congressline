(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('HotelGeneralReportController', HotelGeneralReportController);

    HotelGeneralReportController.$inject = ['$window', 'HotelGeneralReport', 'ClTable', 'CongressSelector'];

    function HotelGeneralReportController ($window, HotelGeneralReport, ClTable, CongressSelector) {
        var vm = this;

        // each name is both the row property and its translation key
        vm.columns = ['regId', 'name', 'regTypes', 'payingGroupName', 'country', 'city', 'phone', 'email',
            'hotelName', 'roomType', 'arrivalDate', 'departureDate', 'roomMates'];

        vm.hotelGeneralReports = [];
        vm.isLoading = false;
        vm.downloadReportXls = downloadReportXls;

        // the report endpoint returns every row at once, so search, sort and paging run client-side
        vm.table = ClTable.createLocalState({
            key: 'hotel-general-report',
            defaultSortField: 'name',
            pageSize: 20,
            rows: function () {
                return vm.hotelGeneralReports;
            },
            searchFields: ['regId', 'name', 'email', 'city', 'hotelName', 'roomType', 'roomMates', 'payingGroupName']
        });

        loadAll();

        function loadAll() {
            vm.isLoading = true;
            HotelGeneralReport.query({meetingCode: CongressSelector.getSelectedCongress().meetingCode}, function (result) {
                vm.hotelGeneralReports = result;
                vm.isLoading = false;
                vm.table.page = 1;
                vm.table.load();
            }, function () {
                vm.isLoading = false;
            });
        }

        function downloadReportXls () {
            $window.location.href = '/api/hotel-general-report/' + CongressSelector.getSelectedCongress().meetingCode + '/download-report';
        }
    }
})();
