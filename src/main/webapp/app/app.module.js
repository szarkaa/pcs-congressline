(function() {
    'use strict';

    angular
        .module('pcsApp', [
            'ngStorage',
            'tmh.dynamicLocale',
            'pascalprecht.translate',
            'ngResource',
            'ngCookies',
            'ngAria',
            'ngCacheBuster',
            'ngSanitize',
            'ngFileUpload',
            'ui.bootstrap',
            'ui.bootstrap.datetimepicker',
            'ui.router',
            'infinite-scroll',
            // jhipster-needle-angularjs-add-module JHipster will add new module here
            'angular-loading-bar',
            'ui.select',
            'cgNotify',
            'datatables',
            'datatables.buttons',
            'summernote'
        ])
        .run(run);

    run.$inject = ['stateHandler', 'translationHandler', 'modalStackHandler'];

    function run(stateHandler, translationHandler, modalStackHandler) {
        stateHandler.initialize();
        translationHandler.initialize();
        modalStackHandler.initialize();
    }
})();
