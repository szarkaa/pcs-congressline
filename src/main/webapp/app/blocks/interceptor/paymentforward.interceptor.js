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
            if (angular.isString(redirectHeader)) {
                // console.log(redirectHeader);
                if (redirectHeader) {
                    $window.location.href = redirectHeader;
                    return;
                }
            }
            return response;
        }
    }
})();
