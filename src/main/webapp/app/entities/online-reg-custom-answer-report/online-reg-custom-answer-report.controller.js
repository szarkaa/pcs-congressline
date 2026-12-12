(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('OnlineRegCustomAnswerReportController', OnlineRegCustomAnswerReportController);

    OnlineRegCustomAnswerReportController.$inject = ['$window', 'OnlineRegCustomAnswerReport', 'Congress', 'reportFilter', 'ClTable',
        'CongressSelector'];

    function OnlineRegCustomAnswerReportController ($window, OnlineRegCustomAnswerReport, Congress, reportFilter, ClTable,
        CongressSelector) {
        var vm = this;
        var congress = CongressSelector.getSelectedCongress();

        vm.reportFilter = reportFilter;
        vm.currency = null;
        vm.reportList = [];
        vm.isLoading = false;
        vm.selectCurrency = selectCurrency;
        vm.downloadReportXls = downloadReportXls;

        // the report endpoint returns every registration at once, so search, sort and paging run client-side;
        // answers are searchable too, e.g. to find everyone who gave a certain answer
        vm.table = ClTable.createLocalState({
            key: 'online-reg-custom-answer-report',
            defaultSortField: 'name',
            pageSize: 20,
            rows: function () {
                return vm.reportList;
            },
            searchFields: ['regId', 'name', 'answers']
        });

        // questions are asked per online registration currency: start with the remembered or the first one
        Congress.get({id: congress.id}, function (data) {
            vm.currencies = data.onlineRegCurrencies || [];
            var codes = vm.currencies.map(function (currency) {
                return currency.currency;
            });
            var remembered = vm.reportFilter.currency;
            if (codes.length) {
                selectCurrency(codes.indexOf(remembered) !== -1 ? remembered : codes[0]);
            }
        });

        function selectCurrency(currency) {
            vm.currency = currency;
            vm.reportFilter.currency = currency;
            vm.isLoading = true;
            vm.reportList = [];
            OnlineRegCustomAnswerReport.getCustomAnswers({meetingCode: congress.meetingCode, currency: currency}, function (result) {
                if (vm.currency !== currency) {
                    return; // another currency was picked meanwhile
                }
                result.forEach(function (row) {
                    row.answers = row.answers || [];
                    row.answeredCount = row.answers.filter(function (answer) {
                        return answer && answer.trim();
                    }).length;
                });
                vm.reportList = result;
                vm.isLoading = false;
                vm.table.page = 1;
                vm.table.load();
            }, function () {
                vm.isLoading = false;
            });
        }

        function downloadReportXls () {
            $window.location.href = 'api/online-reg-custom-answer-report/' + congress.meetingCode + '/' + vm.currency + '/download-report';
        }
    }
})();
