(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('BackendOnlineRegDialogController', BackendOnlineRegDialogController);

    BackendOnlineRegDialogController.$inject = ['$state', '$http', '$window', 'entity', 'BackendOnlineReg', 'DataUtils', 'PdfTab'];

    function BackendOnlineRegDialogController ($state, $http, $window, entity, BackendOnlineReg, DataUtils, PdfTab) {
        var vm = this;

        var PAYMENT_METHOD_KEYS = {
            TRANSFER: 'pcsApp.onlineReg.bankTransfer',
            CHECK: 'pcsApp.onlineReg.check',
            CARD: 'pcsApp.onlineReg.creditCard'
        };

        vm.backendOnlineReg = entity;
        vm.customAnswers = [];
        vm.byteSize = DataUtils.byteSize;
        vm.paymentMethodKey = PAYMENT_METHOD_KEYS[entity.paymentMethod];
        vm.downloadAttachment = downloadAttachment;
        vm.openPdf = openPdf;
        vm.cancel = cancel;

        BackendOnlineReg.queryCustomAnswers({id: entity.id}, function (result) {
            vm.customAnswers = result;
        });

        function cancel () {
            $state.go('^');
        }

        function downloadAttachment (id) {
            $window.open('/api/backend-online-regs/' + id + '/download', '_blank');
        }

        // the PDF opens in a new tab (opened right away, while handling the click), titled with its file name
        function openPdf (id) {
            var tab = PdfTab.open();
            $http.get('/api/registration/online/' + id + '/pdf', {responseType: 'arraybuffer'})
                .then(function (response) {
                    tab.showPdfResponse(response, 'online-reg-' + id + '.pdf');
                }, tab.close);
        }
    }
})();
