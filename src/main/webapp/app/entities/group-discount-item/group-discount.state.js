(function() {
    'use strict';

    angular
        .module('pcsApp')
        .config(stateConfig);

    stateConfig.$inject = ['$stateProvider'];

    function stateConfig($stateProvider) {
        $stateProvider.state('group-discount', {
            abstract: true,
            url: '/group-discount',
            // under 'administration' like every other item of the Administration menu - the navbar
            // keeps a folder open (and highlighted) only while the current state is inside that folder's state
            parent: 'administration',
            resolve: {
                groupDiscountItemFilter: ['GroupDiscountItemFilter', function (GroupDiscountItemFilter) {
                    return GroupDiscountItemFilter.getGroupDiscountItemFilter();
                }]
            }
        });
    }
})();
