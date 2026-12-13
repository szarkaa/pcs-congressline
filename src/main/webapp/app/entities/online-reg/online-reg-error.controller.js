(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('OnlineRegErrorController', OnlineRegErrorController);

    OnlineRegErrorController.$inject = ['$stateParams', '$translate', 'tmhDynamicLocale', 'OnlineRegResult', 'congress'];

    function OnlineRegErrorController ($stateParams, $translate, tmhDynamicLocale, OnlineRegResult, congress) {
        var vm = this;
        var config = congress ? congress.onlineRegConfig : null;
        var language = $stateParams.language || (config ? config.defaultLanguage : null);

        if (language) {
            $translate.use(language);
            tmhDynamicLocale.set(language);
        }

        vm.page = {
            colorCode: config ? config.colorCode : null,
            congressUuid: congress ? congress.uuid : null,
            eyebrowKey: 'pcsApp.onlineReg.home.mainTitle',
            heading: congress ? congress.name : null,
            headingKey: 'pcsApp.onlineReg.home.registrationErrorTitle',
            result: OnlineRegResult.registrationError($stateParams.errorId, congress ? congress.website : null)
        };
    }
})();
