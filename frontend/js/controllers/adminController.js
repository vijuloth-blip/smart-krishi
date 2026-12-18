app.controller('AdminController', ['$scope', '$location', '$window', 'ApiService', function($scope, $location, $window, ApiService) {
    $scope.stats = {};
    $scope.farmers = [];
    $scope.categories = [];
    $scope.catalog = [];
    $scope.activities = [];
    $scope.error = '';
    $scope.message = '';
    $scope.farmerFilter = { search: '', status: 'ACTIVE' };
    $scope.categoryForm = {};
    $scope.cropForm = {};

    function fail(err) {
        $scope.error = err && err.data && err.data.error ? err.data.error : 'Could not load this admin section. Please try again.';
    }
    function showMessage(message) {
        $scope.error = '';
        $scope.message = message;
    }
    function refreshFarmers() {
        var url = $scope.farmerFilter.status === 'DELETED' ? '/admin/farmers/deleted' : '/admin/farmers';
        ApiService.get(url).then(function(res) { $scope.farmers = res.data || []; }, fail);
    }

    $scope.refreshFarmers = refreshFarmers;
    $scope.editFarmer = function(farmer) {
        $scope.editingFarmer = angular.copy(farmer);
        $scope.editingFarmer.password = '';
        $scope.message = '';
        $scope.error = '';
    };
    $scope.cancelFarmerEdit = function() { $scope.editingFarmer = null; };
    $scope.saveFarmer = function() {
        var update = angular.copy($scope.editingFarmer);
        ApiService.put('/admin/farmers/' + update.id, update).then(function() {
            $scope.editingFarmer = null;
            showMessage('Farmer account updated.');
            refreshFarmers();
        }, fail);
    };
    $scope.toggleFarmer = function(farmer) {
        ApiService.patch('/admin/farmers/' + farmer.id + '/toggle-status').then(function() {
            showMessage('Farmer account status updated.');
            refreshFarmers();
        }, fail);
    };
    $scope.removeFarmer = function(farmer) {
        if (!$window.confirm('Temporarily delete ' + farmer.fullName + "'s account? You can restore it later.")) return;
        ApiService.patch('/admin/farmers/' + farmer.id + '/soft-delete').then(function() {
            showMessage('Farmer account moved to deleted accounts.');
            refreshFarmers();
        }, fail);
    };
    $scope.restoreFarmer = function(farmer) {
        ApiService.patch('/admin/farmers/' + farmer.id + '/restore').then(function() {
            showMessage('Farmer account restored.');
            refreshFarmers();
        }, fail);
    };

    $scope.addCategory = function() {
        ApiService.post('/admin/categories', $scope.categoryForm).then(function() {
            $scope.categoryForm = {};
            showMessage('Expense category added.');
            loadCategories();
        }, fail);
    };
    $scope.toggleCategory = function(category) {
        ApiService.patch('/admin/categories/' + category.id + '/toggle').then(function() {
            showMessage('Expense category status updated.');
            loadCategories();
        }, fail);
    };
    $scope.addCatalogCrop = function() {
        ApiService.post('/admin/crop-catalog', $scope.cropForm).then(function() {
            $scope.cropForm = {};
            showMessage('Crop added to the catalog.');
            loadCatalog();
        }, fail);
    };
    $scope.toggleCatalogCrop = function(crop) {
        ApiService.patch('/admin/crop-catalog/' + crop.id + '/toggle').then(function() {
            showMessage('Crop availability updated.');
            loadCatalog();
        }, fail);
    };

    function loadCategories() {
        ApiService.get('/admin/categories').then(function(res) { $scope.categories = res.data || []; }, fail);
    }
    function loadCatalog() {
        ApiService.get('/admin/crop-catalog').then(function(res) { $scope.catalog = res.data || []; }, fail);
    }

    var path = $location.path();
    if (path === '/admin/dashboard') {
        ApiService.get('/admin/dashboard').then(function(res) { $scope.stats = res.data || {}; }, fail);
    } else if (path === '/admin/farmers') {
        refreshFarmers();
    } else if (path === '/admin/categories') {
        loadCategories();
    } else if (path === '/admin/crop-catalog') {
        loadCatalog();
    } else if (path === '/admin/activities') {
        ApiService.get('/admin/activities').then(function(res) { $scope.activities = res.data || []; }, fail);
    }
}]);
