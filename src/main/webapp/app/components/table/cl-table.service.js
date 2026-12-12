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
            createState: createState,
            createLocalState: createLocalState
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

        /**
         * Same view-model as createState, but for a list that is already fully
         * loaded in the browser (e.g. a picker dialog): search, sort and paging
         * run client-side, so no paged endpoint is needed. Call state.load()
         * again whenever the underlying rows change (e.g. once a $resource
         * array has resolved).
         *
         * config: everything createState takes except fetch, plus
         *   rows:         function returning the full row array (required)
         *   searchFields: row properties the keyword is matched against, case-insensitively,
         *                 as a substring (required)
         */
        function createLocalState (config) {
            var state = createState(angular.extend({}, config, { fetch: fetchLocal }));
            return state;

            function fieldValue (row, field) {
                return field.split('.').reduce(function (value, key) {
                    return isBlank(value) ? value : value[key];
                }, row);
            }

            function isBlank (value) {
                return value === null || angular.isUndefined(value);
            }

            // blanks always sort last; numbers numerically, everything else as natural text
            function compare (a, b) {
                if (a === b) {
                    return 0;
                }
                if (isBlank(a) || a === '') {
                    return 1;
                }
                if (isBlank(b) || b === '') {
                    return -1;
                }
                if (angular.isNumber(a) && angular.isNumber(b)) {
                    return a - b;
                }
                return String(a).localeCompare(String(b), undefined, { numeric: true, sensitivity: 'base' });
            }

            function fetchLocal (params) {
                var keyword = (params.keyword || '').trim().toLowerCase();
                var rows = (config.rows() || []).filter(function (row) {
                    return !keyword || config.searchFields.some(function (field) {
                        var value = fieldValue(row, field);
                        return !isBlank(value) && String(value).toLowerCase().indexOf(keyword) !== -1;
                    });
                });
                var direction = state.sort.direction === 'desc' ? -1 : 1;
                rows.sort(function (a, b) {
                    return direction * compare(fieldValue(a, state.sort.field), fieldValue(b, state.sort.field));
                });
                var start = params.page * params.size;
                // every row matching the keyword (all pages), e.g. for a totals row
                state.filteredRows = rows;
                state.applyResult(rows.slice(start, start + params.size), rows.length);
            }
        }
    }
})();
