(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('OnlineRegCustomQuestionController', OnlineRegCustomQuestionController);

    OnlineRegCustomQuestionController.$inject = ['Congress', 'congress', 'ClTable'];

    function OnlineRegCustomQuestionController (Congress, congress, ClTable) {
        var vm = this;

        vm.congress = congress;

        vm.table = ClTable.createState({
            key: 'online-reg-custom-question',
            defaultSortField: 'questionOrder',
            defaultSortDir: 'asc',
            fetch: fetchPage
        });

        vm.table.load();

        function fetchPage (params) {
            Congress.queryOnlineRegCustomQuestionsPage(angular.extend({id: congress.id}, params), function (result, headers) {
                vm.table.applyResult(result, Number(headers('X-Total-Count')));
            });
        }
    }
})();
