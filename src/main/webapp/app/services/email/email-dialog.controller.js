(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('EmailDialogController', EmailDialogController);

    EmailDialogController.$inject = ['$timeout', '$scope', 'registrationEmail', '$uibModalInstance', 'Email', 'CongressSelector'];

    function EmailDialogController ($timeout, $scope, registrationEmail, $uibModalInstance, Email, CongressSelector) {
        var vm = this;

        vm.mail = { congressId: CongressSelector.getSelectedCongress().id, lastName: registrationEmail.lastName, firstName: registrationEmail.firstName, email: registrationEmail.email, topic: null, body: null };

        vm.summerNoteConfig = {
            height: 260,
            toolbar: []
        };
        vm.clear = clear;
        vm.save = save;

        $timeout(function (){
            angular.element('#field_topic').focus();
        });

        function clear () {
            $uibModalInstance.dismiss('cancel');
        }

        function save () {
            vm.isSaving = true;
            vm.serverError = null;
            Email.send(vm.mail, onSaveSuccess, onSaveError);
        }

        function onSaveSuccess (result) {
            $scope.$emit('pcsApp:emailSent', result);
            $uibModalInstance.close(result);
            vm.isSaving = false;
        }

        function onSaveError (httpResponse) {
            vm.isSaving = false;
            vm.serverError = (httpResponse && httpResponse.headers && httpResponse.headers('X-pcsApp-error')) || 'error.internalServerError';
        }


    }
})();
