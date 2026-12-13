(function() {
    'use strict';

    /**
     * <cl-toaster>: the stack of toast notifications in the top right corner, in the new design. It is placed once,
     * in index.html, and shows what AlertService.success/error/warning/info add while toasts are on (alert.config.js).
     * A toast closes by itself after its timeout; hovering it keeps it open.
     */
    var clToaster = {
        template: '<div class="cl-toaster" aria-live="polite">' +
                      '<div class="cl-toast cl-toast--{{::toast.type}}" ng-repeat="toast in $ctrl.toasts track by toast.id" ' +
                          'role="{{::toast.type === \'danger\' ? \'alert\' : \'status\'}}" ' +
                          'ng-mouseenter="$ctrl.pause(toast)" ng-mouseleave="$ctrl.resume(toast)">' +
                          '<span class="cl-toast__icon"><i class="fa {{::$ctrl.icon(toast.type)}}"></i></span>' +
                          '<div class="cl-toast__text" ng-bind-html="::toast.msg"></div>' +
                          '<button type="button" class="cl-toast__close" ng-click="$ctrl.close(toast)" ' +
                              'aria-label="{{\'entity.action.close\' | translate}}"><i class="fa fa-times"></i></button>' +
                      '</div>' +
                  '</div>',
        controller: ClToasterController
    };

    var ICONS = {
        success: 'fa-check',
        danger: 'fa-exclamation-circle',
        warning: 'fa-exclamation-triangle',
        info: 'fa-info'
    };

    angular
        .module('pcsApp')
        .component('clToaster', clToaster);

    ClToasterController.$inject = ['AlertService'];

    function ClToasterController(AlertService) {
        var $ctrl = this;

        $ctrl.toasts = AlertService.getToasts();
        $ctrl.close = AlertService.closeToast;
        $ctrl.pause = AlertService.pauseToast;
        $ctrl.resume = AlertService.resumeToast;
        $ctrl.icon = function (type) {
            return ICONS[type] || ICONS.info;
        };
    }
})();
