(function() {
    'use strict';

    angular
        .module('pcsApp')
        .component('clSearchBox', {
            bindings: {
                state: '<',
                placeholder: '@',
                minChars: '@'
            },
            template:
                '<div class="cl-search-bar">' +
                    '<i class="fa fa-search"></i>' +
                    '<input type="text" ng-model="$ctrl.term" ng-change="$ctrl.onChange()" ng-trim="false" ' +
                        'ng-model-options="{debounce: 300}" placeholder="{{$ctrl.placeholder}}">' +
                    '<button type="button" class="cl-search-clear" ng-if="$ctrl.term" ng-click="$ctrl.clear()">' +
                        '<i class="fa fa-times"></i>' +
                    '</button>' +
                '</div>',
            controller: ClSearchBoxController
        });

    // ng-trim="false" above keeps a trailing space in $ctrl.term (ngModel trims
    // by default, and that's an ng-trim attribute, not an ngModelOptions key),
    // so e.g. "2B " still counts as 3 chars and reaches the length check below
    // instead of silently collapsing to "2B" first.
    // default minimum; a table can lower it with min-chars="..." (e.g. searching by short numeric ids)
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
            // length alone would let a term of nothing but spaces (e.g. "   ")
            // through once it reaches MIN_CHARS - require at least one
            // non-whitespace character too, so only an actually-empty term
            // (the cleared-search case) or a term with real content triggers.
            var minChars = $ctrl.minChars ? parseInt($ctrl.minChars, 10) : MIN_CHARS;
            if ($ctrl.term.length === 0 || ($ctrl.term.length >= minChars && $ctrl.term.trim().length > 0)) {
                $ctrl.state.setKeyword($ctrl.term);
            }
        }

        function clear () {
            $ctrl.term = '';
            $ctrl.state.setKeyword('');
        }
    }
})();
