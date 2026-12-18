app.controller('SoilWeatherController', ['$scope', 'ApiService', function($scope, ApiService) {
    $scope.farms = [];
    $scope.cropCalendar = [];
    $scope.loading = true;
    $scope.calendarFilter = '';

    ApiService.get('/farms').then(function(res) { $scope.farms = res.data || []; });
    ApiService.get('/crops').then(function(res) {
        var today = new Date();
        today.setHours(0, 0, 0, 0);
        $scope.cropCalendar = (res.data || []).filter(function(crop) {
            return crop.expectedHarvestDate && String(crop.status).toUpperCase() !== 'SOLD';
        }).map(function(crop) {
            var date = new Date(crop.expectedHarvestDate + 'T00:00:00');
            return angular.extend({}, crop, { calendarDate: date, daysUntil: Math.ceil((date - today) / 86400000) });
        }).sort(function(a, b) { return a.calendarDate - b.calendarDate; });
        $scope.loading = false;
    }, function() { $scope.loading = false; });

    $scope.filterCalendar = function(crop) {
        return !$scope.calendarFilter || String(crop.farmId) === String($scope.calendarFilter);
    };
}]);
