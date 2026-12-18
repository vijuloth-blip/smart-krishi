app.controller('AdminController', ['$scope', '$location', 'ApiService',
function($scope, $location, ApiService) {
    $scope.stats = { recentActivities: [] };
    $scope.farmers = [];
    $scope.deletedFarmers = [];
    $scope.categories = [];
    $scope.catalog = [];
    $scope.activities = [];
    $scope.newCategory = {};
    $scope.newCrop = { cropType: 'Vegetable', idealSeason: 'Kharif' };
    $scope.message = '';
    $scope.error = '';

    // Search & filter state
    $scope.searchText = '';
    $scope.statusFilter = 'ALL'; // ALL, ACTIVE, INACTIVE
    $scope.roleFilter = 'ALL';   // ALL, FARMER, ADMIN
    $scope.categoryStatusFilter = 'ALL';
    $scope.catalogStatusFilter = 'ALL';
    $scope.farmerTab = 'ACTIVE'; // ACTIVE or DELETED

    // Edit Farmer Modal state
    $scope.editingFarmer = null;
    $scope.showEditPassword = false;

    var path = $location.path();
    if (path === '/admin/dashboard') {
        ApiService.get('/admin/dashboard').then(function(res) { $scope.stats = res.data; });
    } else if (path === '/admin/farmers') {
        loadFarmers();
        loadDeletedFarmers();
    } else if (path === '/admin/categories') {
        loadCategories();
    } else if (path === '/admin/crops') {
        loadCatalog();
    } else if (path === '/admin/activities') {
        ApiService.get('/admin/activities').then(function(res) { $scope.activities = res.data; });
    }

    function clearAlerts() {
        $scope.message = '';
        $scope.error = '';
    }

    function loadFarmers() {
        ApiService.get('/admin/farmers').then(function(res) { $scope.farmers = res.data; });
    }
    function loadDeletedFarmers() {
        ApiService.get('/admin/farmers/deleted').then(function(res) { $scope.deletedFarmers = res.data; });
    }
    function loadCategories() {
        ApiService.get('/admin/categories').then(function(res) { $scope.categories = res.data; });
    }
    function loadCatalog() {
        ApiService.get('/admin/crop-catalog').then(function(res) { $scope.catalog = res.data; });
    }

    // --- Search Filters ---
    $scope.filterFarmer = function(f) {
        if ($scope.farmerTab === 'ACTIVE') {
            if ($scope.statusFilter === 'ACTIVE' && !f.active) return false;
            if ($scope.statusFilter === 'INACTIVE' && f.active) return false;
        }
        if (!$scope.searchText) return true;
        var q = $scope.searchText.toLowerCase();
        var hay = [f.fullName, f.email, f.phone, f.village, f.district, f.state].join(' ').toLowerCase();
        return hay.indexOf(q) !== -1;
    };

    $scope.filterCategory = function(c) {
        if ($scope.categoryStatusFilter === 'ACTIVE' && !c.active) return false;
        if ($scope.categoryStatusFilter === 'DISABLED' && c.active) return false;
        if (!$scope.searchText) return true;
        var q = $scope.searchText.toLowerCase();
        return ((c.name || '') + ' ' + (c.description || '')).toLowerCase().indexOf(q) !== -1;
    };

    $scope.filterCatalog = function(c) {
        if ($scope.catalogStatusFilter === 'ACTIVE' && !c.active) return false;
        if ($scope.catalogStatusFilter === 'DISABLED' && c.active) return false;
        if (!$scope.searchText) return true;
        var q = $scope.searchText.toLowerCase();
        var hay = [c.cropName, c.cropType, c.idealSeason, c.recommendedSoil, c.description].join(' ').toLowerCase();
        return hay.indexOf(q) !== -1;
    };

    $scope.filterActivity = function(a) {
        if ($scope.roleFilter !== 'ALL' && a.userRole !== $scope.roleFilter) return false;
        if (!$scope.searchText) return true;
        var q = $scope.searchText.toLowerCase();
        var hay = [a.userName, a.userRole, a.actionType, a.description].join(' ').toLowerCase();
        return hay.indexOf(q) !== -1;
    };

    // --- Farmer Account Management ---
    $scope.openEditFarmer = function(f) {
        clearAlerts();
        $scope.showEditPassword = false;
        $scope.editingFarmer = {
            id: f.id,
            fullName: f.fullName,
            email: f.email,
            phone: f.phone,
            village: f.village || '',
            district: f.district || '',
            state: f.state || '',
            password: ''
        };
    };

    $scope.closeEditFarmer = function() {
        $scope.editingFarmer = null;
        $scope.showEditPassword = false;
    };

    $scope.saveFarmerEdit = function() {
        clearAlerts();
        var payload = {
            fullName: $scope.editingFarmer.fullName,
            email: $scope.editingFarmer.email,
            phone: $scope.editingFarmer.phone,
            village: $scope.editingFarmer.village,
            district: $scope.editingFarmer.district,
            state: $scope.editingFarmer.state
        };
        if ($scope.editingFarmer.password && $scope.editingFarmer.password.trim() !== '') {
            payload.password = $scope.editingFarmer.password.trim();
        }
        ApiService.put('/admin/farmers/' + $scope.editingFarmer.id, payload).then(function() {
            $scope.message = 'Farmer account details updated successfully!';
            $scope.closeEditFarmer();
            loadFarmers();
        }, function(err) {
            $scope.error = (err.data && err.data.error) ? err.data.error : 'Failed to update farmer account.';
        });
    };

    $scope.toggleFarmer = function(f) {
        clearAlerts();
        ApiService.patch('/admin/farmers/' + f.id + '/toggle-status').then(function(res) {
            $scope.message = res.data.fullName + ' is now ' + (res.data.active ? 'Active' : 'Deactivated') + '.';
            loadFarmers();
        }, function(err) {
            $scope.error = (err.data && err.data.error) ? err.data.error : 'Could not update status.';
        });
    };

    $scope.tempDeleteFarmer = function(f) {
        if (!confirm('Temporarily delete account for ' + f.fullName + ' (' + f.email + ')?\nThe account will be disabled and moved to Temporarily Deleted (you can restore it anytime).')) {
            return;
        }
        clearAlerts();
        ApiService.patch('/admin/farmers/' + f.id + '/soft-delete').then(function() {
            $scope.message = f.fullName + ' was moved to Temporarily Deleted accounts.';
            loadFarmers();
            loadDeletedFarmers();
        }, function(err) {
            $scope.error = (err.data && err.data.error) ? err.data.error : 'Failed to delete farmer account.';
        });
    };

    $scope.restoreFarmer = function(f) {
        clearAlerts();
        ApiService.patch('/admin/farmers/' + f.id + '/restore').then(function() {
            $scope.message = f.fullName + ' has been restored and reactivated!';
            loadFarmers();
            loadDeletedFarmers();
        }, function(err) {
            $scope.error = (err.data && err.data.error) ? err.data.error : 'Failed to restore farmer account.';
        });
    };

    // --- Categories & Crop Catalog ---
    $scope.addCategory = function() {
        clearAlerts();
        ApiService.post('/admin/categories', $scope.newCategory).then(function() {
            $scope.newCategory = {};
            $scope.message = 'Expense category added!';
            loadCategories();
        }, function(err) {
            $scope.error = (err.data && err.data.error) ? err.data.error : 'Failed to add category.';
        });
    };

    $scope.toggleCategory = function(id) {
        ApiService.patch('/admin/categories/' + id + '/toggle').then(function() { loadCategories(); });
    };

    $scope.addCatalogCrop = function() {
        clearAlerts();
        ApiService.post('/admin/crop-catalog', $scope.newCrop).then(function() {
            $scope.newCrop = { cropType: 'Vegetable', idealSeason: 'Kharif' };
            $scope.message = 'Crop added to catalog!';
            loadCatalog();
        }, function(err) {
            $scope.error = (err.data && err.data.error) ? err.data.error : 'Failed to add crop.';
        });
    };

    $scope.deleteCatalogCrop = function(id) {
        if (confirm('Remove crop from catalog?')) {
            ApiService.delete('/admin/crop-catalog/' + id).then(function() { loadCatalog(); });
        }
    };

    $scope.toggleCatalogCrop = function(c) {
        ApiService.patch('/admin/crop-catalog/' + c.id + '/toggle').then(function() { loadCatalog(); });
    };
}]);
