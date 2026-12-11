(function() {
    'use strict';
    angular
        .module('pcsApp')
        .factory('Hotel', Hotel);

    Hotel.$inject = ['$resource'];

    function Hotel ($resource) {
        var resourceUrl =  'api/hotels/:id';

        return $resource(resourceUrl, {}, {
            'query': { method: 'GET', isArray: true},
            'queryPage': {
                method: 'GET',
                url: 'api/hotels/page',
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
            'update': { method:'PUT' }
        });
    }
})();
