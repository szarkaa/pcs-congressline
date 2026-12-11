(function() {
    'use strict';

    angular
        .module('pcsApp')
        .directive('clSortTh', clSortTh);

    /**
     * Makes a <th> clickable to sort a ClTable state by the given field. Expects
     * the column header's own translated label to already be in the markup (so
     * this directive never fights angular-translate for the element's content)
     * plus a sibling <i class="cl-sort-icon"> that it toggles direction classes on:
     *
     *   <th cl-sort-th="name" sort-state="vm.table">
     *       <span data-translate="pcsApp.workplace.name">Name</span>
     *       <i class="fa cl-sort-icon"></i>
     *   </th>
     */
    function clSortTh () {
        return {
            restrict: 'A',
            link: function (scope, element, attrs) {
                var field = attrs.clSortTh;
                var icon = element[0].querySelector('.cl-sort-icon');

                element.addClass('cl-sortable');
                element.on('click', function () {
                    scope.$apply(function () {
                        scope.$eval(attrs.sortState).setSort(field);
                    });
                });

                scope.$watch(function () {
                    var state = scope.$eval(attrs.sortState);
                    return state.sort.field === field ? state.sort.direction : null;
                }, updateIcon);

                function updateIcon (direction) {
                    element.toggleClass('cl-sorted', !!direction);
                    if (!icon) {
                        return;
                    }
                    icon.classList.toggle('fa-sort', !direction);
                    icon.classList.toggle('fa-sort-asc', direction === 'asc');
                    icon.classList.toggle('fa-sort-desc', direction === 'desc');
                }
            }
        };
    }
})();
