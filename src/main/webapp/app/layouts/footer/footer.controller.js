(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('FooterController', FooterController);

    FooterController.$inject = [];

    function FooterController () {
        var vm = this;

        // the copyright year follows the calendar instead of a hard-coded one
        vm.year = new Date().getFullYear();
    }
})();
