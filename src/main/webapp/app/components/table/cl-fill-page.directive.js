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
     * while such a page is shown, via the cl-fill-mode class on <body>. A counter
     * (not a plain add/remove) keeps the class right during state transitions,
     * where the next fill page may link before the previous one is destroyed.
     */
    var activePages = 0;

    function clFillPage ($document) {
        return {
            restrict: 'A',
            link: function (scope, element) {
                var body = $document.find('body');

                element.addClass('cl-fill-page');
                activePages++;
                body.addClass('cl-fill-mode');

                scope.$on('$destroy', function () {
                    activePages = Math.max(0, activePages - 1);
                    if (!activePages) {
                        body.removeClass('cl-fill-mode');
                    }
                });
            }
        };
    }
})();
