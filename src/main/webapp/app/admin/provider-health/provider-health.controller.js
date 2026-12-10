(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('ProviderHealthController', ProviderHealthController);

    ProviderHealthController.$inject = ['ProviderHealthService'];

    function ProviderHealthController (ProviderHealthService) {
        var vm = this;

        vm.updating = true;
        vm.providers = [];
        vm.refresh = refresh;
        vm.statusClass = statusClass;

        vm.refresh();

        function refresh () {
            vm.updating = true;
            ProviderHealthService.check().then(function (providers) {
                vm.providers = providers;
                vm.updating = false;
            }, function () {
                vm.providers = [];
                vm.updating = false;
            });
        }

        function statusClass (healthy) {
            return healthy ? 'cl-pill--teal' : 'cl-pill--pink';
        }
    }
})();
