(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('RegistrationSearchController', RegistrationSearchController);

    RegistrationSearchController.$inject = ['$uibModalInstance', '$state', 'registrationArray', 'ClTable'];

    function RegistrationSearchController($uibModalInstance, $state, registrationArray, ClTable) {
        var vm = this;

        vm.clear = clear;
        vm.select = select;

        // the whole (small) registration list of the congress is already loaded
        // by the parent state, so search / sort / paging run client-side
        vm.table = ClTable.createLocalState({
            key: 'registration-search',
            defaultSortField: 'regId',
            pageSize: 10,
            rows: function () {
                return registrationArray;
            },
            searchFields: ['regId', 'lastName', 'firstName']
        });
        // every opening of the dialog starts a fresh search
        vm.table.keyword = '';
        vm.table.load();

        function clear () {
            $uibModalInstance.dismiss('cancel');
        }

        function select (registration) {
            $uibModalInstance.close(true);
            $state.go('registration', {registrationId: registration.id});
        }
    }
})();
