app.controller('AdminSecurityController', ['$scope', 'ApiService', function($scope, ApiService) {
    $scope.loading = true;
    $scope.saving = false;
    $scope.error = '';
    $scope.success = '';
    $scope.security = { pinLoginEnabled: true };

    ApiService.get('/admin/security/app-pin').then(function(res) {
        $scope.security = res.data;
    }, function(err) {
        $scope.error = (err.data && err.data.error) || 'Could not load security settings.';
    }).finally(function() { $scope.loading = false; });

    $scope.save = function() {
        $scope.error = '';
        $scope.success = '';
        $scope.saving = true;
        ApiService.patch('/admin/security/app-pin', { pinLoginEnabled: !!$scope.security.pinLoginEnabled }).then(function(res) {
            $scope.security = res.data;
            $scope.success = res.data.message || 'Security settings saved.';
        }, function(err) {
            $scope.error = (err.data && err.data.error) || 'Could not save security settings.';
        }).finally(function() { $scope.saving = false; });
    };
}]);
