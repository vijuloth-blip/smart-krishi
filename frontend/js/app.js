var app = angular.module('smartKrishiApp', ['ngRoute']);

app.constant('API_BASE', '/api');
app.constant('INDIAN_LANGUAGES', [
    { code: 'en', name: 'English', label: 'English' },
    { code: 'as', name: 'Assamese', label: 'অসমীয়া · Assamese' },
    { code: 'bn', name: 'Bengali', label: 'বাংলা · Bengali' },
    { code: 'brx', name: 'Bodo', label: 'बड़ो · Bodo' },
    { code: 'doi', name: 'Dogri', label: 'डोगरी · Dogri' },
    { code: 'gu', name: 'Gujarati', label: 'ગુજરાતી · Gujarati' },
    { code: 'hi', name: 'Hindi', label: 'हिन्दी · Hindi' },
    { code: 'kn', name: 'Kannada', label: 'ಕನ್ನಡ · Kannada' },
    { code: 'ks', name: 'Kashmiri', label: 'कॉशुर · Kashmiri' },
    { code: 'kok', name: 'Konkani', label: 'कोंकणी · Konkani' },
    { code: 'mai', name: 'Maithili', label: 'मैथिली · Maithili' },
    { code: 'ml', name: 'Malayalam', label: 'മലയാളം · Malayalam' },
    { code: 'mni', name: 'Manipuri', label: 'মৈতৈলোন্ · Manipuri' },
    { code: 'mr', name: 'Marathi', label: 'मराठी · Marathi' },
    { code: 'ne', name: 'Nepali', label: 'नेपाली · Nepali' },
    { code: 'or', name: 'Odia', label: 'ଓଡ଼ିଆ · Odia' },
    { code: 'pa', name: 'Punjabi', label: 'ਪੰਜਾਬੀ · Punjabi' },
    { code: 'sa', name: 'Sanskrit', label: 'संस्कृतम् · Sanskrit' },
    { code: 'sat', name: 'Santali', label: 'ᱥᱟᱱᱛᱟᱲᱤ · Santali' },
    { code: 'sd', name: 'Sindhi', label: 'سنڌي · Sindhi' },
    { code: 'ta', name: 'Tamil', label: 'தமிழ் · Tamil' },
    { code: 'te', name: 'Telugu', label: 'తెలుగు · Telugu' },
    { code: 'ur', name: 'Urdu', label: 'اردو · Urdu' }
]);
var SMART_KRISHI_NATIVE_APP = new URLSearchParams(window.location.search).get('client') === 'android';
app.constant('SMART_KRISHI_NATIVE_APP', SMART_KRISHI_NATIVE_APP);

