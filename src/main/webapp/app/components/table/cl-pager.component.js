(function() {
    'use strict';

    angular
        .module('pcsApp')
        .component('clPager', {
            bindings: {
                state: '<'
            },
            template:
                '<div class="cl-pager" ng-if="$ctrl.state.totalItems">' +
                    '<span class="cl-pager__summary">{{$ctrl.rangeLabel()}}</span>' +
                    '<div class="cl-pager__controls">' +
                        '<button type="button" class="cl-icon-btn" title="{{\'entity.action.first\' | translate}}" ng-disabled="$ctrl.state.page <= 1" ng-click="$ctrl.go(1)"><i class="fa fa-angle-double-left"></i></button>' +
                        '<button type="button" class="cl-icon-btn" title="{{\'entity.action.previous\' | translate}}" ng-disabled="$ctrl.state.page <= 1" ng-click="$ctrl.go($ctrl.state.page - 1)"><i class="fa fa-angle-left"></i></button>' +
                        '<span class="cl-pager__page">{{$ctrl.state.page}} / {{$ctrl.state.totalPages}}</span>' +
                        '<button type="button" class="cl-icon-btn" title="{{\'entity.action.next\' | translate}}" ng-disabled="$ctrl.state.page >= $ctrl.state.totalPages" ng-click="$ctrl.go($ctrl.state.page + 1)"><i class="fa fa-angle-right"></i></button>' +
                        '<button type="button" class="cl-icon-btn" title="{{\'entity.action.last\' | translate}}" ng-disabled="$ctrl.state.page >= $ctrl.state.totalPages" ng-click="$ctrl.go($ctrl.state.totalPages)"><i class="fa fa-angle-double-right"></i></button>' +
                    '</div>' +
                '</div>',
            controller: ClPagerController
        });

    function ClPagerController () {
        var $ctrl = this;

        $ctrl.go = go;
        $ctrl.rangeLabel = rangeLabel;

        function go (page) {
            if (page >= 1 && page <= $ctrl.state.totalPages) {
                $ctrl.state.setPage(page);
            }
        }

        function rangeLabel () {
            var start = ($ctrl.state.page - 1) * $ctrl.state.pageSize + 1;
            var end = Math.min($ctrl.state.page * $ctrl.state.pageSize, $ctrl.state.totalItems);
            return start + '–' + end + ' / ' + $ctrl.state.totalItems;
        }
    }
})();
