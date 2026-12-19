app.controller('FuturePlannerController', ['$scope', 'ApiService', function($scope, ApiService) {
    var today = new Date();
    $scope.goals = [];
    $scope.farms = [];
    $scope.error = '';
    $scope.message = '';
    $scope.goalForm = { cropCategory: 'Cereal', targetSeason: 'KHARIF', targetYear: today.getFullYear(),
        seedBudgetInr: 0, fertilizerBudgetInr: 0, laborBudgetInr: 0, irrigationBudgetInr: 0 };
    $scope.storageForm = {};

    function fail(err) {
        $scope.error = err && err.data && err.data.error ? err.data.error : 'Could not complete that action. Please try again.';
        $scope.message = '';
    }
    function load() {
        ApiService.get('/farmer/future-plans').then(function(res) { $scope.goals = res.data || []; }, fail);
        ApiService.get('/farms').then(function(res) { $scope.farms = res.data || []; });
    }
    load();

    $scope.saveGoal = function() {
        $scope.error = ''; $scope.message = '';
        var form = angular.copy($scope.goalForm);
        var editing = !!form.id;
        var request = editing ? ApiService.put('/farmer/future-plans/' + form.id, form) : ApiService.post('/farmer/future-plans', form);
        request.then(function() {
            $scope.goalForm = { cropCategory: 'Cereal', targetSeason: 'KHARIF', targetYear: today.getFullYear(),
                seedBudgetInr: 0, fertilizerBudgetInr: 0, laborBudgetInr: 0, irrigationBudgetInr: 0 };
            $scope.message = editing ? 'Future plan updated.' : 'Future plan saved.';
            load();
        }, fail);
    };

    $scope.editGoal = function(goal) {
        if (goal.status !== 'PLANNED') return;
        $scope.goalForm = angular.copy(goal);
        $scope.error = ''; $scope.message = '';
        document.querySelector('.future-plan-form')?.scrollIntoView({ behavior: 'smooth', block: 'start' });
    };

    $scope.cancelEdit = function() {
        $scope.goalForm = { cropCategory: 'Cereal', targetSeason: 'KHARIF', targetYear: today.getFullYear(),
            seedBudgetInr: 0, fertilizerBudgetInr: 0, laborBudgetInr: 0, irrigationBudgetInr: 0 };
    };

    $scope.withdrawGoal = function(goal) {
        if (goal.status !== 'PLANNED') return;
        ApiService.delete('/farmer/future-plans/' + goal.id).then(function() {
            $scope.message = 'Plan withdrawn.'; load();
        }, fail);
    };

    $scope.openStorageRequest = function(goal) {
        $scope.storageGoal = goal;
        $scope.storageForm = { facilityName: '', quantityQtl: '', storageStart: '', storageEnd: '' };
        $scope.error = ''; $scope.message = '';
        var modal = document.getElementById('storageRequestModal');
        if (modal && window.bootstrap) window.bootstrap.Modal.getOrCreateInstance(modal).show();
    };

    $scope.submitStorageRequest = function() {
        if (!$scope.storageGoal) return;
        var payload = angular.copy($scope.storageForm);
        ['storageStart', 'storageEnd'].forEach(function(key) {
            var value = payload[key];
            if (value instanceof Date && !isNaN(value.getTime())) {
                payload[key] = value.getFullYear() + '-' + String(value.getMonth() + 1).padStart(2, '0') + '-' + String(value.getDate()).padStart(2, '0');
            }
        });
        ApiService.post('/farmer/future-plans/' + $scope.storageGoal.id + '/storage-requests', payload)
            .then(function() {
                var modal = document.getElementById('storageRequestModal');
                if (modal && window.bootstrap) window.bootstrap.Modal.getOrCreateInstance(modal).hide();
                $scope.message = 'Storage request submitted for local staff confirmation.'; load();
            }, fail);
    };

    $scope.totalBudget = function(goal) {
        return Number(goal.seedBudgetInr || 0) + Number(goal.fertilizerBudgetInr || 0)
            + Number(goal.laborBudgetInr || 0) + Number(goal.irrigationBudgetInr || 0);
    };
}]);
