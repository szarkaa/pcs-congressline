(function() {
    'use strict';

    angular
        .module('pcsApp')
        .component('clToggle', {
            bindings: {
                model: '=',
                disabled: '<'
            },
            template:
                '<button type="button" class="cl-toggle" ng-class="{\'cl-toggle--on\': $ctrl.model}" ' +
                    'ng-disabled="$ctrl.disabled" ng-click="$ctrl.toggle()" role="switch" aria-checked="{{!!$ctrl.model}}">' +
                    '<span class="cl-toggle__thumb"></span>' +
                '</button>',
            controller: ClToggleController
        });

    function ClToggleController () {
        var $ctrl = this;

        $ctrl.toggle = toggle;

        function toggle () {
            if ($ctrl.disabled) {
                return;
            }
            $ctrl.model = !$ctrl.model;
        }
    }
})();
