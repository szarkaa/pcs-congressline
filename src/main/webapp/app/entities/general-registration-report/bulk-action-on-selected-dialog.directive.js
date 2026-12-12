(function() {
    'use strict';

    angular
        .module('pcsApp')
        .directive('bulkActionOnSelectedDialog', bulkActionOnSelectedDialog);

    bulkActionOnSelectedDialog.$inject = ['$uibModal'];

    function bulkActionOnSelectedDialog($uibModal) {
        var directive = {
            transclude: true,
            restrict: 'EA',
            template: '<span ng-click="open()" ng-transclude></span>',
            scope: {
                ids: "&",
                onClose: "&"
            },
            link: linkFunc
        };

        return directive;

        function linkFunc(scope, element, attrs) {
            scope.open = function() {
                $uibModal.open({
                    templateUrl: 'app/entities/general-registration-report/bulk-action-on-selected-dialog.html',
                    controller: 'BulkActionOnSelectedDialogController',
                    controllerAs: 'vm',
                    size: 'md',
                    resolve: {
                        registrationSettings: function() {
                            return {registrationIds: scope.ids()};
                        },
                        translatePartialLoader: ['$translate', '$translatePartialLoader', function ($translate, $translatePartialLoader) {
                            $translatePartialLoader.addPart('bulkActionOnSelectedDialog');
                            $translatePartialLoader.addPart('generalRegistrationReport');
                            $translatePartialLoader.addPart('global');
                            return $translate.refresh();
                        }]
                    }
                }).result.finally(function() {
                    // the toggles are saved immediately, so refresh the caller however the dialog was closed
                    scope.onClose();
                });
            };
        }
    }
})();
