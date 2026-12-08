(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('PositionBatchDeleteDialogController', PositionBatchDeleteDialogController);

    PositionBatchDeleteDialogController.$inject = ['$uibModalInstance', 'onlineRegConfig'];

    function PositionBatchDeleteDialogController ($uibModalInstance, onlineRegConfig) {
        var vm = this;

        vm.language = null;
        vm.clear = clear;
        vm.confirmDelete = confirmDelete;

        function clear () {
            $uibModalInstance.dismiss('cancel');
        }

        function confirmDelete () {
            var targetValues = onlineRegConfig['position' + vm.language + 'Values'];
            targetValues.splice(0, targetValues.length);
            $uibModalInstance.close();
        }
    }
})();
