(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('BackendOnlineRegController', BackendOnlineRegController);

    BackendOnlineRegController.$inject = ['$http', '$window', 'BackendOnlineReg', 'CongressSelector', 'onlineRegFilter', 'ClTable'];

    function BackendOnlineRegController ($http, $window, BackendOnlineReg, CongressSelector, onlineRegFilter, ClTable) {
        var vm = this;
        var congressId = CongressSelector.getSelectedCongress().id;

        // selectedOnlineRegIds is an id -> true map kept by the state's resolve, so the selection
        // survives paging/sorting/searching and is shared with the accept-all / delete-all dialogs
        vm.onlineRegFilter = onlineRegFilter;
        vm.selectingAll = false;

        vm.selectedCount = selectedCount;
        vm.isAnyOnlineRegIdSelected = isAnyOnlineRegIdSelected;
        vm.isPageSelected = isPageSelected;
        vm.togglePageSelection = togglePageSelection;
        vm.selectAllMatching = selectAllMatching;
        vm.clearSelection = clearSelection;

        vm.downloadAllSelected = downloadAllSelected;
        vm.downloadAllAttachmentsSelected = downloadAllAttachmentsSelected;
        vm.downloadPdf = downloadPdf;
        vm.downloadAttachment = downloadAttachment;

        vm.table = ClTable.createState({
            key: 'backend-online-reg',
            defaultSortField: 'dateOfApp',
            defaultSortDir: 'desc',
            fetch: fetchPage
        });

        vm.table.load();

        function fetchPage (params) {
            BackendOnlineReg.queryPage({
                congressId: congressId,
                page: params.page,
                size: params.size,
                sort: params.sort,
                keyword: params.keyword
            }, function (result, headers) {
                vm.table.applyResult(result, Number(headers('X-Total-Count')));
            });
        }

        function selectedIds () {
            var ids = [];
            var selected = vm.onlineRegFilter.selectedOnlineRegIds;
            for (var prop in selected) {
                if (selected.hasOwnProperty(prop) && selected[prop]) {
                    ids.push(parseInt(prop, 10));
                }
            }
            return ids;
        }

        function selectedCount () {
            return selectedIds().length;
        }

        function isAnyOnlineRegIdSelected () {
            return selectedCount() > 0;
        }

        function isPageSelected () {
            var rows = vm.table.pageRows;
            if (!rows.length) {
                return false;
            }
            for (var i = 0; i < rows.length; i++) {
                if (!vm.onlineRegFilter.selectedOnlineRegIds[rows[i].id.toString()]) {
                    return false;
                }
            }
            return true;
        }

        // the header checkbox works on the visible page; "select all matching" below extends it to every page
        function togglePageSelection () {
            var select = !isPageSelected();
            angular.forEach(vm.table.pageRows, function (row) {
                if (select) {
                    vm.onlineRegFilter.selectedOnlineRegIds[row.id.toString()] = true;
                } else {
                    delete vm.onlineRegFilter.selectedOnlineRegIds[row.id.toString()];
                }
            });
        }

        function selectAllMatching () {
            vm.selectingAll = true;
            BackendOnlineReg.queryIds({congressId: congressId, keyword: vm.table.keyword}, function (ids) {
                angular.forEach(ids, function (id) {
                    vm.onlineRegFilter.selectedOnlineRegIds[id.toString()] = true;
                });
                vm.selectingAll = false;
            }, function () {
                vm.selectingAll = false;
            });
        }

        function clearSelection () {
            vm.onlineRegFilter.selectedOnlineRegIds = {};
        }

        function createOnlineRegVM () {
            return {onlineRegIdList: selectedIds()};
        }

        function filenameFrom (response, fallback) {
            var contentDisposition = response.headers('Content-Disposition');
            return contentDisposition && contentDisposition.indexOf('filename=') !== -1
                ? contentDisposition.split('filename=')[1].trim() : fallback;
        }

        function downloadBlob (blob, filename) {
            var url = ($window.URL || $window.webkitURL).createObjectURL(blob);
            var link = $window.document.createElement('a');
            link.href = url;
            link.download = filename;
            $window.document.body.appendChild(link);
            link.click();
            $window.document.body.removeChild(link);
        }

        function downloadPdf (id) {
            $http.get('/api/registration/online/' + id + '/pdf', {responseType: 'arraybuffer'})
                .then(function (response) {
                    downloadBlob(new Blob([response.data], {type: 'application/pdf'}), filenameFrom(response, 'online-reg-' + id + '.pdf'));
                });
        }

        function downloadAttachment (id) {
            $window.open('/api/backend-online-regs/' + id + '/download', '_blank');
        }

        function downloadAllSelected () {
            $http.post('api/backend-online-regs/pdf/all', createOnlineRegVM(), {responseType: 'arraybuffer'})
                .then(function (response) {
                    downloadBlob(new Blob([response.data], {type: 'application/pdf'}), filenameFrom(response, 'all-online-reg.pdf'));
                });
        }

        function downloadAllAttachmentsSelected () {
            $http.post('api/backend-online-regs/attachments/all', createOnlineRegVM(), {responseType: 'arraybuffer'})
                .then(function (response) {
                    downloadBlob(new Blob([response.data], {type: 'application/zip'}), filenameFrom(response, 'online-attachments.zip'));
                });
        }
    }
})();
