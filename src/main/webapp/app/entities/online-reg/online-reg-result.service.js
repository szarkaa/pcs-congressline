(function() {
    'use strict';

    /*
     * Builds the result models shown after an online registration is submitted, or when the registrant
     * returns from the Stripe / K&H payment pages, or lands on the online registration error page.
     * Every notification and error message of these pages is decided here; the views only render the
     * model with the cl-pubreg-result directive.
     *
     * Public page code: keep it ES5 (no let/const/arrow functions), see .cl-pubreg in main.css.
     */
    angular
        .module('pcsApp')
        .factory('OnlineRegResult', OnlineRegResult);

    OnlineRegResult.$inject = [];

    function OnlineRegResult () {
        var PREFIX = 'pcsApp.onlineReg.';
        var REGISTRATION_ERRORS = ['congress-not-exist', 'congress-closed', 'currency-not-exist'];
        // K&H resultCode 0: the request was processed, paymentTrxStatus tells why the payment did not succeed
        var KH_SUCCESS_CODE = '0';
        var KH_RESULT_CODES = {
            '120': 'merchantBlocked',
            '130': 'sessionExpired',
            '140': 'paymentNotFound'
        };

        return {
            submissionSuccess: submissionSuccess,
            registrationError: registrationError,
            paymentSuccess: paymentSuccess,
            paymentFailure: paymentFailure,
            getPaymentFailureStatus: getPaymentFailureStatus,
            getWebsiteUrl: getWebsiteUrl
        };

        // The online registration form has been saved and no online payment follows
        function submissionSuccess (website) {
            return {
                type: 'success',
                icon: 'fa-check',
                titleKey: PREFIX + 'home.submitSuccessTitle',
                notices: [
                    notice('success', 'fa-check-circle', 'message.submitOnlineSuccess'),
                    spamWarning()
                ],
                websiteUrl: getWebsiteUrl(website)
            };
        }

        // The form could not be opened (unknown congress or currency, closed registration)
        function registrationError (errorId, website) {
            var id = REGISTRATION_ERRORS.indexOf(errorId) !== -1 ? errorId : 'unknown-error';
            return {
                type: 'danger',
                icon: 'fa-exclamation-triangle',
                titleKey: PREFIX + 'error.' + id,
                notices: [],
                websiteUrl: getWebsiteUrl(website)
            };
        }

        // Landing on the success url (Stripe success url, or K&H return url redirected as success)
        function paymentSuccess (paymentResult) {
            if (!paymentResult) {
                // An unknown transaction id must never be reported as a successful payment
                return paymentFailure(null);
            }
            return {
                type: 'success',
                icon: 'fa-check',
                titleKey: PREFIX + 'home.paymentSuccessTitle',
                notices: [notice('success', 'fa-check-circle', 'message.paymentSuccess')],
                infoKey: PREFIX + 'message.paymentSuccessInfo',
                infoValues: {
                    amount: paymentResult.amount !== null && angular.isDefined(paymentResult.amount) ? paymentResult.amount : '',
                    currency: paymentResult.currency || ''
                },
                notesAfterInfo: [spamWarning()],
                websiteUrl: getWebsiteUrl(paymentResult.website)
            };
        }

        // Landing on the failure url (Stripe cancel url, or K&H return url redirected as failure)
        function paymentFailure (paymentResult) {
            var status = getPaymentFailureStatus(paymentResult);
            return {
                type: 'danger',
                icon: 'fa-times',
                titleKey: PREFIX + 'home.paymentFailureTitle',
                notices: [notice('danger', 'fa-exclamation-circle', 'message.paymentFailure.' + status)],
                infoKey: PREFIX + 'message.paymentFailureInfo.' + status,
                websiteUrl: getWebsiteUrl(paymentResult ? paymentResult.website : null)
            };
        }

        function getPaymentFailureStatus (paymentResult) {
            if (!paymentResult) {
                return 'paymentNotFound';
            }
            // Stripe only sends the registrant to the cancel url when they leave the Stripe checkout page;
            // a declined card is retried on the checkout page itself
            if (paymentResult.paymentMethod === 'STRIPE') {
                return 'paymentCancelled';
            }
            var code = paymentResult.paymentTrxResultCode;
            if (code === KH_SUCCESS_CODE) {
                if (paymentResult.paymentTrxStatus === 'PAYMENT_CANCELLED') {
                    return 'paymentCancelled';
                }
                if (paymentResult.paymentTrxStatus === 'PAYMENT_DENIED') {
                    return paymentResult.paymentTrxResultMessage === 'Session expired' ? 'sessionExpired' : 'paymentDenied';
                }
                return 'generalError';
            }
            return KH_RESULT_CODES[code] || 'generalError';
        }

        // Congress website is free text: it may or may not contain the protocol
        function getWebsiteUrl (website) {
            if (!website) {
                return null;
            }
            var url = String(website).replace(/^\s+|\s+$/g, '');
            if (!url) {
                return null;
            }
            return /^https?:\/\//i.test(url) ? url : 'https://' + url;
        }

        function spamWarning () {
            return notice('warning', 'fa-envelope', 'message.submitOnlineSpamWarning');
        }

        function notice (type, icon, key, values) {
            return {type: type, icon: icon, key: PREFIX + key, values: values};
        }
    }
})();
