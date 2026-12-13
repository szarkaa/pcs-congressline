(function() {
    'use strict';

    angular
        .module('pcsApp')
        .directive('clTable', clTableRowEdit);

    clTableRowEdit.$inject = ['$window'];

    /**
     * Double-clicking a body row of any .cl-table clicks that row's edit button,
     * i.e. the button marked with the cl-row-edit class:
     *
     *   <td>
     *       <div class="cl-row-actions">
     *           <button class="cl-icon-btn cl-row-edit" ui-sref="country.edit({id: country.id})" ...><i class="fa fa-pencil"></i></button>
     *           ...
     *
     * Bound as a class directive, so every .cl-table gets it without extra markup;
     * rows without a (visible, enabled) cl-row-edit button are left alone, and so
     * are double-clicks on the row's own controls (buttons, links, form fields).
     * Not to be confused with the ClTable service (sort/filter/paging state).
     */
    var INTERACTIVE = 'a, button, input, select, textarea, label, .ui-select-container';

    function clTableRowEdit ($window) {
        return {
            restrict: 'C',
            link: function (scope, element) {
                var table = element[0];

                element.on('dblclick', function (event) {
                    var row = closest(event.target, 'tr', table);
                    if (!row || !row.parentNode || row.parentNode.tagName !== 'TBODY' || closest(event.target, INTERACTIVE, row)) {
                        return;
                    }
                    // only this row's own edit button, not one in a nested table
                    var button = row.querySelector('.cl-row-edit');
                    if (!button || closest(button, 'tr', table) !== row || button.disabled || !button.offsetParent) {
                        return;
                    }
                    clearSelection();
                    button.click();
                });

                scope.$on('$destroy', function () {
                    element.off('dblclick');
                });
            }
        };

        // nearest ancestor-or-self matching the selector, without leaving the boundary element
        function closest (node, selector, boundary) {
            while (node && node !== boundary && node.nodeType === 1) {
                if (matches(node, selector)) {
                    return node;
                }
                node = node.parentNode;
            }
            return null;
        }

        function matches (node, selector) {
            var fn = node.matches || node.msMatchesSelector || node.webkitMatchesSelector;
            return fn.call(node, selector);
        }

        // a double-click selects the word under the pointer; drop that selection
        function clearSelection () {
            var selection = $window.getSelection && $window.getSelection();
            if (selection && selection.removeAllRanges) {
                selection.removeAllRanges();
            }
        }
    }
})();
