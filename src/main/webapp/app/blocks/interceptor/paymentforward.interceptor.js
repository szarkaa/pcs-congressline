(function() {
    'use strict';

    angular
        .module('pcsApp')
        .factory('paymentForwardInterceptor', paymentForwardInterceptor);

    paymentForwardInterceptor.$inject = ['$q', '$injector', '$window'];

    function paymentForwardInterceptor ($q, $injector, $window) {
        var service = {
            response: response
        };

        return service;

        function response (response) {
            var redirectHeader = response.headers('X-pcsApp-payment-redirect');
            if (angular.isString(redirectHeader) && redirectHeader) {
                $window.location.href = redirectHeader;
                // Never settle: the page is leaving for the payment provider, so the caller must stay in its
                // "sending" state instead of handling a success or (with an undefined response) an error
                return $q.defer().promise;
            }
            return response;
        }
    }
})();
