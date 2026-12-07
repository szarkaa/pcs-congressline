(function() {
    'use strict';

    angular
        .module('pcsApp')
        .directive('sendFinancialNoticeToSelectedDialog', sendFinancialNoticeToSelectedDialog);

    sendFinancialNoticeToSelectedDialog.$inject = ['$uibModal'];

    function sendFinancialNoticeToSelectedDialog($uibModal) {
        var directive = {
            transclude: true,
            restrict: 'EA',
            template: '<a ng-click="open()" ng-transclude>{{email}}</a>',
            scope: {
                ids: "&"
            },
            link: linkFunc
        };

        return directive;

        function linkFunc(scope, element, attrs) {
            scope.open = function() {
                $uibModal.open({
                    templateUrl: 'app/entities/financial-report/send-financial-notice-to-selected-dialog.html',
                    controller: 'SendFinancialNoticeToSelectedDialogController',
                    controllerAs: 'vm',
                    size: 'md',
                    resolve: {
                        confirmationSettings: function() {
                            return {
                                sendAllEmail: '',
                                language: 'hu',
                                optionalText: '',
                                registrationIds: scope.ids(),
                                congressId: null
                            };
                        },
                        translatePartialLoader: ['$translate', '$translatePartialLoader', function ($translate, $translatePartialLoader) {
                            $translatePartialLoader.addPart('sendFinancialNoticeToSelectedDialog');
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
