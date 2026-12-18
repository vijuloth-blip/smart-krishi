var app = angular.module('smartKrishiApp', ['ngRoute']);

app.constant('API_BASE', '/api');

app.config(['$routeProvider', '$httpProvider', function($routeProvider, $httpProvider) {
    $routeProvider
        .when('/login', { templateUrl: 'views/login.html', controller: 'AuthController' })
        .when('/admin/login', { templateUrl: 'views/login.html', controller: 'AuthController' })
        .when('/register', { templateUrl: 'views/register.html', controller: 'AuthController' })
        .when('/farmer/dashboard', { templateUrl: 'views/farmer-dashboard.html', controller: 'FarmerDashboardController' })
        .when('/farmer/crops', { templateUrl: 'views/crops.html', controller: 'CropController' })
        .when('/farmer/expenses', { templateUrl: 'views/expenses.html', controller: 'ExpenseController' })
        .when('/farmer/sales', { templateUrl: 'views/sales.html', controller: 'SaleController' })
        .when('/farmer/market', { templateUrl: 'views/market-trends.html', controller: 'MarketController' })
        .when('/farmer/profile', { templateUrl: 'views/farms.html', controller: 'FarmController' })
        .when('/farmer/reports', { templateUrl: 'views/profit-loss.html', controller: 'ReportController' })
        .when('/admin/dashboard', { templateUrl: 'views/admin-dashboard.html', controller: 'AdminController' })
        .when('/admin/farmers', { templateUrl: 'views/admin-farmers.html', controller: 'AdminController' })
        .when('/admin/records', { templateUrl: 'views/admin-records.html', controller: 'AdminController' })
        .when('/admin/markets', { templateUrl: 'views/admin-markets.html', controller: 'AdminController' })
        .when('/admin/advisories', { templateUrl: 'views/admin-advisories.html', controller: 'AdminController' })
        .when('/admin/reports', { templateUrl: 'views/admin-reports.html', controller: 'AdminController' })
        .when('/admin/roles', { templateUrl: 'views/admin-roles.html', controller: 'AdminController' })
        .when('/farmer/schemes', { templateUrl: 'views/farmer-schemes.html', controller: 'FarmerDashboardController' })
        .when('/farmer/requests', { templateUrl: 'views/farmer-requests.html', controller: 'FarmerDashboardController' })
        .otherwise({ redirectTo: '/login' });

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
                    $location.path('/login');
                }
                return $q.reject(rejection);
            }
        };
    }]);
}]);

app.controller('MainController', ['$scope', '$rootScope', '$location', 'ApiService',
function($scope, $rootScope, $location, ApiService) {
    var profilePhotoToken = null;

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
            $location.path('/login');
        });
    };

    $rootScope.$on('$routeChangeStart', function(event, next) {
        loadUser();
        loadProfilePhoto();
        var publicPaths = ['/login', '/admin/login', '/register'];
        var target = next.$$route ? next.$$route.originalPath : '/login';
        var loggedIn = $scope.isLoggedIn();
        if (publicPaths.indexOf(target) === -1 && !loggedIn) {
            $location.path('/login');
            return;
        }
        if (!loggedIn) return;

        var role = $rootScope.currentUser && $rootScope.currentUser.role;
        var isAdmin = role && role !== 'FARMER';
        if (target === '/login' || target === '/admin/login' || target === '/register') {
            $location.path(isAdmin ? '/admin/dashboard' : '/farmer/dashboard');
        } else if (target.indexOf('/admin/') === 0 && !isAdmin) {
            $location.path('/farmer/dashboard');
        } else if (target === '/admin/roles' && role !== 'ADMIN') {
            $location.path('/admin/dashboard');
        } else if (target.indexOf('/farmer/') === 0 && isAdmin) {
            $location.path('/admin/dashboard');
        }
    });
}]);
