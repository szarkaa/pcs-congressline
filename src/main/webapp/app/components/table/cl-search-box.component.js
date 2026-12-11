(function() {
    'use strict';

    angular
        .module('pcsApp')
        .component('clSearchBox', {
            bindings: {
                state: '<',
                placeholder: '@'
            },
            template:
                '<div class="cl-search-bar">' +
                    '<i class="fa fa-search"></i>' +
                    '<input type="text" ng-model="$ctrl.term" ng-change="$ctrl.onChange()" ' +
                        'ng-model-options="{debounce: 300}" placeholder="{{$ctrl.placeholder}}">' +
                    '<button type="button" class="cl-search-clear" ng-if="$ctrl.term" ng-click="$ctrl.clear()">' +
                        '<i class="fa fa-times"></i>' +
                    '</button>' +
                '</div>',
            controller: ClSearchBoxController
        });

    var MIN_CHARS = 3;

    function ClSearchBoxController () {
        var $ctrl = this;

        $ctrl.term = '';
        $ctrl.onChange = onChange;
        $ctrl.clear = clear;
        $ctrl.$onInit = onInit;

        function onInit () {
            // the table state may already carry a keyword restored from a
            // previous instance of this table (e.g. after a create/edit/delete
            // dialog reloaded the page) - reflect it in the input right away.
            $ctrl.term = $ctrl.state.keyword || '';
        }

        function onChange () {
            if ($ctrl.term.length === 0 || $ctrl.term.length >= MIN_CHARS) {
                $ctrl.state.setKeyword($ctrl.term);
            }
        }

        function clear () {
            $ctrl.term = '';
            $ctrl.state.setKeyword('');
        }
    }
})();
