(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('PaymentSummaryController', PaymentSummaryController);

    PaymentSummaryController.$inject = ['$window', 'PaymentSummary', 'CongressSelector'];

    function PaymentSummaryController ($window, PaymentSummary, CongressSelector) {
        var vm = this;
        var BADGE_COLORS = ['orange', 'teal', 'pink'];

        vm.reportList = [];
        vm.isLoading = false;
        vm.downloadReportXls = downloadReportXls;
        vm.badgeColor = badgeColor;

        loadReport();

        // one row per currency, sorted by currency code
        function loadReport() {
            vm.isLoading = true;
            PaymentSummary.query({congressId: CongressSelector.getSelectedCongress().id}, function (result) {
                vm.reportList = result.slice().sort(function (a, b) {
                    return (a.currency || '').localeCompare(b.currency || '');
                });
                vm.isLoading = false;
            }, function () {
                vm.isLoading = false;
            });
        }

        function downloadReportXls () {
            $window.location.href = '/api/payment-summary/' + CongressSelector.getSelectedCongress().id + '/download-report';
        }

        function badgeColor(index) {
            return BADGE_COLORS[index % BADGE_COLORS.length];
        }
    }
})();
