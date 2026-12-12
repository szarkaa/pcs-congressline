(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('SendFinancialNoticeToSelectedDialogController', SendFinancialNoticeToSelectedDialogController);

    SendFinancialNoticeToSelectedDialogController.$inject = ['$timeout', '$scope', '$uibModalInstance', 'Confirmation', 'CongressSelector', 'confirmationSettings'];

    function SendFinancialNoticeToSelectedDialogController ($timeout, $scope, $uibModalInstance, Confirmation, CongressSelector, confirmationSettings) {
        var vm = this;

        // each selected participant who still has to pay gets this email with their own confirmation PDF attached
        vm.notice = {
            congressId: CongressSelector.getSelectedCongress().id,
            registrationIds: confirmationSettings.registrationIds,
            topic: null,
            emailBody: null
        };
        vm.registrationCount = (confirmationSettings.registrationIds || []).length;

        vm.clear = clear;
        vm.send = send;

        $timeout(function () {
            angular.element('#field_topic').focus();
        });

        function clear () {
            $uibModalInstance.dismiss('cancel');
        }

        function send () {
            vm.isSaving = true;
            vm.serverError = null;
            Confirmation.sendFinancialNoticeToSelected(vm.notice, onSaveSuccess, onSaveError);
        }

        function onSaveSuccess (result) {
            $scope.$emit('pcsApp:financialNoticeToSelectedSent', result);
            $uibModalInstance.close(result);
            vm.isSaving = false;
        }

        function onSaveError (httpResponse) {
            vm.isSaving = false;
            vm.serverError = (httpResponse && httpResponse.headers && httpResponse.headers('X-pcsApp-error')) || 'error.internalServerError';
        }
    }
})();
