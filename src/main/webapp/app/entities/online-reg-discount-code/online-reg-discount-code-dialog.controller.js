(function() {
    'use strict';

    angular
        .module('pcsApp')
        .controller('OnlineRegDiscountCodeDialogController', OnlineRegDiscountCodeDialogController);

    OnlineRegDiscountCodeDialogController.$inject = ['$timeout', '$scope', '$uibModalInstance', 'entity', 'OnlineRegDiscountCode'];

    function OnlineRegDiscountCodeDialogController ($timeout, $scope, $uibModalInstance, entity, OnlineRegDiscountCode) {
        var vm = this;

        vm.discountCode = {
            id: entity.id,
            code: entity.code,
            discountPercentage: entity.discountPercentage,
            discountAmount: entity.discountAmount,
            discountType: entity.discountType,
            congressId: entity.congressId
        };
        vm.clear = clear;
        vm.save = save;
        vm.onDiscountTypeChanged = onDiscountTypeChanged;
        vm.hasPercentage = hasPercentage;
        vm.hasAmount = hasAmount;

        $timeout(function (){
            angular.element('.form-group:eq(0)>input').focus();
        });

        function clear () {
            $uibModalInstance.dismiss('cancel');
        }

        function save () {
            vm.isSaving = true;
            vm.errorMessage = null;
            if (vm.discountCode.id !== null) {
                OnlineRegDiscountCode.update(vm.discountCode, onSaveSuccess, onSaveError);
            } else {
                OnlineRegDiscountCode.save(vm.discountCode, onSaveSuccess, onSaveError);
            }
        }

        function onSaveSuccess (result) {
            $scope.$emit('pcsApp:onlineRegDiscountCodeUpdate', result);
            $uibModalInstance.close(result);
            //vm.isSaving = false;
        }

        function onSaveError (httpResponse) {
            vm.isSaving = false;
            var errorKey = httpResponse && httpResponse.headers && httpResponse.headers('X-pcsApp-error');
            vm.errorMessage = errorKey || 'error.internalServerError';
        }

        function onDiscountTypeChanged() {
            if (vm.discountCode.discountType === '') {
                vm.discountCode.discountType = null;
            }
        }

        function hasPercentage() {
            return vm.discountCode.discountPercentage !== null && angular.isDefined(vm.discountCode.discountPercentage) && vm.discountCode.discountPercentage !== '';
        }

        function hasAmount() {
            return vm.discountCode.discountAmount !== null && angular.isDefined(vm.discountCode.discountAmount) && vm.discountCode.discountAmount !== '';
        }

    }
})();
