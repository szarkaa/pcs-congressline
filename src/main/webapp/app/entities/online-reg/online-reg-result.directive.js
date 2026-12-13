(function() {
    'use strict';

    /*
     * Result card of the public online registration pages: submission success on the form page,
     * the online registration error page and the Stripe / K&H payment result pages.
     * The model is built by the OnlineRegResult service.
     */
    angular
        .module('pcsApp')
        .directive('clPubregResult', clPubregResult);

    function clPubregResult () {
        return {
            restrict: 'E',
            scope: {
                result: '<'
            },
            templateUrl: 'app/entities/online-reg/online-reg-result.html'
        };
    }
})();
