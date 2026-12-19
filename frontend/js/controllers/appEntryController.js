app.controller('AppEntryController', ['$scope', '$rootScope', '$location', 'ApiService', 'INDIAN_LANGUAGES',
function($scope, $rootScope, $location, ApiService, languages) {
    $scope.email = localStorage.getItem('sk_app_email') || (($rootScope.currentUser && $rootScope.currentUser.email) || '');
    $scope.password = '';
    $scope.loading = false;
    $scope.error = '';
    $scope.languageOptions = languages;
    $scope.language = localStorage.getItem('sk_language') || 'English';
    $scope.setLanguage = function() {
        if (!languages.some(function(language) { return language.name === $scope.language; })) $scope.language = 'English';
        localStorage.setItem('sk_language', $scope.language);
        var selected = languages.find(function(language) { return language.name === $scope.language; }) || languages[0];
        document.documentElement.lang = selected.code;
        document.documentElement.dir = ['ur', 'ks', 'sd'].indexOf(selected.code) !== -1 ? 'rtl' : 'ltr';
        $rootScope.$broadcast('sk-language-changed', selected);
    };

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
        ApiService.post('/auth/login', {
            portal: 'FARMER',
            identifier: $scope.email,
            password: $scope.password,
            rememberDevice: 'true'
        })
            .then(function(res) {
                localStorage.setItem('sk_token', res.data.token);
                localStorage.setItem('sk_user', JSON.stringify(res.data.user));
                localStorage.setItem('sk_app_email', res.data.user.email || $scope.email);
                var selectedLanguage = localStorage.getItem('sk_language') || res.data.user.preferredLanguage || 'English';
                res.data.user.preferredLanguage = selectedLanguage;
                localStorage.setItem('sk_language', selectedLanguage);
                localStorage.setItem('sk_user', JSON.stringify(res.data.user));
                ApiService.patch('/auth/language', { language: selectedLanguage }).catch(angular.noop);
                var language = languages.find(function(item) { return item.name === selectedLanguage; }) || languages[0];
                document.documentElement.lang = language.code;
                document.documentElement.dir = ['ur', 'ks', 'sd'].indexOf(language.code) !== -1 ? 'rtl' : 'ltr';
                $rootScope.$broadcast('sk-language-changed', language);
                sessionStorage.removeItem('sk_token');
                sessionStorage.removeItem('sk_user');
                $rootScope.currentUser = res.data.user;
                goToPortal(res.data.user);
            }, function(err) {
                $scope.error = (err.data && err.data.error) || 'Could not sign in with that email and password.';
            }).finally(function() { $scope.loading = false; });
    };
}]);
