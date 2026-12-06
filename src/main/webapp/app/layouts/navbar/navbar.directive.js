(function() {
    'use strict';

    angular
        .module('pcsApp')
        .directive('minimalizaSidebar', minimalizaSidebar)
        .directive('sideNavigation', sideNavigation);

    //minimalizaSidebar.$inject = ['$timeout'];
    sideNavigation.$inject = ['$timeout'];

    function minimalizaSidebar() {
        var directive = {
            restrict: 'A',
            template: '<a class="navbar-minimalize minimalize-styl-2 btn btn-primary " href="" ng-click="vm.minimalize()"><i class="fa fa-bars"></i></a>',
            controller: MinSidebarController,
            controllerAs: 'vm',
            bindToController: true
        };

        return directive;
    }

    function MinSidebarController () {
        var vm = this;
        vm.minimalize = minimalize;

        function minimalize () {
            $("body").toggleClass("mini-navbar");
            if (!$('body').hasClass('mini-navbar') || $('body').hasClass('body-small')) {
                // Hide menu in order to smoothly turn on when maximize menu
                $('#side-menu').hide();
                // For smoothly turn on menu
                setTimeout(
                    function () {
                        $('#side-menu').fadeIn(400);
                    }, 200);
            } else if ($('body').hasClass('fixed-sidebar')){
                $('#side-menu').hide();
                setTimeout(
                    function () {
                        $('#side-menu').fadeIn(400);
                    }, 100);
            } else {
                // Remove all inline style from jquery fadeIn function to reset menu state
                $('#side-menu').removeAttr('style');
            }
        }
    }

    function sideNavigation($timeout) {
        return {
            restrict: 'A',
            link: function(scope, element) {
                // Call the metsiMenu plugin and plug it to sidebar navigation
                $timeout(function(){
                    element.metisMenu();

                });

                // inspinia.js only recalculates #page-wrapper's min-height (the gray
                // content background) on window load/resize/scroll. Since ui-router
                // swaps views without firing any of those, the gray background is left
                // sized for whatever view was active on the last recalculation and
                // doesn't grow/shrink to cover the viewport on subsequent states (most
                // visible on short views like the welcome/home page). Re-trigger the
                // same recalculation on every state change, once the new view has
                // rendered.
                scope.$on('$stateChangeSuccess', function () {
                    $timeout(function () {
                        $(window).trigger('resize');
                    });
                });

                // Menus opened via metisMenu are managed outside Angular's digest cycle,
                // so they don't auto-close on navigation; close them explicitly when the
                // selected congress changes (e.g. Administration, Report menus).
                scope.$on('pcsApp.congressSelectionChanged', function () {
                    element.find('li.active').removeClass('active');
                    element.find('ul.nav-second-level.in').removeClass('in').height('');
                });

                // Enable initial fixed sidebar
                //var sidebar = element.parent();
                //sidebar.slimScroll({
                //    height: '100%',
                //    railOpacity: 0.9,
                //});
            }
        };
    }
})();
