(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('HotelSummaryController', HotelSummaryController);

    HotelSummaryController.$inject = ['$window', 'HotelSummary', 'CongressSelector', 'listFilter'];

    function HotelSummaryController ($window, HotelSummary, CongressSelector, listFilter) {
        var vm = this;

        vm.listFilter = listFilter;
        vm.isLoading = false;
        vm.matrix = emptyMatrix();
        vm.downloadReportXls = downloadReportXls;

        load();

        function load() {
            if (!vm.listFilter.congressHotel) {
                return;
            }
            vm.isLoading = true;
            HotelSummary.get({
                meetingCode: CongressSelector.getSelectedCongress().meetingCode,
                hotelId: vm.listFilter.congressHotel.hotelId
            }, function (result) {
                vm.matrix = buildMatrix(result);
                vm.isLoading = false;
            }, function () {
                vm.isLoading = false;
            });
        }

        function downloadReportXls () {
            $window.location.href = '/api/hotel-summary/' + CongressSelector.getSelectedCongress().meetingCode
                + '/' + vm.listFilter.congressHotel.hotelId.toString() + '/download-report';
        }

        function emptyMatrix() {
            return {columns: [], rows: [], columnTotals: [], grandTotal: 0};
        }

        // dates x room types grid of booked nights, computed once instead of scanning every cell per table cell;
        // the server sends the dates as an unordered set, so they are sorted here
        function buildMatrix(summary) {
            var matrix = emptyMatrix();
            if (!summary || !summary.rows) {
                return matrix;
            }
            matrix.columns = summary.columns || [];

            var nightsByDateAndRoom = {};
            angular.forEach(summary.cells, function (cell) {
                nightsByDateAndRoom[cell.reservationDate.getTime() + '|' + cell.roomId] = cell.nights || 0;
            });

            matrix.columnTotals = matrix.columns.map(function () {
                return 0;
            });
            matrix.rows = summary.rows.slice().sort(function (a, b) {
                return a - b;
            }).map(function (date) {
                var row = {date: date, nights: [], total: 0};
                angular.forEach(matrix.columns, function (column, index) {
                    var nights = nightsByDateAndRoom[date.getTime() + '|' + column.roomId] || 0;
                    row.nights.push(nights);
                    row.total += nights;
                    matrix.columnTotals[index] += nights;
                });
                matrix.grandTotal += row.total;
                return row;
            });
            return matrix;
        }
    }
})();
