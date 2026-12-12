(function() {
    'use strict';

    angular.module('pcsApp')
        .factory('RegFeeDetailsByParticipantFilter', RegFeeDetailsByParticipantFilter);

    RegFeeDetailsByParticipantFilter.$inject = ['$cookies', 'CongressSelector'];

    /**
     * Remembers the registration type chosen for the reg fee by participant report (in memory and in a cookie,
     * like the hotel reports' filters). Registration types belong to a congress, so a type remembered for
     * another congress is ignored.
     */
    function RegFeeDetailsByParticipantFilter ($cookies, CongressSelector) {
        var COOKIE = 'regfee-details-by-participant-filter';
        var filter = null;

        return {
            setFilter: setFilter,
            getFilter: getFilter
        };

        function currentCongressId() {
            var congress = CongressSelector.getSelectedCongress();
            return congress ? congress.id : null;
        }

        function setFilter(value) {
            if (value && value.regType) {
                filter = {regType: value.regType, congressId: currentCongressId()};
                $cookies.putObject(COOKIE, filter);
            } else {
                filter = null;
                $cookies.remove(COOKIE);
            }
        }

        function getFilter() {
            if (filter === null) {
                filter = $cookies.getObject(COOKIE) || null;
            }
            if (!filter || filter.congressId !== currentCongressId()) {
                filter = {regType: null, congressId: currentCongressId()};
            }
            return filter;
        }
    }
})();
