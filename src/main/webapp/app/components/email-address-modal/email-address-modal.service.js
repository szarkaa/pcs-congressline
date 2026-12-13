(function() {
    'use strict';

    angular
        .module('pcsApp')
        .factory('EmailAddressModal', EmailAddressModal);

    EmailAddressModal.$inject = ['$q', '$uibModal'];

    /**
     * Modal that asks for the e-mail address something (a confirmation, an invoice)
     * is sent to, before the calling page sends it. Replaces the former inline
     * "send by mail" panels that opened below the page's button row.
     *
     *   EmailAddressModal.open({
     *       titleKey: 'pcsApp.invoice.sendInvoiceByMail',   // modal title (translation key)
     *       labelKey: 'pcsApp.invoice.confirmation.email',  // field label (translation key)
     *       email: vm.registration.email                    // prefilled address
     *   }).then(function (email) { ... send to email ... });
     *
     * The promise resolves with the address when Send is clicked; Cancel or closing
     * the modal leaves it unresolved, so the page simply does nothing.
     */
    function EmailAddressModal ($q, $uibModal) {
        return {
            open: open
        };

        function open (settings) {
            return $uibModal.open({
                templateUrl: 'app/components/email-address-modal/email-address-modal.html',
                controller: 'EmailAddressModalController',
                controllerAs: 'vm',
                size: 'md',
                resolve: {
                    settings: function () {
                        return settings;
                    }
                }
            }).result.then(function (email) {
                return email;
            }, function () {
                // dismissed: keep the promise pending, the caller only reacts to a send
                return $q(angular.noop);
            });
        }
    }
})();
