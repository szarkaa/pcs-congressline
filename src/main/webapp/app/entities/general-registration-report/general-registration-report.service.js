(function() {
    'use strict';
    angular
        .module('pcsApp')
        .factory('GeneralRegistrationReport', GeneralRegistrationReport);

    GeneralRegistrationReport.$inject = ['$resource'];

    function GeneralRegistrationReport ($resource) {
        var resourceUrl =  'api/general-registration-report';

        return $resource(resourceUrl, {}, {
            'query': { method: 'GET', isArray: true},
            'sendGeneralEmailToSelected': {
                method: 'POST',
                url: 'api/general-registration-report/send-general-email-to-selected'
            },
            'bulkUpdateProperties': {
                method: 'POST',
                url: 'api/general-registration-report/bulk-update-properties'
            }
        });
    }
})();
