(function() {
    'use strict';

    angular
        .module('pcsApp')
        .factory('ProviderHealthService', ProviderHealthService);

    ProviderHealthService.$inject = ['$http'];

    function ProviderHealthService ($http) {
        var service = {
            check: check
        };

        return service;

        function check () {
            return $http.get('api/admin/provider-health').then(function (response) {
                return response.data;
            });
        }
    }
})();