app.config(['$routeProvider', '$httpProvider', 'SMART_KRISHI_NATIVE_APP', function($routeProvider, $httpProvider, isNativeApp) {
    $routeProvider
        .when('/app-entry', { templateUrl: 'views/app-entry.html', controller: 'AppEntryController' })
        .when('/login', { templateUrl: 'views/login.html', controller: 'AuthController' })
        .when('/admin/login', { templateUrl: 'views/login.html', controller: 'AuthController' })
        .when('/register', { templateUrl: 'views/register.html', controller: 'AuthController' })
        .when('/farmer/dashboard', { templateUrl: 'views/farmer-dashboard.html', controller: 'FarmerDashboardController' })
        .when('/farmer/crops', { templateUrl: 'views/crops.html', controller: 'CropController' })
        .when('/farmer/expenses', { templateUrl: 'views/expenses.html', controller: 'ExpenseController' })
        .when('/farmer/sales', { templateUrl: 'views/sales.html', controller: 'SaleController' })
        .when('/farmer/market', { templateUrl: 'views/market-trends.html', controller: 'MarketController' })
        .when('/farmer/planner', { templateUrl: 'views/future-planner.html', controller: 'FuturePlannerController' })
        .when('/farmer/profile', { templateUrl: 'views/farms.html', controller: 'FarmController' })
        .when('/farmer/reports', { templateUrl: 'views/profit-loss.html', controller: 'ReportController' })
        .when('/admin/dashboard', { templateUrl: 'views/admin-dashboard.html', controller: 'AdminController' })
        .when('/admin/farmers', { templateUrl: 'views/admin-farmers.html', controller: 'AdminController' })
        .when('/admin/records', { templateUrl: 'views/admin-records.html', controller: 'AdminController' })
        .when('/admin/markets', { templateUrl: 'views/admin-markets.html', controller: 'AdminController' })
        .when('/admin/advisories', { templateUrl: 'views/admin-advisories.html', controller: 'AdminController' })
        .when('/admin/reports', { templateUrl: 'views/admin-reports.html', controller: 'AdminController' })
        .when('/admin/roles', { templateUrl: 'views/admin-roles.html', controller: 'AdminController' })
        .when('/admin/security', { templateUrl: 'views/admin-security.html' })
        .when('/farmer/schemes', { templateUrl: 'views/farmer-schemes.html', controller: 'FarmerDashboardController' })
        .when('/farmer/requests', { templateUrl: 'views/farmer-requests.html', controller: 'FarmerDashboardController' })
        .otherwise({ redirectTo: isNativeApp ? '/app-entry' : '/login' });

    $httpProvider.interceptors.push(['$q', '$location', function($q, $location) {
        return {
            request: function(config) {
                var token = localStorage.getItem('sk_token') || sessionStorage.getItem('sk_token');
                if (token) {
                    config.headers['X-Auth-Token'] = token;
                }
                return config;
            },
            responseError: function(rejection) {
                if (rejection.status === 401) {
                    localStorage.removeItem('sk_token');
                    localStorage.removeItem('sk_user');
                    sessionStorage.removeItem('sk_token');
                    sessionStorage.removeItem('sk_user');
                    $location.path(isNativeApp ? '/app-entry' : '/login');
                }
                return $q.reject(rejection);
            }
        };
    }]);
}]);

