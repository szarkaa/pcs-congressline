(function() {
    'use strict';

    angular
        .module('pcsApp')
        .config(stateConfig);

    stateConfig.$inject = ['$stateProvider'];

    function stateConfig($stateProvider) {
        $stateProvider.state('provider-health', {
            parent: 'system',
            url: '/provider-health',
            data: {
                authorities: ['ROLE_ADMIN'],
                pageTitle: 'providerHealth.title'
            },
            views: {
                'content@base': {
                    templateUrl: 'app/admin/provider-health/provider-health.html',
                    controller: 'ProviderHealthController',
                    controllerAs: 'vm'
                }
            },
            resolve: {
                translatePartialLoader: ['$translate', '$translatePartialLoader', function ($translate, $translatePartialLoader) {
                    $translatePartialLoader.addPart('providerHealth');
                    return $translate.refresh();
                }]
            }
        });
    }
})();
