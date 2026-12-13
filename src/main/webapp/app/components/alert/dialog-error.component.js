(function() {
    'use strict';

    /**
     * <cl-dialog-error>: shows the error of a failed server request inline, as the new design's red banner, in place
     * of the old jhi-alert-error toast. It listens to the same 'pcsApp.httpError' event (emitted by the error handler
     * interceptor) while the dialog or page that holds it is open, and resolves the message the same way.
     */
    var clDialogError = {
        template: '<div class="cl-server-alert cl-dialog-error" ng-if="$ctrl.message" role="alert">' +
                      '<i class="fa fa-exclamation-triangle"></i>' +
                      '<span class="cl-dialog-error__text">{{$ctrl.message}}</span>' +
                      '<button type="button" class="cl-dialog-error__close" ng-click="$ctrl.message = null" ' +
                          'aria-label="{{\'entity.action.close\' | translate}}"><i class="fa fa-times"></i></button>' +
                  '</div>',
        controller: ClDialogErrorController
    };

    angular
        .module('pcsApp')
        .component('clDialogError', clDialogError);

    ClDialogErrorController.$inject = ['$scope', '$rootScope', '$translate'];

    function ClDialogErrorController($scope, $rootScope, $translate) {
        var $ctrl = this;
        $ctrl.message = null;

        var unbind = $rootScope.$on('pcsApp.httpError', function (event, httpResponse) {
            $ctrl.message = messageOf(httpResponse);
        });

        $scope.$on('$destroy', function () {
            unbind();
        });

        function messageOf(httpResponse) {
            var errorHeader = httpResponse.headers && httpResponse.headers('X-pcsApp-error');
            var constraintViolationHeader = httpResponse.headers && httpResponse.headers('X-pcsApp-constraint-violation');
            var entityKey = httpResponse.headers && httpResponse.headers('X-pcsApp-params');
            entityKey = entityKey ? decodeURIComponent(entityKey) : entityKey;
            var data = httpResponse.data;

            // AngularJS reports a request that got no response (server down, network lost) as -1, older versions as 0
            if (httpResponse.status <= 0) {
                return $translate.instant('error.server.not.reachable');
            }
            if (errorHeader) {
                var translateEntity = httpResponse.headers('X-pcsApp-translate');
                var entityName = translateEntity ? $translate.instant('global.menu.entities.' + entityKey) : entityKey;
                return $translate.instant(errorHeader, {entityName: entityName});
            }
            if (constraintViolationHeader) {
                return $translate.instant(constraintViolationHeader, {entityName: $translate.instant('global.menu.constraints.' + entityKey)});
            }
            if (data && data.fieldErrors && data.fieldErrors.length) {
                return data.fieldErrors.map(function (fieldError) {
                    // 'something[14].other[4].id' -> 'something[].other[].id', as the translations are written
                    var field = fieldError.field.replace(/\[\d*\]/g, '[]');
                    var fieldName = $translate.instant('pcsApp.' + fieldError.objectName + '.' + field);
                    return $translate.instant('error.' + fieldError.message, {fieldName: fieldName});
                }).join(' ');
            }
            if (httpResponse.status === 404) {
                return $translate.instant('error.url.not.found');
            }
            if (data && data.message) {
                return $translate.instant(data.message, data);
            }
            return $translate.instant('error.internalServerError');
        }
    }
})();
