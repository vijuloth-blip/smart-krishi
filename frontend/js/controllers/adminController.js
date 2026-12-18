app.controller('AdminController', ['$scope', 'ApiService', function($scope, ApiService) {
    $scope.stats = {};
    ApiService.get('/admin/dashboard').then(function(res) { $scope.stats = res.data || {}; });
}]);
