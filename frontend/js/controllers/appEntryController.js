app.controller('AppEntryController', ['$scope', '$rootScope', '$location', 'ApiService',
function($scope, $rootScope, $location, ApiService) {
    $scope.email = localStorage.getItem('sk_app_email') || (($rootScope.currentUser && $rootScope.currentUser.email) || '');
    $scope.password = '';
    $scope.loading = false;
    $scope.error = '';

    function goToPortal(user) {
        $location.path(user && user.role !== 'FARMER' ? '/admin/dashboard' : '/farmer/dashboard');
    }

    if ((localStorage.getItem('sk_token') || sessionStorage.getItem('sk_token')) && $rootScope.currentUser) {
        goToPortal($rootScope.currentUser);
        return;
    }

    $scope.passwordLogin = function() {
        $scope.error = '';
        $scope.loading = true;
        ApiService.post('/auth/login', { portal: 'FARMER', identifier: $scope.email, password: $scope.password })
            .then(function(res) {
                localStorage.setItem('sk_token', res.data.token);
                localStorage.setItem('sk_user', JSON.stringify(res.data.user));
                localStorage.setItem('sk_app_email', res.data.user.email || $scope.email);
                sessionStorage.removeItem('sk_token');
                sessionStorage.removeItem('sk_user');
                $rootScope.currentUser = res.data.user;
                goToPortal(res.data.user);
            }, function(err) {
                $scope.error = (err.data && err.data.error) || 'Could not sign in with that email and password.';
            }).finally(function() { $scope.loading = false; });
    };
}]);
