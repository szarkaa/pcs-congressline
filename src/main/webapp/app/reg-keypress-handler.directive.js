(function() {
    'use strict';

    /**
     * reg-keypress-handler: opens a registration when its QR code (REG-00042, printed on the confirmation letter and
     * the general registration report) is read with a barcode scanner, from any page of the admin app.
     *
     * A scanner works as a keyboard that types the code very fast, usually followed by Enter. To tell a scan from
     * someone typing, a key only counts when it follows the previous one within MAX_KEY_GAP_MS; a slower key starts
     * over. The code is taken on Enter, or when the keys stop for SCAN_IDLE_MS, so codes of any length work.
     *
     * Keys are read two ways at once, as typed (e.key) and by their place on a US keyboard (e.code), so a scan still
     * works when the scanner and the computer use different keyboard layouts (e.g. a US scanner on a Hungarian PC,
     * where the '-' and digit keys sit elsewhere). Caps Lock does not matter either.
     */
    angular
        .module('pcsApp')
        .directive('regKeypressHandler', RegKeypressHandler);

    RegKeypressHandler.$inject = ['$document', '$state', '$timeout', 'Principal'];

    function RegKeypressHandler($document, $state, $timeout, Principal) {
        var MAX_KEY_GAP_MS = 100;
        var SCAN_IDLE_MS = 150;
        var MAX_BUFFER = 20;
        var REG_CODE = /REG-(\d{5,})$/i;
        var US_CODES = {
            Minus: '-',
            NumpadSubtract: '-',
            KeyR: 'R',
            KeyE: 'E',
            KeyG: 'G'
        };

        return {
            restrict: 'A',
            link: linkFunc
        };

        function linkFunc($scope) {
            var typed = '';
            var byPlace = '';
            var lastKeyAt = 0;
            var idleTimer = null;

            $document.on('keydown', onKeyDown);
            $scope.$on('$destroy', function () {
                $document.off('keydown', onKeyDown);
                cancelIdleTimer();
            });

            function onKeyDown(e) {
                if (e.ctrlKey || e.metaKey || e.altKey) {
                    return;
                }
                var now = Date.now();
                if (now - lastKeyAt > MAX_KEY_GAP_MS) {
                    reset();
                }
                lastKeyAt = now;

                if (e.key === 'Enter') {
                    if (open()) {
                        // the scanner's Enter must not also submit the form or click the button that has the focus
                        e.preventDefault();
                    }
                    reset();
                    return;
                }
                // Shift, Caps Lock and other keys that type nothing; scanners send Shift before capital letters
                if (!e.key || e.key.length !== 1) {
                    return;
                }

                typed = (typed + e.key).slice(-MAX_BUFFER);
                byPlace = (byPlace + usKeyOf(e)).slice(-MAX_BUFFER);

                cancelIdleTimer();
                if (codeOf(typed) || codeOf(byPlace)) {
                    // the scanner may send no Enter: take the code once the keys stop
                    idleTimer = $timeout(function () {
                        idleTimer = null;
                        open();
                        reset();
                    }, SCAN_IDLE_MS);
                }
            }

            function open() {
                var regId = codeOf(typed) || codeOf(byPlace);
                if (!regId || !Principal.isAuthenticated()) {
                    return false;
                }
                $state.go('registration', {registrationId: regId}, {reload: true});
                return true;
            }

            function reset() {
                typed = '';
                byPlace = '';
                cancelIdleTimer();
            }

            function cancelIdleTimer() {
                if (idleTimer) {
                    $timeout.cancel(idleTimer);
                    idleTimer = null;
                }
            }
        }

        function codeOf(keys) {
            var match = REG_CODE.exec(keys);
            return match ? parseInt(match[1], 10) : null;
        }

        // the character the key would type on a US keyboard
        function usKeyOf(e) {
            var code = e.code || '';
            if (/^(Digit|Numpad)\d$/.test(code)) {
                return code.charAt(code.length - 1);
            }
            return US_CODES[code] || '?';
        }
    }

})();
