(function() {
    'use strict';
    angular
        .module('pcsApp')
        .factory('Confirmation', Confirmation);

    Confirmation.$inject = ['$http', 'PdfTab'];

    function Confirmation($http, PdfTab) {
        return {
            'printConfirmation': function (confirmation) {
                // open the PDF in a new tab (opened right away, while handling the click) instead of downloading it,
                // titled with the file name the server sends
                var tab = PdfTab.open();
                $http.post('api/registrations/confirmation/pdf', confirmation, {responseType: 'arraybuffer'})
                    .then(function(response) {
                        tab.showPdfResponse(response, 'confirmation.pdf');
                    }, function() {
                        tab.close();
                    });
            },
            'sendAndPrintConfirmation': function (confirmation) {
                // open the PDF in a new tab (opened right away, while handling the click) instead of downloading it,
                // titled with the file name the server sends
                var tab = PdfTab.open();
                $http.post('api/registrations/confirmation/send-pdf', confirmation, {responseType: 'arraybuffer'})
                    .then(function(response) {
                        tab.showPdfResponse(response, 'confirmation.pdf');
                    }, function() {
                        tab.close();
                    });
            },
            'sendConfirmationToSelected': function (confirmation, onSuccess, onFailure) {
                $http.post('api/registrations/confirmation/send-to-selected', confirmation).then(onSuccess, onFailure);
            },
            'sendFinancialNoticeToSelected': function (confirmation, onSuccess, onFailure) {
                $http.post('api/registrations/confirmation/notice-to-selected', confirmation).then(onSuccess, onFailure);
            },
            'sendAllConfirmationToEmail': function (confirmation, onSuccess, onFailure) {
                $http.post('api/registrations/confirmation/send-all-to-email', confirmation).then(onSuccess, onFailure);
            }
        };
    }
})();
