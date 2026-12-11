(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('UserManagementController', UserManagementController);

    UserManagementController.$inject = ['User', 'ClTable', 'AlertService'];

    function UserManagementController (User, ClTable, AlertService) {
        var vm = this;

        vm.setActive = setActive;
        vm.activatedPill = activatedPill;
        vm.table = ClTable.createState({
            key: 'user-management',
            defaultSortField: 'login',
            defaultSortDir: 'asc',
            fetch: fetchPage
        });

        vm.table.load();

        function fetchPage (params) {
            User.query(params, function (result, headers) {
                vm.table.applyResult(result, Number(headers('X-Total-Count')));
            }, onError);
        }

        function setActive (user, isActivated) {
            user.activated = isActivated;
            User.update(user, function () {
                vm.table.load();
            }, onError);
        }

        function activatedPill (activated) {
            return activated ? 'cl-pill--teal' : 'cl-pill--pink';
        }

        function onError (error) {
            AlertService.error(error.data.message);
        }
    }
})();
