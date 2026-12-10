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

        var openFolders = {};

        ProfileService.getProfileInfo().then(function(response) {
            vm.inProduction = response.inProduction;
        });

        Principal.identity().then(function(account) {
            vm.account = account;
            vm.isAuthenticated = Principal.isAuthenticated;
        });

        $scope.$on('pcsApp.congressSelectionChanged', function() {
            openFolders = {};
        });

        function isCongressSelected () {
            return CongressSelector.getSelectedCongress() != null;
        }

        function toggleFolder (name) {
            openFolders[name] = !isFolderOpen(name);
        }

        function isFolderOpen (name) {
            if (openFolders[name] !== undefined) {
                return openFolders[name];
            }
            return $state.includes(name);
        }
    }
})();
