app.controller('AuthController', ['$scope', '$rootScope', '$location', '$timeout', 'ApiService', 'SMART_KRISHI_NATIVE_APP',
function($scope, $rootScope, $location, $timeout, ApiService, isNativeApp) {
    $scope.portal = $location.path() === '/admin/login' ? 'ADMIN' : 'FARMER';
    $scope.loginForm = { identifier: '', password: '' };
    $scope.regForm = { fullName: '', email: '', phone: '', village: '', district: '', state: '', password: '' };
    $scope.language = 'English';
    $scope.t = function(key) {
        var copy = {
            English: {farmerTitle:'Farmer sign in',adminTitle:'Administrator sign in',email:'Email address',employee:'Official email address',password:'Password',remember:'Remember this device',newFarmer:'Create an account'},
            Hindi: {farmerTitle:'किसान लॉगिन',adminTitle:'प्रशासक लॉगिन',email:'ईमेल पता',employee:'आधिकारिक ईमेल पता',password:'पासवर्ड',remember:'इस डिवाइस को याद रखें',newFarmer:'किसान खाता बनाएँ'},
            Kannada: {farmerTitle:'ರೈತ ಲಾಗಿನ್',adminTitle:'ನಿರ್ವಾಹಕ ಲಾಗಿನ್',email:'ಇಮೇಲ್ ವಿಳಾಸ',employee:'ಅಧಿಕೃತ ಇಮೇಲ್ ವಿಳಾಸ',password:'ಪಾಸ್‌ವರ್ಡ್',remember:'ಈ ಸಾಧನವನ್ನು ನೆನಪಿಡಿ',newFarmer:'ರೈತ ಖಾತೆ ರಚಿಸಿ'}
        };
        return (copy[$scope.language] || copy.English)[key] || copy.English[key] || key;
    };
    $scope.error = '';
    $scope.success = '';
    $scope.loading = false;

    function finishLogin(res) {
        var storage = isNativeApp || ($scope.portal === 'FARMER' && $scope.rememberMe) ? localStorage : sessionStorage;
        var otherStorage = storage === localStorage ? sessionStorage : localStorage;
        storage.setItem('sk_token', res.data.token);
        storage.setItem('sk_user', JSON.stringify(res.data.user));
        otherStorage.removeItem('sk_token');
        otherStorage.removeItem('sk_user');
        $rootScope.currentUser = res.data.user;
        if (!isNativeApp) {
            $location.path(res.data.user.role === 'FARMER' ? '/farmer/dashboard' : '/admin/dashboard');
            return;
        }

        var nextPath = res.data.user.role === 'FARMER' ? '/farmer/dashboard' : '/admin/dashboard';
        if (res.data.user.role !== 'FARMER') {
            $rootScope.appPinUnlocked = true;
            $location.path(nextPath);
            return;
        }
        localStorage.setItem('sk_app_email', res.data.user.email || $scope.loginForm.identifier || $scope.regForm.email || '');
        $rootScope.appPinUnlocked = false;
        ApiService.get('/auth/app-pin/status').then(function(status) {
            if (!status.data.pinLoginEnabled) {
                $rootScope.appPinUnlocked = true;
                $location.path(nextPath);
            } else if (!status.data.hasPin) {
                $location.path('/app-pin-setup');
            } else {
                // A password sign-in is the recovery path when a farmer forgets their PIN.
                $rootScope.appPinUnlocked = true;
                $location.path(nextPath);
            }
        }, function() {
            $rootScope.appPinUnlocked = true;
            $location.path(nextPath);
        });
    }

    $scope.passwordLogin = function() {
        $scope.error = '';
        $scope.success = '';
        $scope.loading = true;
        ApiService.post('/auth/login', {
            portal: $scope.portal,
            identifier: $scope.loginForm.identifier,
            password: $scope.loginForm.password
        }).then(finishLogin, function(err) {
            $scope.error = (err.data && err.data.error) ? err.data.error : 'Could not sign in with those details.';
        }).finally(function() { $scope.loading = false; });
    };

    $scope.register = function() {
        $scope.error = '';
        $scope.success = '';
        $scope.loading = true;
        ApiService.post('/auth/register', $scope.regForm).then(function(res) {
            if (isNativeApp) {
                $scope.success = 'Account created. Signing you in…';
                ApiService.post('/auth/login', {
                    portal: 'FARMER', identifier: $scope.regForm.email, password: $scope.regForm.password
                }).then(finishLogin, function(err) {
                    $scope.error = (err.data && err.data.error) ? err.data.error : 'Account created. Sign in with your email and password.';
                    $timeout(function() { $location.path('/app-entry'); }, 1200);
                });
                return;
            }
            $scope.success = res.data.message || 'Account created. Sign in with your email and password.';
            $timeout(function() { $location.path('/login'); }, 1800);
        }, function(err) {
            $scope.error = (err.data && err.data.error) ? err.data.error : 'Registration failed.';
        }).finally(function() { $scope.loading = false; });
    };
}]);
