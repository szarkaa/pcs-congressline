(function() {
    'use strict';

    angular
        .module('pcsApp')
        .directive('sendConfirmationToSelectedDialog', sendConfirmationToSelectedDialog);

    sendConfirmationToSelectedDialog.$inject = ['$uibModal'];

    function sendConfirmationToSelectedDialog($uibModal) {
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
                    templateUrl: 'app/entities/general-registration-report/send-confirmation-to-selected-dialog.html',
                    controller: 'SendConfirmationToSelectedDialogController',
                    controllerAs: 'vm',
                    size: 'md',
                    resolve: {
                        confirmationSettings: function(){
                            return {registrationIds: scope.ids()};
                        },
                        translatePartialLoader: ['$translate', '$translatePartialLoader', function ($translate, $translatePartialLoader) {
                            $translatePartialLoader.addPart('sendConfirmationToSelectedDialog');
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
