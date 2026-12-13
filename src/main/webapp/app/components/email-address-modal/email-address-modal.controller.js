(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('EmailAddressModalController', EmailAddressModalController);

    EmailAddressModalController.$inject = ['$uibModalInstance', 'settings'];

    function EmailAddressModalController ($uibModalInstance, settings) {
        var vm = this;

        vm.titleKey = settings.titleKey;
        vm.labelKey = settings.labelKey;
        vm.email = settings.email;
        vm.send = send;
        vm.clear = clear;

        function send () {
            $uibModalInstance.close(vm.email);
        }

        function clear () {
            $uibModalInstance.dismiss('cancel');
        }
    }
})();
