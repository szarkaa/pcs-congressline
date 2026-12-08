(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('SelectableValuesBatchUploadDialogController', SelectableValuesBatchUploadDialogController);

    SelectableValuesBatchUploadDialogController.$inject = ['$uibModalInstance', 'onlineRegConfig', 'fieldPrefix'];

    function SelectableValuesBatchUploadDialogController ($uibModalInstance, onlineRegConfig, fieldPrefix) {
        var vm = this;

        vm.language = null;
        vm.values = '';
        vm.clear = clear;
        vm.confirm = confirm;

        function clear () {
            $uibModalInstance.dismiss('cancel');
        }

        function confirm () {
            var targetValues = onlineRegConfig[fieldPrefix + vm.language + 'Values'];
            var parsedValues = parseValues(vm.values);
            for (var i = 0; i < parsedValues.length; i++) {
                targetValues.push(parsedValues[i]);
            }
            $uibModalInstance.close();
        }

        // Splits on commas, unless the comma (or any other character) is escaped with a backslash.
        function parseValues (input) {
            var result = [];
            var current = '';
            for (var i = 0; i < input.length; i++) {
                var ch = input.charAt(i);
                if (ch === '\\' && i + 1 < input.length) {
                    current += input.charAt(i + 1);
                    i++;
                } else if (ch === ',') {
                    result.push(current.trim());
                    current = '';
                } else {
                    current += ch;
                }
            }
            result.push(current.trim());

            return result.filter(function (value) {
                return value.length > 0;
            });
        }
    }
})();
