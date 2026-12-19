app.controller('CropController', ['$scope', '$rootScope', 'ApiService', function($scope, $rootScope, ApiService) {
    $scope.crops = [];
    $scope.farms = [];
    $scope.catalog = [];
    $scope.form = { season: 'Kharif', status: 'PLANNED', growthStage: 'Sowing' };
    $scope.editingId = null;
    $scope.message = '';
    $scope.error = '';
    $scope.searchText = '';
    $scope.statusFilter = '';
    $scope.farmFilter = '';
    $scope.seasonFilter = '';
    $scope.yearFilter = '';
    $scope.years = [];
    $scope.showQuickFarm = false;
    $scope.quickFarmSaving = false;
    $scope.quickFarmError = '';
    $scope.quickFarm = {};

    function toIsoDate(val) {
        if (!val) return null;
        if (val instanceof Date && !isNaN(val.getTime())) {
            var y = val.getFullYear();
            var m = String(val.getMonth() + 1).padStart(2, '0');
            var d = String(val.getDate()).padStart(2, '0');
            return y + '-' + m + '-' + d;
        }
        if (typeof val === 'string') {
            return val.slice(0, 10);
        }
        return null;
    }

    function fromIsoDate(str) {
        if (!str) return null;
        var parts = String(str).slice(0, 10).split('-');
        if (parts.length !== 3) return null;
        return new Date(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2]));
    }

    function loadFarms(selectFarmId) {
        return ApiService.get('/farms').then(function(res) {
            $scope.farms = res.data || [];
            if (selectFarmId) $scope.form.farmId = selectFarmId;
            return $scope.farms;
        });
    }

    function loadAll() {
        ApiService.get('/crops').then(function(res) {
            $scope.crops = res.data;
            var seen = {};
            $scope.years = $scope.crops.map(function(c) { return String(c.sowingDate || '').slice(0, 4); })
                .filter(function(year) { if (!year || seen[year]) return false; seen[year] = true; return true; })
                .sort().reverse();
        });
        loadFarms();
        ApiService.get('/crops/catalog').then(function(res) { $scope.catalog = res.data; });
    }
    loadAll();

    function resetQuickFarm() {
        var user = $rootScope.currentUser || {};
        $scope.quickFarm = {
            farmName: '',
            location: user.village || '',
            district: user.district || '',
            state: user.state || '',
            totalAreaAcres: null,
            soilType: 'Black Soil',
            irrigationType: 'Borewell'
        };
    }
    resetQuickFarm();

    $scope.toggleQuickFarm = function() {
        $scope.quickFarmError = '';
        $scope.showQuickFarm = !$scope.showQuickFarm;
        if ($scope.showQuickFarm) resetQuickFarm();
    };

    $scope.saveQuickFarm = function() {
        $scope.quickFarmError = '';
        var farm = $scope.quickFarm || {};
        var area = Number(farm.totalAreaAcres);
        if (!String(farm.farmName || '').trim() || !String(farm.location || '').trim() || !Number.isFinite(area) || area <= 0) {
            $scope.quickFarmError = 'Enter the farm name, village or location, and a valid area greater than zero.';
            return;
        }
        if ($scope.quickFarmSaving) return;

        $scope.quickFarmSaving = true;
        ApiService.post('/farms', {
            farmName: String(farm.farmName).trim(),
            location: String(farm.location).trim(),
            district: String(farm.district || '').trim(),
            state: String(farm.state || '').trim(),
            totalAreaAcres: area,
            soilType: farm.soilType || 'Black Soil',
            irrigationType: farm.irrigationType || 'Borewell'
        }).then(function(res) {
            var createdFarmId = res.data && res.data.id;
            return loadFarms(createdFarmId).then(function() {
                $scope.showQuickFarm = false;
                $scope.quickFarmError = '';
                resetQuickFarm();
            });
        }).catch(function(err) {
            $scope.quickFarmError = (err.data && err.data.error) || 'Could not save the farm. Please try again.';
        }).finally(function() {
            $scope.quickFarmSaving = false;
        });
    };

    $scope.filterCrop = function(c) {
        if ($scope.statusFilter && c.status !== $scope.statusFilter) return false;
        if ($scope.farmFilter && String(c.farmId) !== String($scope.farmFilter)) return false;
        if ($scope.seasonFilter && c.season !== $scope.seasonFilter) return false;
        if ($scope.yearFilter && String(c.sowingDate || '').slice(0, 4) !== String($scope.yearFilter)) return false;
        if (!$scope.searchText) return true;
        var q = $scope.searchText.toLowerCase();
        var hay = [c.cropName, c.variety, c.farmName, c.season, c.status, c.notes].join(' ').toLowerCase();
        return hay.indexOf(q) !== -1;
    };

    $scope.clearFilters = function() {
        $scope.statusFilter = '';
        $scope.farmFilter = '';
        $scope.seasonFilter = '';
        $scope.yearFilter = '';
        $scope.searchText = '';
    };

    $scope.saveCrop = function() {
        $scope.message = '';
        $scope.error = '';
        if (!$scope.form.farmId) {
            $scope.error = 'Select a farm or add one before saving this crop.';
            return;
        }

        var payload = {
            farmId: $scope.form.farmId,
            cropName: $scope.form.cropName,
            variety: $scope.form.variety || '',
            season: $scope.form.season || 'Kharif',
            sowingDate: toIsoDate($scope.form.sowingDate),
            expectedHarvestDate: toIsoDate($scope.form.expectedHarvestDate),
            cultivatedAreaAcres: $scope.form.cultivatedAreaAcres,
            status: $scope.form.status || 'PLANNED',
            growthStage: $scope.form.growthStage || '',
            notes: $scope.form.notes || ''
        };

        var req = $scope.editingId
            ? ApiService.put('/crops/' + $scope.editingId, payload)
            : ApiService.post('/crops', payload);
        req.then(function() {
            $scope.message = $scope.editingId ? 'Crop updated successfully!' : 'Crop record saved successfully!';
            $scope.resetForm();
            loadAll();
        }, function(err) {
            $scope.error = (err.data && err.data.error) ? err.data.error : 'Failed to save crop record. Please check all fields.';
        });
    };

    $scope.editCrop = function(c) {
        $scope.error = '';
        $scope.editingId = c.id;
        $scope.form = {
            farmId: c.farmId,
            cropName: c.cropName,
            variety: c.variety || '',
            season: c.season,
            sowingDate: fromIsoDate(c.sowingDate),
            expectedHarvestDate: fromIsoDate(c.expectedHarvestDate),
            cultivatedAreaAcres: Number(c.cultivatedAreaAcres),
            status: c.status,
            growthStage: c.growthStage || 'Sowing',
            notes: c.notes || ''
        };
    };

    $scope.deleteCrop = function(id) {
        if (confirm('Delete this crop record?')) {
            $scope.error = '';
            ApiService.delete('/crops/' + id).then(function() {
                $scope.message = 'Crop record deleted.';
                loadAll();
            }, function(err) {
                $scope.error = (err.data && err.data.error) ? err.data.error : 'Failed to delete crop record.';
            });
        }
    };

    $scope.resetForm = function() {
        $scope.editingId = null;
        $scope.form = { season: 'Kharif', status: 'PLANNED', growthStage: 'Sowing' };
    };
}]);
