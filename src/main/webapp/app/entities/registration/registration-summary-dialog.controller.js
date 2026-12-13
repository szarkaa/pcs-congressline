(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('RegistrationSummaryDialogController', RegistrationSummaryDialogController);

    RegistrationSummaryDialogController.$inject = ['$uibModalInstance', 'summary'];

    function RegistrationSummaryDialogController($uibModalInstance, summary) {
        var vm = this;
        vm.summary = summary;
        vm.clear = clear;

        function clear() {
            $uibModalInstance.dismiss('cancel');
        }
    }
})();
