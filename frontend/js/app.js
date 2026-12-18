var app = angular.module('smartKrishiApp', ['ngRoute']);

app.constant('API_BASE', '/api');

app.config(['$routeProvider', '$httpProvider', function($routeProvider, $httpProvider) {
    $routeProvider
        .when('/login', { templateUrl: 'views/login.html', controller: 'AuthController' })
        .when('/register', { templateUrl: 'views/register.html', controller: 'AuthController' })
        .when('/farmer/dashboard', { templateUrl: 'views/farmer-dashboard.html', controller: 'FarmerDashboardController' })
        .when('/farmer/farms', { templateUrl: 'views/farms.html', controller: 'FarmController' })
        .when('/farmer/crops', { templateUrl: 'views/crops.html', controller: 'CropController' })
        .when('/farmer/expenses', { templateUrl: 'views/expenses.html', controller: 'ExpenseController' })
        .when('/farmer/sales', { templateUrl: 'views/sales.html', controller: 'SaleController' })
        .when('/farmer/reports', { templateUrl: 'views/profit-loss.html', controller: 'ReportController' })
        .when('/admin/dashboard', { templateUrl: 'views/admin-dashboard.html', controller: 'AdminController' })
        .when('/admin/farmers', { templateUrl: 'views/admin-farmers.html', controller: 'AdminController' })
        .when('/admin/categories', { templateUrl: 'views/admin-categories.html', controller: 'AdminController' })
        .when('/admin/crops', { templateUrl: 'views/admin-crops.html', controller: 'AdminController' })
        .when('/admin/activities', { templateUrl: 'views/admin-activities.html', controller: 'AdminController' })
        .otherwise({ redirectTo: '/login' });

    $httpProvider.interceptors.push(['$q', '$location', function($q, $location) {
        return {
            request: function(config) {
                var token = localStorage.getItem('sk_token');
                if (token) {
                    config.headers['X-Auth-Token'] = token;
                }
                return config;
            },
            responseError: function(rejection) {
                if (rejection.status === 401) {
                    localStorage.removeItem('sk_token');
                    localStorage.removeItem('sk_user');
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
        var raw = localStorage.getItem('sk_user');
        $rootScope.currentUser = raw ? JSON.parse(raw) : null;
    }
    loadUser();

    $scope.isLoggedIn = function() {
        return !!localStorage.getItem('sk_token') && !!$rootScope.currentUser;
    };

    $scope.isActive = function(path) {
        return $location.path() === path;
    };

    $scope.logout = function() {
        ApiService.post('/auth/logout', {}).finally(function() {
            localStorage.removeItem('sk_token');
            localStorage.removeItem('sk_user');
            $rootScope.currentUser = null;
            $location.path('/login');
        });
    };

    $rootScope.$on('$routeChangeStart', function(event, next) {
        loadUser();
        var publicPaths = ['/login', '/register'];
        var target = next.$$route ? next.$$route.originalPath : '/login';
        var loggedIn = $scope.isLoggedIn();
        if (publicPaths.indexOf(target) === -1 && !loggedIn) {
            $location.path('/login');
            return;
        }
        if (!loggedIn) return;

        var isAdmin = $rootScope.currentUser && $rootScope.currentUser.role === 'ADMIN';
        if (publicPaths.indexOf(target) !== -1) {
            $location.path(isAdmin ? '/admin/dashboard' : '/farmer/dashboard');
        } else if (target.indexOf('/admin/') === 0 && !isAdmin) {
            $location.path('/farmer/dashboard');
        } else if (target.indexOf('/farmer/') === 0 && isAdmin) {
            $location.path('/admin/dashboard');
        }
    });
}]);
