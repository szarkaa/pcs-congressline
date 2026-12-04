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
        vm.dotClass = dotClass;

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

        function dotClass (healthy) {
            return healthy ? 'status-healthy' : 'status-unhealthy';
        }
    }
})();
