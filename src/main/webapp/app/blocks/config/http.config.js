(function() {
    'use strict';

    angular
        .module('pcsApp')
        .config(httpConfig);

    httpConfig.$inject = ['$urlRouterProvider', '$httpProvider', 'httpRequestInterceptorCacheBusterProvider', '$urlMatcherFactoryProvider', '$locationProvider', '$qProvider'];

    function httpConfig($urlRouterProvider, $httpProvider, httpRequestInterceptorCacheBusterProvider, $urlMatcherFactoryProvider, $locationProvider, $qProvider) {

        //enable CSRF
        $httpProvider.defaults.xsrfCookieName = 'CSRF-TOKEN';
        $httpProvider.defaults.xsrfHeaderName = 'X-CSRF-TOKEN';

        //Cache everything except rest api requests
        httpRequestInterceptorCacheBusterProvider.setMatchlist([/.*api.*/, /.*protected.*/], true);

        // AngularJS 1.6 changed the default $location hash-prefix from '' to '!' (#!/ instead
        // of #/) - keep the pre-1.6 URL format so existing bookmarks/links stay valid.
        $locationProvider.hashPrefix('');

        // AngularJS 1.6 also started logging every unhandled $q rejection to the console by
        // default - including ui-router's own internal "transition superseded/aborted/failed"
        // signals whenever a resolve redirects via $state.go() while its own transition is
        // still in flight (e.g. online-reg.state.js's congress resolve). That pattern is
        // normal ui-router flow control, not a bug, so restore the pre-1.6 silent behavior.
        $qProvider.errorOnUnhandledRejections(false);

        $urlRouterProvider.otherwise('/');

        $httpProvider.interceptors.push('errorHandlerInterceptor');
        $httpProvider.interceptors.push('authExpiredInterceptor');
        $httpProvider.interceptors.push('notificationInterceptor');
        $httpProvider.interceptors.push('paymentForwardInterceptor');
        // jhipster-needle-angularjs-add-interceptor JHipster will add new application http interceptor here

        $urlMatcherFactoryProvider.type('boolean', {
            name : 'boolean',
            decode: function(val) { return val === true || val === 'true'; },
            encode: function(val) { return val ? 1 : 0; },
            equals: function(a, b) { return this.is(a) && a === b; },
            is: function(val) { return [true,false,0,1].indexOf(val) >= 0; },
            pattern: /bool|true|0|1/
        });
    }
})();
