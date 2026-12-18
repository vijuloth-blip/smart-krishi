app.controller('AuthController', ['$scope', '$rootScope', '$location', 'ApiService',
function($scope, $rootScope, $location, ApiService) {
    $scope.loginForm = { email: '', password: '', expectedRole: $location.path() === '/admin-login' ? 'ADMIN' : 'FARMER' };
    $scope.regForm = { fullName: '', email: '', phone: '', password: '', village: '', district: '', state: '' };
    $scope.error = '';
    $scope.loading = false;
    $scope.selectLoginRole = function(role) {
        $scope.loginForm.expectedRole = role;
        $scope.error = '';
    };

    $scope.login = function() {
        $scope.error = '';
        $scope.loading = true;
        ApiService.post('/auth/login', $scope.loginForm).then(function(res) {
            localStorage.setItem('sk_token', res.data.token);
            localStorage.setItem('sk_user', JSON.stringify(res.data.user));
            $rootScope.currentUser = res.data.user;
            if (res.data.user.role === 'ADMIN') {
                $location.path('/admin/dashboard');
            } else {
                $location.path('/farmer/dashboard');
            }
        }, function(err) {
            $scope.error = (err.data && err.data.error) ? err.data.error : 'Login failed. Check credentials.';
        }).finally(function() {
            $scope.loading = false;
        });
    };

    $scope.register = function() {
        $scope.error = '';
        $scope.loading = true;
        ApiService.post('/auth/register', $scope.regForm).then(function(res) {
            localStorage.setItem('sk_token', res.data.token);
            localStorage.setItem('sk_user', JSON.stringify(res.data.user));
            $rootScope.currentUser = res.data.user;
            $location.path('/farmer/dashboard');
        }, function(err) {
            $scope.error = (err.data && err.data.error) ? err.data.error : 'Registration failed.';
        }).finally(function() {
            $scope.loading = false;
        });
    };
}]);
