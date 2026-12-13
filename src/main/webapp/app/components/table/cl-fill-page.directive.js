(function() {
    'use strict';

    angular
        .module('pcsApp')
        .directive('clFillPage', clFillPage);

    clFillPage.$inject = ['$document'];

    /**
     * Marks a list page whose table card should fill the viewport down to the
     * footer, scrolling its rows inside the card instead of growing the page.
     * Put it on the page's root element and add cl-card--fill to the card that
     * holds the table; wrap the table in .cl-table-scroll:
     *
     *   <div cl-fill-page>
     *       <jhi-alert></jhi-alert>
     *       <div class="cl-card cl-card--fill">
     *           <div class="cl-card__head">...</div>
     *           <cl-search-box ...></cl-search-box>
     *           <div class="cl-table-scroll" ng-if="..."><table class="cl-table">...</table></div>
     *           <cl-pager ...></cl-pager>
     *       </div>
     *   </div>
     *
     * The page shell (#wrapper/#page-wrapper) only gets a fixed viewport height
     * while such a page is shown, via the cl-fill-mode class on <body>.
     *
     * cl-fill-page="stretch" is the lighter variant for single-card form pages
     * (e.g. Company profile): the cl-card--fill card only stretches down to the
     * footer when the page is shorter than the window, and a longer page keeps
     * scrolling the window as usual; either way the gap above the footer equals
     * the gap under the header (body class cl-stretch-mode).
     *
     * A counter per mode (not a plain add/remove) keeps the body class right
     * during state transitions, where the next page may link before the
     * previous one is destroyed.
     */
    var MODES = {
        fill: {pageClass: 'cl-fill-page', bodyClass: 'cl-fill-mode'},
        stretch: {pageClass: 'cl-stretch-page', bodyClass: 'cl-stretch-mode'}
    };
    var activePages = {fill: 0, stretch: 0};

    function clFillPage ($document) {
        return {
            restrict: 'A',
            link: function (scope, element, attrs) {
                var body = $document.find('body');
                var mode = attrs.clFillPage === 'stretch' ? 'stretch' : 'fill';

                element.addClass(MODES[mode].pageClass);
                activePages[mode]++;
                body.addClass(MODES[mode].bodyClass);

                scope.$on('$destroy', function () {
                    activePages[mode] = Math.max(0, activePages[mode] - 1);
                    if (!activePages[mode]) {
                        body.removeClass(MODES[mode].bodyClass);
                    }
                });
            }
        };
    }
})();
