(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('HomeController', HomeController);

    HomeController.$inject = ['$scope', 'Principal', '$state', 'Registration', 'CongressSelector'];

    function HomeController ($scope, Principal, $state, Registration, CongressSelector) {
        var vm = this;

        vm.account = null;
        vm.isAuthenticated = null;
        vm.recentRegistrations = [];
        vm.summary = null;
        vm.isCongressSelected = isCongressSelected;
        vm.registrationStatus = registrationStatus;
        vm.selectedCongress = selectedCongress;
        vm.greetingKey = greetingKey;

        $scope.$on('authenticationSuccess', function() {
            getAccount();
        });

        $scope.$on('pcsApp.congressSelectionChanged', function() {
            loadRecentRegistrations();
            loadSummary();
        });

        getAccount();
        loadRecentRegistrations();
        loadSummary();

        function getAccount() {
            Principal.identity().then(function(account) {
                vm.account = account;
                vm.isAuthenticated = Principal.isAuthenticated;
            });
        }

        function isCongressSelected() {
            return CongressSelector.getSelectedCongress() != null;
        }

        function selectedCongress() {
            return CongressSelector.getSelectedCongress();
        }

        function greetingKey() {
            var hour = new Date().getHours();
            if (hour < 12) {
                return 'home.greeting.morning';
            }
            if (hour < 18) {
                return 'home.greeting.afternoon';
            }
            return 'home.greeting.evening';
        }

        function loadSummary() {
            if (!isCongressSelected()) {
                vm.summary = null;
                return;
            }
            Registration.getSummary({ id: CongressSelector.getSelectedCongress().id }, function(result) {
                vm.summary = result;
            });
        }

        function loadRecentRegistrations() {
            if (!isCongressSelected()) {
                return;
            }
            Registration.queryByCongress({ id: CongressSelector.getSelectedCongress().id }, function(result) {
                vm.recentRegistrations = result
                    .slice()
                    .sort(function(a, b) {
                        return new Date(b.dateOfApp) - new Date(a.dateOfApp);
                    })
                    .slice(0, 5);
            });
        }

        function registrationStatus(registration) {
            if (registration.cancelled) {
                return { labelKey: 'pcsApp.registration.cancelled', cssClass: 'cl-pill--pink' };
            }
            if (registration.closed) {
                return { labelKey: 'pcsApp.registration.closed', cssClass: 'cl-pill--teal' };
            }
            return { labelKey: 'home.recentRegistrations.statusOpen', cssClass: 'cl-pill--orange' };
        }
    }
})();