app.controller('MainController', ['$scope', '$rootScope', '$location', 'ApiService', 'SMART_KRISHI_NATIVE_APP', 'INDIAN_LANGUAGES',
function($scope, $rootScope, $location, ApiService, isNativeApp, languages) {
    var profilePhotoToken = null;
    $scope.isNativeApp = isNativeApp;

    function loadUser() {
        var raw = localStorage.getItem('sk_user') || sessionStorage.getItem('sk_user');
        $rootScope.currentUser = raw ? JSON.parse(raw) : null;
    }

    function currentToken() {
        return localStorage.getItem('sk_token') || sessionStorage.getItem('sk_token');
    }

    function loadProfilePhoto() {
        var token = currentToken();
        if (!token) {
            profilePhotoToken = null;
            $rootScope.profilePhotoData = '';
            return;
        }
        if (profilePhotoToken === token) return;
        profilePhotoToken = token;
        ApiService.get('/auth/profile-photo').then(function(res) {
            if (currentToken() === token) $rootScope.profilePhotoData = (res.data && res.data.profilePhoto) || '';
        }, function() {
            if (currentToken() === token) $rootScope.profilePhotoData = '';
        });
    }

    loadUser();
    loadProfilePhoto();

    $scope.languageOptions = languages;
    $scope.uiLanguage = localStorage.getItem('sk_language') || ($rootScope.currentUser && $rootScope.currentUser.preferredLanguage) || 'English';
    $scope.translateUi = function(englishText) { return englishText; };
    $scope.setUiLanguage = function() {
        if (!languages.some(function(language) { return language.name === $scope.uiLanguage; })) $scope.uiLanguage = 'English';
        localStorage.setItem('sk_language', $scope.uiLanguage);
        var selected = languages.find(function(language) { return language.name === $scope.uiLanguage; });
        document.documentElement.lang = selected ? selected.code : 'en';
        document.documentElement.dir = selected && ['ur', 'ks', 'sd'].indexOf(selected.code) !== -1 ? 'rtl' : 'ltr';
        $rootScope.$broadcast('sk-language-changed', selected || languages[0]);
        if ($rootScope.currentUser && currentToken()) {
            $rootScope.currentUser.preferredLanguage = $scope.uiLanguage;
            localStorage.setItem('sk_user', JSON.stringify($rootScope.currentUser));
            if (sessionStorage.getItem('sk_user')) sessionStorage.setItem('sk_user', JSON.stringify($rootScope.currentUser));
            ApiService.patch('/auth/language', { language: $scope.uiLanguage }).catch(angular.noop);
        }
    };
    $rootScope.$on('sk-language-changed', function(event, language) {
        if (language && language.name) $scope.uiLanguage = language.name;
    });
    document.documentElement.lang = (languages.find(function(language) { return language.name === $scope.uiLanguage; }) || languages[0]).code;
    document.documentElement.dir = ['ur', 'ks', 'sd'].indexOf(document.documentElement.lang) !== -1 ? 'rtl' : 'ltr';

    var farmerMobileMenu = [
        { path: '/farmer/dashboard', label: 'Home', icon: 'bi-house-door' },
        { path: '/farmer/crops', label: 'Crops', icon: 'bi-flower2' },
        { path: '/farmer/expenses', label: 'Expenses', icon: 'bi-receipt' },
        { path: '/farmer/market', label: 'Market', icon: 'bi-shop' },
        { path: '/farmer/planner', label: 'Future Season Planner', icon: 'bi-calendar2-check' },
        { path: '/farmer/reports', label: 'Past Records & Reports', icon: 'bi-bar-chart-line' },
        { path: '/farmer/schemes', label: 'Schemes & Alerts', icon: 'bi-bell' },
        { path: '/farmer/requests', label: 'Requirements & Support', icon: 'bi-chat-square-text' }
    ];
    var farmerProfileItem = { path: '/farmer/profile', label: 'Profile', icon: 'bi-person-circle' };
    var adminMobileMenu = [
        { path: '/admin/dashboard', label: 'Command', icon: 'bi-grid-1x2' },
        { path: '/admin/farmers', label: 'Farmers', icon: 'bi-people' },
        { path: '/admin/records', label: 'Records', icon: 'bi-journal-check' },
        { path: '/admin/markets', label: 'Market', icon: 'bi-shop' },
        { path: '/admin/advisories', label: 'Advisories', icon: 'bi-megaphone' },
        { path: '/admin/reports', label: 'Reports & Exports', icon: 'bi-bar-chart-line' },
        { path: '/admin/security', label: 'Security', icon: 'bi-shield-lock', superAdmin: true },
        { path: '/admin/roles', label: 'Roles & Audit Logs', icon: 'bi-person-lock', superAdmin: true }
    ];

    function buildMobileMenu() {
        var user = $rootScope.currentUser;
        var items = !user ? [] : (user.role === 'FARMER' ? farmerMobileMenu : adminMobileMenu);
        items = items.filter(function(item) { return !item.superAdmin || user.role === 'ADMIN'; });
        if (user && user.role === 'FARMER') {
            $scope.mobileProfileItem = farmerProfileItem;
            $scope.mobilePrimaryNav = items.slice(0, 4);
            $scope.mobileMoreNav = items.slice(4);
            $scope.mobileNavColumns = 5;
            return;
        } else {
            $scope.mobileProfileItem = null;
        }
        var primaryCount = Math.min(4, items.length);
        $scope.mobilePrimaryNav = items.slice(0, primaryCount);
        $scope.mobileMoreNav = items.slice(primaryCount);
        $scope.mobileNavColumns = $scope.mobilePrimaryNav.length + (!isNativeApp && $scope.mobileMoreNav.length ? 1 : 0);
    }
    buildMobileMenu();

    $scope.toggleMobileMore = function(event) {
        if (event) event.stopPropagation();
        $scope.mobileMoreOpen = !$scope.mobileMoreOpen;
    };
    $scope.closeMobileMore = function() { $scope.mobileMoreOpen = false; };

    $scope.isLoggedIn = function() {
        return !!(localStorage.getItem('sk_token') || sessionStorage.getItem('sk_token')) && !!$rootScope.currentUser;
    };

    $scope.isActive = function(path) {
        return $location.path() === path;
    };

    $scope.isFinanceActive = function() {
        return ['/farmer/expenses', '/farmer/sales'].indexOf($location.path()) !== -1;
    };

    $scope.copySmartKrishiLink = function() {
        var url = 'https://namma-raitha-zspv.onrender.com';
        $scope.copyMessage = '';

        function report(message) {
            $scope.$applyAsync(function() { $scope.copyMessage = message; });
        }

        function legacyCopy() {
            var input = document.createElement('textarea');
            input.value = url;
            input.setAttribute('readonly', '');
            input.style.position = 'fixed';
            input.style.opacity = '0';
            document.body.appendChild(input);
            input.select();
            var copied = false;
            try { copied = document.execCommand('copy'); } catch (error) { copied = false; }
            document.body.removeChild(input);
            report(copied ? 'App link copied.' : 'Could not copy the link. Copy the site address from your browser.');
        }

        if (navigator.clipboard && navigator.clipboard.writeText) {
            navigator.clipboard.writeText(url).then(function() {
                report('App link copied.');
            }).catch(legacyCopy);
            return;
        }
        legacyCopy();
    };

    $scope.logout = function() {
        ApiService.post('/auth/logout', {}).finally(function() {
            localStorage.removeItem('sk_token');
            localStorage.removeItem('sk_user');
            $rootScope.currentUser = null;
            $rootScope.profilePhotoData = '';
            profilePhotoToken = null;
            sessionStorage.removeItem('sk_token');
            sessionStorage.removeItem('sk_user');
            $location.path(isNativeApp ? '/app-entry' : '/login');
        });
    };

    $rootScope.$on('$routeChangeStart', function(event, next) {
        $scope.closeMobileMore();
        loadUser();
        if (!localStorage.getItem('sk_language') && $rootScope.currentUser && $rootScope.currentUser.preferredLanguage) {
            $scope.uiLanguage = $rootScope.currentUser.preferredLanguage;
            var accountLanguage = languages.find(function(language) { return language.name === $scope.uiLanguage; }) || languages[0];
            document.documentElement.lang = accountLanguage.code;
            document.documentElement.dir = ['ur', 'ks', 'sd'].indexOf(accountLanguage.code) !== -1 ? 'rtl' : 'ltr';
            $rootScope.$broadcast('sk-language-changed', accountLanguage);
        }
        loadProfilePhoto();
        buildMobileMenu();
        var publicPaths = ['/login', '/admin/login', '/register'];
        var target = next.$$route ? next.$$route.originalPath : '/login';
        var loggedIn = $scope.isLoggedIn();
        if (isNativeApp && target === '/login') {
            $location.path('/app-entry');
            return;
        }
        if (isNativeApp) {
            if (target === '/app-entry' || target === '/register' || target === '/admin/login') return;
            if (!loggedIn) {
                $location.path('/app-entry');
                return;
            }
        }
        if (publicPaths.indexOf(target) === -1 && !loggedIn) {
            $location.path(isNativeApp ? '/app-entry' : '/login');
            return;
        }
        if (!loggedIn) return;

        var role = $rootScope.currentUser && $rootScope.currentUser.role;
        var isAdmin = role && role !== 'FARMER';
        if (target === '/login' || target === '/admin/login' || target === '/register' || target === '/app-entry') {
            if (target === '/app-entry' && isNativeApp && !loggedIn) return;
            $location.path(isAdmin ? '/admin/dashboard' : '/farmer/dashboard');
        } else if (target.indexOf('/admin/') === 0 && !isAdmin) {
            $location.path('/farmer/dashboard');
        } else if (target === '/admin/roles' && role !== 'ADMIN') {
            $location.path('/admin/dashboard');
        } else if (target === '/admin/security' && role !== 'ADMIN') {
            $location.path('/admin/dashboard');
        } else if (target.indexOf('/farmer/') === 0 && isAdmin) {
            $location.path('/admin/dashboard');
        }
    });
}]);
