(function () {
    'use strict';

    /**
     * cl-pubreg-theme="<color code>"
     *
     * Themes the public online registration pages (form, error, payment result) with the
     * congress' own color from the online reg config (free text: "#1f6fb2", "1f6fb2", "rgb(...)", "navy").
     *
     * These pages are used by registrants worldwide on all kinds of (old) browsers, so the
     * theme deliberately avoids CSS custom properties, color-mix() and 8-digit hex colors:
     * the palette is computed here and written as a plain <style> element with hex/rgba
     * values, scoped to .cl-pubreg. The value is parsed and re-serialized, never copied
     * into the CSS as-is. Without a usable color the Congressline orange is used.
     */
    angular
        .module('pcsApp')
        .directive('clPubregTheme', clPubregTheme);

    clPubregTheme.$inject = ['$document', '$window'];

    var DEFAULT_COLOR = '#ED972D';
    var WHITE = [255, 255, 255];
    var BLACK = [0, 0, 0];
    var DARK_TEXT = [43, 43, 43];

    function clPubregTheme($document, $window) {
        return {
            restrict: 'A',
            link: function (scope, element, attrs) {
                var doc = $document[0];
                var styleEl = doc.createElement('style');
                styleEl.setAttribute('type', 'text/css');
                doc.getElementsByTagName('head')[0].appendChild(styleEl);

                scope.$watch(attrs.clPubregTheme, function (colorCode) {
                    var rgb = parseColor(colorCode, doc, $window) || parseColor(DEFAULT_COLOR, doc, $window);
                    setStyleText(styleEl, buildCss(buildPalette(rgb)));
                });

                scope.$on('$destroy', function () {
                    if (styleEl.parentNode) {
                        styleEl.parentNode.removeChild(styleEl);
                    }
                });
            }
        };
    }

    function setStyleText(styleEl, css) {
        if (styleEl.styleSheet) { // IE <= 10
            styleEl.styleSheet.cssText = css;
        } else {
            while (styleEl.firstChild) {
                styleEl.removeChild(styleEl.firstChild);
            }
            styleEl.appendChild(styleEl.ownerDocument.createTextNode(css));
        }
    }

    // ---- color parsing -------------------------------------------------------------

    function parseColor(value, doc, $window) {
        if (!value || !angular.isString(value)) {
            return null;
        }
        var text = value.replace(/^\s+|\s+$/g, '');
        if (/^[0-9a-f]{3}$|^[0-9a-f]{6}$/i.test(text)) {
            text = '#' + text;
        }
        var hex = parseHex(text);
        if (hex) {
            return hex;
        }
        // named colors, rgb(), hsl(): let the browser resolve them
        return parseWithBrowser(text, doc, $window);
    }

    function parseHex(text) {
        var match = /^#([0-9a-f]{3}|[0-9a-f]{6})$/i.exec(text);
        if (!match) {
            return null;
        }
        var hex = match[1];
        if (hex.length === 3) {
            hex = hex.charAt(0) + hex.charAt(0) + hex.charAt(1) + hex.charAt(1) + hex.charAt(2) + hex.charAt(2);
        }
        return [parseInt(hex.substr(0, 2), 16), parseInt(hex.substr(2, 2), 16), parseInt(hex.substr(4, 2), 16)];
    }

    function parseWithBrowser(text, doc, $window) {
        if (!$window.getComputedStyle || !doc.body) {
            return null;
        }
        var probe = doc.createElement('span');
        probe.style.display = 'none';
        // a sentinel first: an invalid value leaves the sentinel in place
        probe.style.color = 'rgb(1, 2, 3)';
        try {
            probe.style.color = text;
        } catch (e) { // old IE throws on invalid values
            return null;
        }
        doc.body.appendChild(probe);
        var computed = $window.getComputedStyle(probe).color || '';
        doc.body.removeChild(probe);
        var match = /rgba?\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)\s*(?:,\s*([\d.]+)\s*)?\)/.exec(computed);
        if (!match || (match[1] === '1' && match[2] === '2' && match[3] === '3')) {
            return null;
        }
        if (angular.isDefined(match[4]) && parseFloat(match[4]) === 0) { // "transparent"
            return null;
        }
        return [parseInt(match[1], 10), parseInt(match[2], 10), parseInt(match[3], 10)];
    }

    // ---- palette -------------------------------------------------------------------

    function buildPalette(base) {
        var onBase = contrast(WHITE, base) >= contrast(DARK_TEXT, base) ? WHITE : DARK_TEXT;
        // the color used for text/icons on white: darkened until it is readable (WCAG AA)
        var ink = base;
        for (var i = 1; i <= 10 && contrast(ink, WHITE) < 4.5; i++) {
            ink = mix(base, BLACK, i * 0.08);
        }
        return {
            base: base,
            onBase: onBase,
            dark: mix(base, BLACK, 0.15),
            ink: ink,
            tint: mix(base, WHITE, 0.92),
            tintStrong: mix(base, WHITE, 0.84),
            tintBorder: mix(base, WHITE, 0.65)
        };
    }

    function mix(color, other, weight) {
        return [
            Math.round(color[0] + (other[0] - color[0]) * weight),
            Math.round(color[1] + (other[1] - color[1]) * weight),
            Math.round(color[2] + (other[2] - color[2]) * weight)
        ];
    }

    function luminance(color) {
        var channels = [];
        for (var i = 0; i < 3; i++) {
            var c = color[i] / 255;
            channels.push(c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4));
        }
        return 0.2126 * channels[0] + 0.7152 * channels[1] + 0.0722 * channels[2];
    }

    function contrast(a, b) {
        var la = luminance(a);
        var lb = luminance(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    function hex(color) {
        var out = '#';
        for (var i = 0; i < 3; i++) {
            var part = color[i].toString(16);
            out += part.length === 1 ? '0' + part : part;
        }
        return out;
    }

    function rgba(color, alpha) {
        return 'rgba(' + color[0] + ',' + color[1] + ',' + color[2] + ',' + alpha + ')';
    }

    // ---- css -----------------------------------------------------------------------

    function rule(selectors, declarations) {
        return selectors.join(',') + '{' + declarations.join(';') + '}\n';
    }

    function buildCss(p) {
        var base = hex(p.base);
        var onBase = hex(p.onBase);
        var dark = hex(p.dark);
        var ink = hex(p.ink);
        var tint = hex(p.tint);
        var tintStrong = hex(p.tintStrong);
        var tintBorder = hex(p.tintBorder);

        return '' +
            rule(['.cl-pubreg-hero'], ['background-color:' + base, 'color:' + onBase]) +
            rule(['.cl-pubreg .cl-pubreg-hero a', '.cl-pubreg .cl-pubreg-hero a:hover', '.cl-pubreg .cl-pubreg-hero a:focus'], ['color:' + onBase]) +
            rule(['.cl-pubreg-card__step'], ['background-color:' + base, 'color:' + onBase]) +
            rule(['.cl-pubreg-announcement'], ['border-left-color:' + base]) +
            rule(['.cl-pubreg-card__head .fa', '.cl-pubreg-subhead .fa'], ['color:' + ink]) +
            rule(['.cl-pubreg a', '.cl-pubreg .cl-pubreg-link'], ['color:' + ink]) +
            rule(['.cl-pubreg a:hover', '.cl-pubreg a:focus'], ['color:' + dark]) +

            // fields
            rule(['.cl-pubreg .form-control:focus', '.cl-pubreg select:focus', '.cl-pubreg textarea:focus',
                '.cl-pubreg .ui-select-bootstrap > .ui-select-match > .btn:focus',
                '.cl-pubreg .ui-select-bootstrap.open > .ui-select-match > .btn',
                '.cl-pubreg .ui-select-bootstrap .ui-select-search:focus'],
                ['border-color:' + base + ' !important', 'box-shadow:0 0 0 3px ' + rgba(p.base, 0.15), 'outline:0']) +
            rule(['.cl-pubreg .ui-select-bootstrap .ui-select-choices-row.active > span'],
                ['background-color:' + base, 'color:' + onBase]) +

            // awesome-bootstrap-checkbox
            rule(['.cl-pubreg .checkbox input[type="checkbox"]:checked + label::before'],
                ['background-color:' + base, 'border-color:' + base + ' !important']) +
            rule(['.cl-pubreg .checkbox input[type="checkbox"]:checked + label::after'], ['color:' + onBase]) +
            rule(['.cl-pubreg .radio input[type="radio"]:checked + label::before'], ['border-color:' + base + ' !important']) +
            rule(['.cl-pubreg .radio input[type="radio"]:checked + label::after'], ['background-color:' + base]) +
            rule(['.cl-pubreg .checkbox input[type="checkbox"]:focus + label::before',
                '.cl-pubreg .radio input[type="radio"]:focus + label::before'],
                ['outline:2px solid ' + tintBorder, 'outline-offset:1px']) +

            // buttons (scoped under .cl-pubreg to win over the '.cl-pubreg a' link color when rendered as a link)
            rule(['.cl-pubreg .cl-pubreg-btn--primary', '.cl-pubreg .cl-pubreg-btn--primary:focus'],
                ['background-color:' + base, 'border-color:' + base, 'color:' + onBase,
                    'box-shadow:0 4px 10px ' + rgba(p.base, 0.3)]) +
            rule(['.cl-pubreg .cl-pubreg-btn--primary:hover', '.cl-pubreg .cl-pubreg-btn--primary:active'],
                ['background-color:' + dark, 'border-color:' + dark, 'color:' + onBase]) +
            rule(['.cl-pubreg .cl-pubreg-btn--primary[disabled]', '.cl-pubreg .cl-pubreg-btn--primary[disabled]:hover'],
                ['background-color:' + base, 'border-color:' + base, 'box-shadow:none']) +
            rule(['.cl-pubreg-icon-btn:hover', '.cl-pubreg-icon-btn:focus'],
                ['color:' + ink, 'border-color:' + tintBorder, 'background-color:' + tint]) +

            // selectable rows, notices, totals
            rule(['.cl-pubreg-table tr.is-selected > td'], ['background-color:' + tint]) +
            rule(['.cl-pubreg-table tr.is-selected > td:first-child'], ['box-shadow:inset 3px 0 0 ' + base]) +
            rule(['.cl-pubreg-table td.is-selected'], ['background-color:' + tint]) +
            rule(['.cl-pubreg-acc'], ['background-color:' + tint, 'border-color:' + tintBorder]) +
            rule(['.cl-pubreg-notice--theme'], ['background-color:' + tint, 'border-color:' + tintBorder, 'color:' + ink]) +
            rule(['.cl-pubreg-panel'], ['border-color:' + tintBorder]) +
            rule(['.cl-pubreg-panel__head'], ['background-color:' + tint, 'color:' + ink]) +
            rule(['.cl-pubreg-choice input:checked + label'], ['border-color:' + base, 'background-color:' + tintStrong]) +
            rule(['.cl-pubreg-choice input:checked + label:before'], ['background-color:' + base, 'box-shadow:0 0 0 1.5px ' + base]) +
            rule(['.cl-pubreg-nights'], ['background-color:' + tint, 'color:' + ink]) +
            rule(['.cl-pubreg-summary__total td'], ['border-top-color:' + base]) +
            rule(['.cl-pubreg-summary__total .cl-pubreg-summary__amount'], ['color:' + ink]) +
            rule(['.cl-pubreg-result__icon'], ['background-color:' + base, 'color:' + onBase]);
    }
})();
