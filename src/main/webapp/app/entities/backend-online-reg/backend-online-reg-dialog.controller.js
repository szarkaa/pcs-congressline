(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('BackendOnlineRegDialogController', BackendOnlineRegDialogController);

    BackendOnlineRegDialogController.$inject = ['$state', '$http', '$window', 'entity', 'BackendOnlineReg', 'DataUtils'];

    function BackendOnlineRegDialogController ($state, $http, $window, entity, BackendOnlineReg, DataUtils) {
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
        vm.downloadPdf = downloadPdf;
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

        function downloadPdf (id) {
            $http.get('/api/registration/online/' + id + '/pdf', {responseType: 'arraybuffer'})
                .then(function (response) {
                    var contentDisposition = response.headers('Content-Disposition');
                    var filename = contentDisposition && contentDisposition.indexOf('filename=') !== -1
                        ? contentDisposition.split('filename=')[1].trim() : 'online-reg-' + id + '.pdf';
                    var url = ($window.URL || $window.webkitURL).createObjectURL(new Blob([response.data], {type: 'application/pdf'}));
                    var link = $window.document.createElement('a');
                    link.href = url;
                    link.download = filename;
                    $window.document.body.appendChild(link);
                    link.click();
                    $window.document.body.removeChild(link);
                });
        }
    }
})();
