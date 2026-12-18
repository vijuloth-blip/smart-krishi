app.controller('FarmController', ['$scope', 'ApiService', function($scope, ApiService) {
    $scope.farms = [];
    $scope.form = { soilType: 'Black Soil', irrigationType: 'Borewell' };
    $scope.editingId = null;
    $scope.message = '';
    $scope.searchText = '';
    $scope.soilFilter = '';
    $scope.irrigationFilter = '';
    $scope.soilTypes = ['Black Soil', 'Red Loamy Soil', 'Alluvial Soil', 'Sandy Loam', 'Clay Soil'];
    $scope.irrigationTypes = ['Borewell', 'Borewell + Drip', 'Canal', 'Sprinkler', 'Rainfed'];

    function loadFarms() {
        ApiService.get('/farms').then(function(res) {
            $scope.farms = res.data;
        });
    }
    loadFarms();

    $scope.filterFarm = function(f) {
        if ($scope.soilFilter && f.soilType !== $scope.soilFilter) return false;
        if ($scope.irrigationFilter && f.irrigationType !== $scope.irrigationFilter) return false;
        if (!$scope.searchText) return true;
        var q = $scope.searchText.toLowerCase();
        var hay = [f.farmName, f.location, f.district, f.state, f.soilType, f.irrigationType].join(' ').toLowerCase();
        return hay.indexOf(q) !== -1;
    };

    $scope.clearFilters = function() {
        $scope.searchText = '';
        $scope.soilFilter = '';
        $scope.irrigationFilter = '';
    };

    $scope.saveFarm = function() {
        var req = $scope.editingId
            ? ApiService.put('/farms/' + $scope.editingId, $scope.form)
            : ApiService.post('/farms', $scope.form);
        req.then(function() {
            $scope.message = $scope.editingId ? 'Farm updated successfully!' : 'Farm added successfully!';
            $scope.resetForm();
            loadFarms();
        });
    };

    $scope.editFarm = function(f) {
        $scope.editingId = f.id;
        $scope.form = angular.copy(f);
    };

    $scope.deleteFarm = function(id) {
        if (confirm('Delete this farm?')) {
            ApiService.delete('/farms/' + id).then(function() { loadFarms(); });
        }
    };

    $scope.resetForm = function() {
        $scope.editingId = null;
        $scope.form = { soilType: 'Black Soil', irrigationType: 'Borewell' };
    };
}]);
