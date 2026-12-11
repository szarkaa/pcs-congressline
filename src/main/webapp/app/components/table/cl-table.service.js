(function() {
    'use strict';

    angular
        .module('pcsApp')
        .factory('ClTable', ClTable);

    ClTable.$inject = ['$window'];

    /**
     * Reusable server-paged list view-model: single-column sort (persisted
     * across browser sessions, with a configurable default) plus a fixed page
     * size. The actual HTTP request is owned by the entity controller (via
     * config.fetch) so this stays transport-agnostic ($resource, $http,
     * whatever) — the controller just calls state.applyResult(rows, totalItems)
     * once its response arrives. See app/entities/workplace/workplace.controller.js
     * for the reference usage.
     */
    function ClTable ($window) {
        var STORAGE_PREFIX = 'pcs.table.sort.';
        var DEFAULT_PAGE_SIZE = 15;
        // In-memory only (not localStorage): a create/edit/delete dialog reloads the
        // state (new controller instance, see workplace.state.js's `reload: true`), and
        // the keyword the user had typed before opening it should survive that reload
        // and re-trigger the same search — but a brand new visit should start blank.
        var keywordByKey = {};

        return {
            createState: createState
        };

        function readStoredSort (key) {
            try {
                var raw = $window.localStorage.getItem(STORAGE_PREFIX + key);
                if (raw) {
                    var parsed = angular.fromJson(raw);
                    if (parsed && parsed.field) {
                        return parsed;
                    }
                }
            } catch (e) {
                // localStorage unavailable (private browsing, disabled cookies...) - fall back to default
            }
            return null;
        }

        function writeStoredSort (key, sort) {
            try {
                $window.localStorage.setItem(STORAGE_PREFIX + key, angular.toJson(sort));
            } catch (e) {
                // ignore - sort just won't be remembered this session
            }
        }

        /**
         * config: {
         *   key:              unique id for this table, used as the localStorage key (required)
         *   defaultSortField: field sorted on when nothing is stored yet (required)
         *   defaultSortDir:   'asc' (default) or 'desc'
         *   pageSize:         rows per page, defaults to 15
         *   fetch:            function (params) called whenever sort/keyword/page change
         *                      (and once on load()) - params = {page, size, sort, keyword};
         *                      must eventually call state.applyResult(rows, totalItems)
         * }
         */
        function createState (config) {
            var state = {
                sort: readStoredSort(config.key) || { field: config.defaultSortField, direction: config.defaultSortDir || 'asc' },
                keyword: keywordByKey[config.key] || '',
                page: 1,
                pageSize: config.pageSize || DEFAULT_PAGE_SIZE,
                pageRows: [],
                totalItems: 0,
                totalPages: 1,
                loading: false,
                setSort: setSort,
                setKeyword: setKeyword,
                setPage: setPage,
                applyResult: applyResult,
                requestParams: requestParams,
                load: load
            };

            return state;

            function setSort (field) {
                if (state.sort.field === field) {
                    state.sort.direction = state.sort.direction === 'asc' ? 'desc' : 'asc';
                } else {
                    state.sort = { field: field, direction: 'asc' };
                }
                writeStoredSort(config.key, state.sort);
                state.page = 1;
                load();
            }

            function setKeyword (value) {
                state.keyword = value;
                keywordByKey[config.key] = value;
                state.page = 1;
                load();
            }

            function setPage (page) {
                state.page = page;
                load();
            }

            function requestParams () {
                return {
                    page: state.page - 1,
                    size: state.pageSize,
                    sort: state.sort.field + ',' + state.sort.direction,
                    keyword: state.keyword
                };
            }

            function load () {
                state.loading = true;
                config.fetch(requestParams());
            }

            function applyResult (rows, totalItems) {
                state.pageRows = rows || [];
                state.totalItems = totalItems || 0;
                state.totalPages = Math.max(1, Math.ceil(state.totalItems / state.pageSize));
                state.loading = false;
            }
        }
    }
})();
