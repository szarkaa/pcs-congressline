(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('VatInfoController', VatInfoController);

    VatInfoController.$inject = ['$scope', '$state', 'VatInfo', 'congressSpecific', 'CongressSelector', 'ClTable'];

    function VatInfoController ($scope, $state, VatInfo, congressSpecific, CongressSelector, ClTable) {
        var vm = this;

        vm.congressSpecific = congressSpecific;
        vm.selectedCongressMeetingCode = vm.congressSpecific && CongressSelector.getSelectedCongress() ? CongressSelector.getSelectedCongress().meetingCode : "";

        vm.table = ClTable.createState({
            key: vm.congressSpecific ? 'congress-vat-info' : 'vat-info',
            defaultSortField: 'name',
            defaultSortDir: 'asc',
            fetch: fetchPage
        });

        vm.table.load();

        function fetchPage (params) {
            var congressId = vm.congressSpecific ? CongressSelector.getSelectedCongress().id : 0;
            VatInfo.queryPage({
                congressId: congressId,
                page: params.page,
                size: params.size,
                sort: params.sort,
                keyword: params.keyword
            }, function (result, headers) {
                vm.table.applyResult(result, Number(headers('X-Total-Count')));
            });
        }
    }
})();
