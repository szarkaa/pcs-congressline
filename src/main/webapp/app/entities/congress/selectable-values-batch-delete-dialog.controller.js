(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('SelectableValuesBatchDeleteDialogController', SelectableValuesBatchDeleteDialogController);

    SelectableValuesBatchDeleteDialogController.$inject = ['$uibModalInstance', 'onlineRegConfig', 'fieldPrefix'];

    function SelectableValuesBatchDeleteDialogController ($uibModalInstance, onlineRegConfig, fieldPrefix) {
        var vm = this;

        vm.language = null;
        vm.clear = clear;
        vm.confirmDelete = confirmDelete;

        function clear () {
            $uibModalInstance.dismiss('cancel');
        }

        function confirmDelete () {
            var targetValues = onlineRegConfig[fieldPrefix + vm.language + 'Values'];
            targetValues.splice(0, targetValues.length);
            $uibModalInstance.close();
        }
    }
})();
