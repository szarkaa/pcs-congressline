(function() {
    'use strict';

    angular
        .module('pcsApp')
        .config(stateConfig);

    stateConfig.$inject = ['$stateProvider'];

    function stateConfig($stateProvider) {
        $stateProvider
            .state('regfee-details-by-participant', {
                parent: 'report',
                url: '/regfee-details-by-participant',
                data: {
                    authorities: ['ROLE_ADVANCED_USER','ROLE_ADMIN'],
                    pageTitle: 'pcsApp.regFeeDetailsByParticipant.home.title'
                },
                views: {
                    'content@base': {
                        templateUrl: 'app/entities/regfee-details-by-participant/regfee-details-by-participants.html',
                        controller: 'RegFeeDetailsByParticipantController',
                        controllerAs: 'vm'
                    }
                },
                resolve: {
                    reportFilter: ['RegFeeDetailsByParticipantFilter', function (RegFeeDetailsByParticipantFilter) {
                        return RegFeeDetailsByParticipantFilter.getFilter();
                    }],
                    translatePartialLoader: ['$translate', '$translatePartialLoader', function ($translate, $translatePartialLoader) {
                        $translatePartialLoader.addPart('regFeeDetailsByParticipant');
                        $translatePartialLoader.addPart('global');
                        return $translate.refresh();
                    }]
                }
            })
            .state('regfee-details-by-participant.selection', {
                parent: 'regfee-details-by-participant',
                url: '/select',
                data: {
                    authorities: ['ROLE_ADVANCED_USER','ROLE_ADMIN']
                },
                onEnter: ['$uibModal', 'reportFilter', function ($uibModal, reportFilter) {
                    $uibModal.open({
                        templateUrl: 'app/entities/regfee-details-by-participant/regfee-details-by-participant-selection-dialog.html',
                        controller: 'RegFeeDetailsByParticipantSelectionDialogController',
                        controllerAs: 'vm',
                        backdrop: 'static',
                        size: 'md',
                        resolve: {
                            reportFilter: function () {
                                return reportFilter;
                            }
                        }
                    });
                }]
            });
    }


})();
