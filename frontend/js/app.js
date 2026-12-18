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
    function loadUser() {
        var raw = localStorage.getItem('sk_user') || sessionStorage.getItem('sk_user');
        $rootScope.currentUser = raw ? JSON.parse(raw) : null;
    }
    loadUser();

    $scope.isLoggedIn = function() {
        return !!(localStorage.getItem('sk_token') || sessionStorage.getItem('sk_token')) && !!$rootScope.currentUser;
    };

    $scope.isActive = function(path) {
        return $location.path() === path;
    };

    $scope.isFinanceActive = function() {
        return ['/farmer/expenses', '/farmer/sales'].indexOf($location.path()) !== -1;
    };

    $scope.shareSmartKrishi = function() {
        var shareData = {
            title: 'Smart Krishi',
            text: 'Explore Smart Krishi for farm management, mandi information and seasonal crop guidance.',
            url: 'https://namma-raitha-zspv.onrender.com'
        };
        $scope.shareMessage = '';
        if (navigator.share) {
            navigator.share(shareData).catch(function(error) {
                if (error && error.name !== 'AbortError') {
                    $scope.$applyAsync(function() { $scope.shareMessage = 'Sharing is unavailable on this device.'; });
                }
            });
            return;
        }
        if (navigator.clipboard && navigator.clipboard.writeText) {
            navigator.clipboard.writeText(shareData.text + ' ' + shareData.url).then(function() {
                $scope.$applyAsync(function() { $scope.shareMessage = 'Smart Krishi link copied.'; });
            }).catch(function() {
                window.open('https://wa.me/?text=' + encodeURIComponent(shareData.text + ' ' + shareData.url), '_blank', 'noopener');
            });
            return;
        }
        window.open('https://wa.me/?text=' + encodeURIComponent(shareData.text + ' ' + shareData.url), '_blank', 'noopener');
    };

    $scope.logout = function() {
        ApiService.post('/auth/logout', {}).finally(function() {
            localStorage.removeItem('sk_token');
            localStorage.removeItem('sk_user');
            $rootScope.currentUser = null;
            sessionStorage.removeItem('sk_token');
            sessionStorage.removeItem('sk_user');
            $location.path('/login');
        });
    };

    $rootScope.$on('$routeChangeStart', function(event, next) {
        loadUser();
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
