(function() {
    'use strict';
    angular
        .module('pcsApp')
        .factory('BankAccount', BankAccount);

    BankAccount.$inject = ['$resource'];

    function BankAccount ($resource) {
        var resourceUrl =  'api/bank-accounts/:id';

        return $resource(resourceUrl, {}, {
            'query': { method: 'GET', isArray: true},
            'queryPage': {
                method: 'GET',
                url: 'api/bank-accounts/page',
                isArray: true
            },
            'get': {
                method: 'GET',
                transformResponse: function (data) {
                    if (data) {
                        data = angular.fromJson(data);
                    }
                    return data;
                }
            },
            'update': { method:'PUT' },
            'queryByCongressId': {
                url: '/api/registrations/:congressId/:currency/bank-accounts',
                method: 'GET',
                isArray: true
            }
        });
    }
})();
