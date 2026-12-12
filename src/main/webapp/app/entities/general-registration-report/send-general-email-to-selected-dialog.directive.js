(function() {
    'use strict';

    angular
        .module('pcsApp')
        .directive('sendGeneralEmailToSelectedDialog', sendGeneralEmailToSelectedDialog);

    sendGeneralEmailToSelectedDialog.$inject = ['$uibModal'];

    function sendGeneralEmailToSelectedDialog($uibModal) {
        var directive = {
            transclude: true,
            restrict: 'EA',
            template: '<span ng-click="open()" ng-transclude>{{email}}</span>',
            scope: {
                ids: "&"
            },
            link: linkFunc
        };

        return directive;

        function linkFunc(scope, element, attrs) {
            scope.open = function() {
                $uibModal.open({
                    templateUrl: 'app/entities/general-registration-report/send-general-email-to-selected-dialog.html',
                    controller: 'SendGeneralEmailToSelectedDialogController',
                    controllerAs: 'vm',
                    size: 'md',
                    resolve: {
                        registrationSettings: function() {
                            return {registrationIds: scope.ids()};
                        },
                        translatePartialLoader: ['$translate', '$translatePartialLoader', function ($translate, $translatePartialLoader) {
                            $translatePartialLoader.addPart('sendGeneralEmailToSelectedDialog');
                            $translatePartialLoader.addPart('global');
                            return $translate.refresh();
                        }]
                    }
                }).result.then(function() {

                }, function() {

                });
            };
        }
    }
})();
