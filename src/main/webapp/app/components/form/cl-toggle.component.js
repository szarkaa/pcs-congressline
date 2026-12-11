(function() {
    'use strict';

    angular
        .module('pcsApp')
        .component('clToggle', {
            bindings: {
                model: '=',
                disabled: '<',
                onChange: '&'
            },
            template:
                '<button type="button" class="cl-toggle" ng-class="{\'cl-toggle--on\': $ctrl.model}" ' +
                    'ng-disabled="$ctrl.disabled" ng-click="$ctrl.toggle()" role="switch" aria-checked="{{!!$ctrl.model}}">' +
                    '<span class="cl-toggle__thumb"></span>' +
                '</button>',
            controller: ClToggleController
        });

    ClToggleController.$inject = ['$timeout'];

    function ClToggleController ($timeout) {
        var $ctrl = this;

        $ctrl.toggle = toggle;

        function toggle () {
            if ($ctrl.disabled) {
                return;
            }
            $ctrl.model = !$ctrl.model;
            // the two-way binding only reaches the parent scope during the digest
            // following this click, so notify afterwards - an on-change handler
            // can then read its own (already updated) model, like with ng-change
            $timeout($ctrl.onChange);
        }
    }
})();
