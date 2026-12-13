(function() {
    'use strict';

    /*
     * Result page of the Stripe and K&H online payments. The success / failure urls are registered at the
     * payment providers (Stripe success_url / cancel_url, K&H return url redirect), so the states and their
     * urls must stay as they are; the state's data.paymentOutcome tells which one was hit.
     */
    angular
        .module('pcsApp')
        .controller('OnlineRegPaymentResultController', OnlineRegPaymentResultController);

    OnlineRegPaymentResultController.$inject = ['$state', '$stateParams', 'OnlineReg', 'OnlineRegResult', 'paymentResult'];

    function OnlineRegPaymentResultController ($state, $stateParams, OnlineReg, OnlineRegResult, paymentResult) {
        var vm = this;
        var success = $state.current.data && $state.current.data.paymentOutcome === 'success';

        vm.paymentResult = paymentResult;
        vm.page = {
            colorCode: paymentResult ? paymentResult.colorCode : null,
            congressUuid: paymentResult ? paymentResult.congressUuid : null,
            eyebrowKey: 'pcsApp.onlineReg.home.titleOnlinePayment',
            heading: paymentResult ? paymentResult.congressName : null,
            headingKey: 'pcsApp.onlineReg.home.titleOnlinePayment',
            result: success ? OnlineRegResult.paymentSuccess(paymentResult) : OnlineRegResult.paymentFailure(paymentResult)
        };

        if (paymentResult && paymentResult.paymentMethod === 'STRIPE') {
            OnlineReg.setStripePaymentStatus({txId: $stateParams.txid});
        }
    }
})();
