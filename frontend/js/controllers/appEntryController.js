app.controller('AppEntryController', ['$scope', '$rootScope', '$location', 'ApiService',
function($scope, $rootScope, $location, ApiService) {
    $scope.email = localStorage.getItem('sk_app_email') || (($rootScope.currentUser && $rootScope.currentUser.email) || '');
    $scope.pin = '';
    $scope.password = '';
    var hasCachedSession = !!(localStorage.getItem('sk_token') || sessionStorage.getItem('sk_token'))
        && !!$rootScope.currentUser;
    // Prefer password sign-in unless an existing authenticated session confirms that this farmer has a PIN.
    $scope.showPasswordLogin = !$scope.email || !hasCachedSession;
    $scope.pinLoginEnabled = true;
    $scope.loading = false;
    $scope.error = '';

    function goToPortal() {
        $location.path($rootScope.currentUser && $rootScope.currentUser.role !== 'FARMER'
            ? '/admin/dashboard' : '/farmer/dashboard');
    }

    function processExistingSession() {
        if (!$rootScope.currentUser || !localStorage.getItem('sk_token') && !sessionStorage.getItem('sk_token')) return;
        if ($rootScope.currentUser.role !== 'FARMER') {
            $rootScope.appPinUnlocked = true;
            goToPortal();
            return;
        }
        ApiService.get('/auth/app-pin/status').then(function(res) {
            $scope.pinLoginEnabled = !!res.data.pinLoginEnabled;
            if (!res.data.pinLoginEnabled) {
                $rootScope.appPinUnlocked = true;
                goToPortal();
            } else if (!res.data.hasPin) {
                $location.path('/app-pin-setup');
            } else {
                $scope.showPasswordLogin = false;
            }
        }, function() {
            // The server keeps sessions in memory; a cold server restart needs a fresh PIN/password login.
            localStorage.removeItem('sk_token');
            localStorage.removeItem('sk_user');
            sessionStorage.removeItem('sk_token');
            sessionStorage.removeItem('sk_user');
            $rootScope.currentUser = null;
            $scope.showPasswordLogin = true;
        });
    }

    ApiService.get('/public/app-security').then(function(res) {
        $scope.pinLoginEnabled = !!res.data.pinLoginEnabled;
        if (!$scope.pinLoginEnabled) $scope.showPasswordLogin = true;
        processExistingSession();
    }, function() {
        processExistingSession();
    });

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
                ApiService.get('/auth/app-pin/status').then(function(status) {
                    if (status.data.pinLoginEnabled && !status.data.hasPin) {
                        $rootScope.appPinUnlocked = false;
                        $location.path('/app-pin-setup');
                    } else {
                        $rootScope.appPinUnlocked = true;
                        goToPortal();
                    }
                }, function() {
                    $rootScope.appPinUnlocked = true;
                    goToPortal();
                });
            }, function(err) {
                $scope.error = (err.data && err.data.error) || 'Could not sign in with that email and password.';
            }).finally(function() { $scope.loading = false; });
    };

    $scope.pinLogin = function() {
        $scope.error = '';
        $scope.loading = true;
        ApiService.post('/auth/app-pin/login', { email: $scope.email, pin: $scope.pin }).then(function(res) {
            localStorage.setItem('sk_token', res.data.token);
            localStorage.setItem('sk_user', JSON.stringify(res.data.user));
            localStorage.setItem('sk_app_email', res.data.user.email || $scope.email);
            sessionStorage.removeItem('sk_token');
            sessionStorage.removeItem('sk_user');
            $rootScope.currentUser = res.data.user;
            $rootScope.appPinUnlocked = true;
            goToPortal();
        }, function(err) {
            $scope.error = (err.data && err.data.error) || 'Email or PIN is incorrect.';
        }).finally(function() { $scope.loading = false; });
    };

    $scope.togglePasswordLogin = function() {
        $scope.showPasswordLogin = !$scope.showPasswordLogin;
        $scope.error = '';
    };
}]);

app.controller('AppPinSetupController', ['$scope', '$rootScope', '$location', 'ApiService',
function($scope, $rootScope, $location, ApiService) {
    $scope.pin = '';
    $scope.confirmPin = '';
    $scope.loading = false;
    $scope.error = '';
    $scope.success = '';

    if (!$rootScope.currentUser || $rootScope.currentUser.role !== 'FARMER') {
        $location.path('/app-entry');
        return;
    }

    $scope.savePin = function() {
        $scope.error = '';
        $scope.success = '';
        if (!/^(\d{4}|\d{6})$/.test($scope.pin)) {
            $scope.error = 'Choose a 4-digit or 6-digit PIN.';
            return;
        }
        if ($scope.pin !== $scope.confirmPin) {
            $scope.error = 'The PIN entries do not match.';
            return;
        }
        $scope.loading = true;
        ApiService.post('/auth/app-pin/setup', { pin: $scope.pin }).then(function(res) {
            $scope.success = res.data.message || 'Your app PIN has been saved.';
            localStorage.setItem('sk_app_email', $rootScope.currentUser.email || '');
            $rootScope.appPinUnlocked = true;
            $location.path('/farmer/dashboard');
        }, function(err) {
            $scope.error = (err.data && err.data.error) || 'Could not save your app PIN.';
        }).finally(function() { $scope.loading = false; });
    };

    $scope.cancelPinSetup = function() {
        $rootScope.appPinUnlocked = false;
        $location.path('/app-entry');
    };
}]);
