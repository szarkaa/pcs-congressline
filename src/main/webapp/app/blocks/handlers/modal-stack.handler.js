(function() {
    'use strict';

    angular
        .module('pcsApp')
        .factory('modalStackHandler', modalStackHandler);

    modalStackHandler.$inject = ['$document'];

    function modalStackHandler($document) {
        return {
            initialize: initialize
        };

        function initialize() {
            // Summernote's own dialogs (e.g. the "Add link" popup) are plain jQuery/Bootstrap
            // modals, separate from ui-bootstrap's $uibModal stack. When such a nested dialog is
            // closed, Bootstrap's modal.js unconditionally strips the 'modal-open' class from
            // <body> (see Modal.prototype.hideModal), even while a ui-bootstrap modal (e.g. the
            // online registration config dialog, which embeds a summernote editor) is still open.
            // Since '.modal-open .modal { overflow-y: auto; }' is the only rule that lets a modal
            // scroll, losing that class makes the still-open parent modal unscrollable and its
            // footer buttons unreachable. Restore the class whenever another modal is still open.
            $document.on('hidden.bs.modal', function () {
                if ($document.find('.modal.in').length) {
                    $document.find('body').addClass('modal-open');
                }
            });
        }
    }
})();
