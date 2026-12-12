(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('SendGeneralEmailToSelectedDialogController', SendGeneralEmailToSelectedDialogController);

    SendGeneralEmailToSelectedDialogController.$inject = ['$timeout', '$scope', '$uibModalInstance', 'GeneralRegistrationReport', 'CongressSelector', 'registrationSettings'];

    function SendGeneralEmailToSelectedDialogController ($timeout, $scope, $uibModalInstance, GeneralRegistrationReport, CongressSelector, registrationSettings) {
        var vm = this;

        vm.registrationSettings = registrationSettings;
        vm.registrationSettings.congressId = CongressSelector.getSelectedCongress().id;
        vm.registrationSettings.topic = null;
        vm.registrationSettings.emailBody = null;
        vm.registrationCount = (registrationSettings.registrationIds || []).length;

        vm.clear = clear;
        vm.send = send;

        $timeout(function (){
            angular.element('#field_topic').focus();
        });

        function clear () {
            $uibModalInstance.dismiss('cancel');
        }

        function send () {
            vm.isSaving = true;
            vm.serverError = null;
            GeneralRegistrationReport.sendGeneralEmailToSelected(createVM(), onSaveSuccess, onSaveError);
        }

        function onSaveSuccess (result) {
            $scope.$emit('pcsApp:sendGeneralEmailToSelectedSent', result);
            $uibModalInstance.close(result);
            vm.isSaving = false;
        }

        function onSaveError (httpResponse) {
            vm.isSaving = false;
            vm.serverError = (httpResponse && httpResponse.headers && httpResponse.headers('X-pcsApp-error')) || 'error.internalServerError';
        }

        function createVM() {
            return {
                registrationIds: vm.registrationSettings.registrationIds,
                congressId: vm.registrationSettings.congressId,
                topic: vm.registrationSettings.topic,
                emailBody: vm.registrationSettings.emailBody
            };
        }

        vm.summerNoteConfig = {
            height: 150,
            toolbar: [
                ['style', ['bold', 'italic', 'underline', 'superscript', 'subscript', 'strikethrough', 'clear']],
                ['alignment', ['ul', 'ol']],
                ['insert', ['link']]
            ]
        };
    }
})();
