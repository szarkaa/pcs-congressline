(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('SendFinancialNoticeToSelectedDialogController', SendFinancialNoticeToSelectedDialogController);

    SendFinancialNoticeToSelectedDialogController.$inject = ['$timeout', '$scope', '$uibModalInstance', 'Confirmation', 'OptionalText', 'CongressSelector', 'confirmationSettings'];

    function SendFinancialNoticeToSelectedDialogController ($timeout, $scope, $uibModalInstance, Confirmation, OptionalText, CongressSelector, confirmationSettings) {
        var vm = this;
        vm.confirmationSettings = confirmationSettings;
        vm.confirmationSettings.congressId = CongressSelector.getSelectedCongress().id;

        OptionalText.queryByCongress({id: CongressSelector.getSelectedCongress().id}, function(result) {
            vm.optionalTexts = result;
        });

        vm.clear = clear;
        vm.send = send;
        vm.setOptionalTextMessage = setOptionalTextMessage;
        $timeout(function (){
            angular.element('.form-group:eq(1)>input').focus();
        });

        function clear () {
            $uibModalInstance.dismiss('cancel');
        }

        function send () {
            vm.isSaving = true;
            Confirmation.sendFinancialNoticeToSelected(vm.confirmationSettings, onSaveSuccess, onSaveError);
        }

        function onSaveSuccess (result) {
            $scope.$emit('pcsApp:financialNoticeToSelectedSent', result);
            $uibModalInstance.close(result);
            vm.isSaving = false;
        }

        function onSaveError () {
            vm.isSaving = false;
        }

        function setOptionalTextMessage(text) {
            vm.confirmationSettings.optionalText = text;
        }
    }
})();
