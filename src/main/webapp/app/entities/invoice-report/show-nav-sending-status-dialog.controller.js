(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('ShowNavSendingStatusController', ShowNavSendingStatusController);

    ShowNavSendingStatusController.$inject = ['$uibModalInstance', 'invoiceNavStatusArray'];

    function ShowNavSendingStatusController($uibModalInstance, invoiceNavStatusArray) {
        var vm = this;

        vm.invoiceNavStatusArray = invoiceNavStatusArray;
        vm.clear = clear;
        vm.severityClass = severityClass;

        function clear () {
            $uibModalInstance.dismiss('cancel');
        }

        // NAV validation severities: CRITICAL, ERROR, WARN, INFO
        function severityClass(severity) {
            if (severity === 'CRITICAL' || severity === 'ERROR') {
                return 'cl-pill--pink';
            }
            if (severity === 'WARN') {
                return 'cl-pill--orange';
            }
            return 'cl-pill--teal';
        }
    }
})();
