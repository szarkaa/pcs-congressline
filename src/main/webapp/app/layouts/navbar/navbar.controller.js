(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('NavbarController', NavbarController);

    NavbarController.$inject = ['$scope', '$state', 'Principal', 'ProfileService', 'CongressSelector'];

    function NavbarController ($scope, $state, Principal, ProfileService, CongressSelector) {
        var vm = this;
        vm.$state = $state;
        vm.isCongressSelected = isCongressSelected;
        vm.toggleFolder = toggleFolder;
        vm.isFolderOpen = isFolderOpen;

        var folders = ['administration', 'report', 'maintenance', 'account', 'system'];
        // only one folder can be open at a time
        var openFolder = null;

        // open the folder of the section we navigated to, closing any other one
        $scope.$watch(getActiveFolder, function(folder) {
            openFolder = folder;
        });

        ProfileService.getProfileInfo().then(function(response) {
            vm.inProduction = response.inProduction;
        });

        Principal.identity().then(function(account) {
            vm.account = account;
            vm.isAuthenticated = Principal.isAuthenticated;
        });

        $scope.$on('pcsApp.congressSelectionChanged', function() {
            openFolder = getActiveFolder();
        });

        function isCongressSelected () {
            return CongressSelector.getSelectedCongress() != null;
        }

        function toggleFolder (name) {
            openFolder = isFolderOpen(name) ? null : name;
        }

        function isFolderOpen (name) {
            return openFolder === name;
        }

        function getActiveFolder () {
            return folders.filter(function(name) {
                return $state.includes(name);
            })[0] || null;
        }
    }
})();
