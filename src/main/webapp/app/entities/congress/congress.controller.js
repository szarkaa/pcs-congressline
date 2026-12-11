(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('CongressController', CongressController);

    CongressController.$inject = ['$window', 'Congress', 'ClTable'];

    function CongressController ($window, Congress, ClTable) {
        var vm = this;

        vm.onlineRegLanguages = ['hu', 'en', 'es', 'pt'];
        vm.onlineRegSelection = {};
        vm.openOnlineReg = openOnlineReg;

        vm.table = ClTable.createState({
            key: 'congress',
            defaultSortField: 'meetingCode',
            defaultSortDir: 'desc',
            fetch: fetchPage
        });

        vm.table.load();

        function fetchPage (params) {
            Congress.queryPage(params, function (result, headers) {
                result.forEach(initOnlineRegSelection);
                vm.table.applyResult(result, Number(headers('X-Total-Count')));
            });
        }

        function initOnlineRegSelection (congress) {
            if (congress.onlineRegCurrencies.length && !vm.onlineRegSelection[congress.id]) {
                vm.onlineRegSelection[congress.id] = {
                    currency: congress.onlineRegCurrencies[0].currency,
                    language: vm.onlineRegLanguages[0]
                };
            }
        }

        function openOnlineReg (congress) {
            var selection = vm.onlineRegSelection[congress.id];
            $window.open('/#/registration/online/form/' + congress.uuid + '/' + selection.currency.toLowerCase() + '/' + selection.language, '_blank');
        }
    }
})();
