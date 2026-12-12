(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('RegistrationUploadDialogController', RegistrationUploadDialogController);

    RegistrationUploadDialogController.$inject = ['$scope', '$state', '$translate', '$window', 'uploadFile', 'DataUtils', 'Registration'];

    function RegistrationUploadDialogController ($scope, $state, $translate, $window, uploadFile, DataUtils, Registration) {
        var vm = this;

        vm.uploadFile = uploadFile;
        vm.back = back;
        vm.messages = [];
        vm.sendUpload = sendUpload;
        vm.downloadTemplate = downloadTemplate;

        vm.setFile = setFile;
        vm.clearFile = clearFile;
        vm.openFile = DataUtils.openFile;
        vm.byteSize = DataUtils.byteSize;

        function setFile($file, pcsFile) {
            if ($file) {
                DataUtils.toBase64($file, function(base64Data) {
                    $scope.$apply(function() {
                        pcsFile.name = $file.name;
                        pcsFile.file = base64Data;
                        pcsFile.fileContentType = $file.type ? $file.type : 'application/octet-stream';
                    });
                });
            }
        }

        function downloadTemplate() {
            $window.location.href = 'api/registrations/upload-template';
        }

        function back() {
            $state.go('registration', null, { reload: true });
        }

        function clearFile(file) {
            file.name = null;
            file.file = null;
            file.fileContentType = null;
        }

        function sendUpload () {
            vm.isSaving = true;
            vm.uploadError = null;
            vm.messages = [];
            Registration.upload(vm.uploadFile, onSaveSuccess, onSaveError);
        }

        function onSaveSuccess (result) {
            vm.isSaving = false;
            vm.messages = result;
            clearFile(vm.uploadFile);
            $scope.$emit('pcsApp:registrationUpload', result);
        }

        function onSaveError (httpResponse) {
            vm.isSaving = false;
            vm.uploadError = (httpResponse && httpResponse.headers && httpResponse.headers('X-pcsApp-error')) ||
                $translate.instant('pcsApp.registration.message.uploadFailed');
        }

    }
})();
