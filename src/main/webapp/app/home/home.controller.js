(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('HomeController', HomeController);

    HomeController.$inject = ['$scope', '$window', 'Principal', '$state', 'Registration', 'Workplace', 'CongressSelector'];

    function HomeController ($scope, $window, Principal, $state, Registration, Workplace, CongressSelector) {
        var vm = this;

        vm.account = null;
        vm.isAuthenticated = null;
        vm.recentRegistrations = [];
        vm.summary = null;
        vm.similarWorkplaces = null;
        vm.isCongressSelected = isCongressSelected;
        vm.registrationStatus = registrationStatus;
        vm.selectedCongress = selectedCongress;
        vm.greetingKey = greetingKey;
        vm.openRegistrationInNewTab = openRegistrationInNewTab;

        $scope.$on('authenticationSuccess', function() {
            getAccount();
        });

        $scope.$on('pcsApp.congressSelectionChanged', function() {
            loadRecentRegistrations();
            loadSummary();
            loadSimilarWorkplaces();
        });

        getAccount();
        loadRecentRegistrations();
        loadSummary();
        loadSimilarWorkplaces();

        function getAccount() {
            Principal.identity().then(function(account) {
                vm.account = account;
                vm.isAuthenticated = Principal.isAuthenticated;
            });
        }

        function isCongressSelected() {
            return !!CongressSelector.getSelectedCongress();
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
                    .slice(0, 20);
            });
        }

        function openRegistrationInNewTab(id) {
            $window.open('/#/administration/registrations/' + id, '_blank');
        }

        function loadSimilarWorkplaces() {
            vm.similarWorkplaces = null;
            if (!isCongressSelected()) {
                return;
            }
            Workplace.querySimilarNameGroups({ congressId: CongressSelector.getSelectedCongress().id }, function(result) {
                vm.similarWorkplaces = result;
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
