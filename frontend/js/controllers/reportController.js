app.controller('ReportController', ['$scope', 'ApiService', function($scope, ApiService) {
    $scope.report = { cropProfitability: [] };
    $scope.searchText = '';

    ApiService.get('/dashboard/farmer').then(function(res) {
        $scope.report = res.data;
    });

    $scope.filterReport = function(r) {
        if (!$scope.searchText) return true;
        var q = $scope.searchText.toLowerCase();
        var hay = [r.cropName, r.farmName, r.season, r.status].join(' ').toLowerCase();
        return hay.indexOf(q) !== -1;
    };

    $scope.printReport = function() { window.print(); };
}]);
