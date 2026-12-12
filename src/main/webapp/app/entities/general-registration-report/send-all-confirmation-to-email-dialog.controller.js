(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('SendAllConfirmationToEmailDialogController', SendAllConfirmationToEmailDialogController);

    SendAllConfirmationToEmailDialogController.$inject = ['$timeout', '$scope', '$uibModalInstance', 'confirmationSettings', 'Confirmation', 'OptionalText', 'CongressSelector'];

    function SendAllConfirmationToEmailDialogController ($timeout, $scope, $uibModalInstance, confirmationSettings, Confirmation, OptionalText, CongressSelector) {
        var vm = this;

        vm.confirmationSettings = confirmationSettings;
        vm.confirmationSettings.congressId = CongressSelector.getSelectedCongress().id;
        vm.confirmationSettings.sendAllEmail = '';
        vm.confirmationSettings.language = 'hu';
        vm.confirmationSettings.optionalText = '';
        vm.registrationCount = (confirmationSettings.registrationIds || []).length;
        OptionalText.queryByCongress({id: CongressSelector.getSelectedCongress().id}, function(result) {
            vm.optionalTexts = result;
        });

        vm.clear = clear;
        vm.send = send;
        vm.setOptionalTextMessage = setOptionalTextMessage;

        $timeout(function (){
            angular.element('#field_email').focus();
        });

        function clear () {
            $uibModalInstance.dismiss('cancel');
        }

        function send () {
            vm.isSaving = true;
            vm.serverError = null;
            Confirmation.sendAllConfirmationToEmail(vm.confirmationSettings, onSaveSuccess, onSaveError);
        }

        function onSaveSuccess (result) {
            $scope.$emit('pcsApp:allConfirmationToEmail', result);
            $uibModalInstance.close(result);
            vm.isSaving = false;
        }

        function onSaveError (httpResponse) {
            vm.isSaving = false;
            vm.serverError = (httpResponse && httpResponse.headers && httpResponse.headers('X-pcsApp-error')) || 'error.internalServerError';
        }

        function setOptionalTextMessage(text) {
            vm.confirmationSettings.optionalText = text;
        }
    }
})();
