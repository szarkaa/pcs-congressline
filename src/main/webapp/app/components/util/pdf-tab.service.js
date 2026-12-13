(function() {
    'use strict';

    angular
        .module('pcsApp')
        .factory('PdfTab', PdfTab);

    PdfTab.$inject = ['$window'];

    /**
     * Shows a PDF that is produced by a request (print / send-and-print of a
     * confirmation or an invoice, online registration PDFs) in a new browser tab
     * instead of downloading it.
     *
     * Browsers only allow a new tab while handling the user's click; a window.open()
     * made when the (possibly slow, e.g. e-mail sending) request returns is often
     * blocked. So the tab is opened empty right away, in the click handler, and is
     * pointed at the PDF once it is ready:
     *
     *   var tab = PdfTab.open();                  // synchronously, in the click handler
     *   Invoice.save(data, function (result) {
     *       tab.showUrl('/api/invoices/' + result.id + '/pdf');   // GET, served inline
     *   }, function () {
     *       tab.close();                          // nothing to show
     *   });
     *
     *   $http.post(url, data, {responseType: 'arraybuffer'}).then(function (response) {
     *       tab.showPdfResponse(response, 'confirmation.pdf');    // PDF bytes of a POST
     *   }, tab.close);
     *
     * PDF bytes are shown in a small page of the tab's own, titled with the file name
     * the server sent (Content-Disposition) and filled by the PDF. Pointing the tab
     * straight at a blob: URL would leave its title to the browser's PDF viewer, which
     * can fall back to the blob's generated id.
     *
     * If the browser blocked even the immediate tab, the show* methods fall back to a
     * plain window.open().
     */
    function PdfTab ($window) {
        return {
            open: open,
            filenameFrom: filenameFrom
        };

        function open () {
            var tab = $window.open('', '_blank');

            return {
                showUrl: showUrl,
                showBlob: showBlob,
                showPdfResponse: showPdfResponse,
                close: close
            };

            function isOpen () {
                return tab && !tab.closed;
            }

            function showUrl (url) {
                if (isOpen()) {
                    tab.location.href = url;
                } else {
                    $window.open(url, '_blank');
                }
            }

            function showPdfResponse (response, fallbackName) {
                showBlob(new Blob([response.data], {type: 'application/pdf'}), filenameFrom(response, fallbackName));
            }

            function showBlob (blob, title) {
                if (!isOpen()) {
                    $window.open(objectUrl($window, blob), '_blank');
                    return;
                }
                // the URL belongs to the PDF tab itself, so it keeps working even if the app tab is reloaded or closed
                var url = objectUrl(tab, blob);
                // built with DOM calls on the tab's blank page (not document.write, which would give the tab
                // the app's address, so reloading it would load the app instead of an empty page)
                var doc = tab.document;
                doc.title = title || 'PDF';
                var style = doc.createElement('style');
                style.textContent = 'html,body{margin:0;height:100%;overflow:hidden;background:#525659}' +
                    'iframe{display:block;width:100%;height:100%;border:0}';
                doc.head.appendChild(style);
                var frame = doc.createElement('iframe');
                frame.title = doc.title;
                frame.src = url;
                doc.body.appendChild(frame);
            }

            function close () {
                if (isOpen()) {
                    tab.close();
                }
            }
        }

        function objectUrl (win, blob) {
            var urlApi = win.URL || win.webkitURL;
            try {
                return urlApi.createObjectURL(blob);
            } catch (e) {
                // a browser that refuses a Blob made in another window: use this window's URL instead
                return ($window.URL || $window.webkitURL).createObjectURL(blob);
            }
        }

        /** File name from a response's Content-Disposition header (filename= or filename*=), or the fallback. */
        function filenameFrom (response, fallback) {
            var header = response && response.headers && response.headers('Content-Disposition');
            var match = header && /filename\*?=(?:UTF-8'')?\s*"?([^";]+)"?/i.exec(header);
            if (!match) {
                return fallback;
            }
            try {
                return decodeURIComponent(match[1].trim());
            } catch (e) {
                return match[1].trim();
            }
        }
    }
})();
