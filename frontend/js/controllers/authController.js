app.controller('AuthController', ['$scope', '$rootScope', '$location', '$timeout', 'ApiService', 'SMART_KRISHI_NATIVE_APP', 'INDIAN_LANGUAGES',
function($scope, $rootScope, $location, $timeout, ApiService, isNativeApp, languages) {
    $scope.portal = $location.path() === '/admin/login' ? 'ADMIN' : 'FARMER';
    $scope.loginForm = { identifier: '', password: '' };
    var storedLanguage = localStorage.getItem('sk_language');
    var savedLanguage = storedLanguage || 'English';
    var hasExplicitLanguage = !!storedLanguage;
    $scope.languageOptions = languages;
    $scope.language = languages.some(function(language) { return language.name === savedLanguage; }) ? savedLanguage : 'English';
    $scope.regForm = { fullName: '', email: '', phone: '', village: '', taluk: '', district: '', state: '', totalAcreage: null, farmerId: '', preferredLanguage: $scope.language, password: '' };
    $scope.t = function(key) {
        var labels = {
            farmerTitle: 'Farmer sign in', adminTitle: 'Administrator sign in', email: 'Email address',
            employee: 'Official email address', password: 'Password', remember: 'Remember this device',
            newFarmer: 'Create an account'
        };
        return labels[key] || key;
    };
    $scope.setLanguage = function() {
        if (!languages.some(function(language) { return language.name === $scope.language; })) $scope.language = 'English';
        hasExplicitLanguage = true;
        $scope.regForm.preferredLanguage = $scope.language;
        localStorage.setItem('sk_language', $scope.language);
        var selected = languages.find(function(language) { return language.name === $scope.language; }) || languages[0];
        document.documentElement.lang = selected.code;
        document.documentElement.dir = ['ur', 'ks', 'sd'].indexOf(selected.code) !== -1 ? 'rtl' : 'ltr';
        $rootScope.$broadcast('sk-language-changed', selected);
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
        var selectedLanguage = hasExplicitLanguage ? $scope.language : (res.data.user.preferredLanguage || 'English');
        $scope.language = selectedLanguage;
        localStorage.setItem('sk_language', selectedLanguage);
        res.data.user.preferredLanguage = selectedLanguage;
        storage.setItem('sk_user', JSON.stringify(res.data.user));
        ApiService.patch('/auth/language', { language: selectedLanguage }).catch(angular.noop);
        var languageOption = languages.find(function(language) { return language.name === selectedLanguage; }) || languages[0];
        document.documentElement.lang = languageOption.code;
        document.documentElement.dir = ['ur', 'ks', 'sd'].indexOf(languageOption.code) !== -1 ? 'rtl' : 'ltr';
        $rootScope.$broadcast('sk-language-changed', languageOption);
        if (!isNativeApp) {
            $location.path(res.data.user.role === 'FARMER' ? '/farmer/dashboard' : '/admin/dashboard');
            return;
        }

        var nextPath = res.data.user.role === 'FARMER' ? '/farmer/dashboard' : '/admin/dashboard';
        if (res.data.user.role === 'FARMER') {
            localStorage.setItem('sk_app_email', res.data.user.email || $scope.loginForm.identifier || $scope.regForm.email || '');
        }
        $location.path(nextPath);
    }

    $scope.passwordLogin = function() {
        $scope.error = '';
        $scope.success = '';
        $scope.loading = true;
        ApiService.post('/auth/login', {
            portal: $scope.portal,
            identifier: $scope.loginForm.identifier,
            password: $scope.loginForm.password,
            rememberDevice: (isNativeApp || $scope.rememberMe === true) ? 'true' : 'false'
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
                    portal: 'FARMER', identifier: $scope.regForm.email, password: $scope.regForm.password,
                    rememberDevice: 'true'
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
