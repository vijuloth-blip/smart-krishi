app.directive('profilePhotoPicker', [function() {
    return {
        restrict: 'A',
        link: function(scope, element) {
            function onChange(event) {
                var file = event.target.files && event.target.files[0];
                element[0].value = '';
                scope.$applyAsync(function() { scope.prepareProfilePhoto(file); });
            }
            element.on('change', onChange);
            scope.$on('$destroy', function() { element.off('change', onChange); });
        }
    };
}]);

app.controller('FarmController', ['$scope', '$rootScope', 'ApiService', function($scope, $rootScope, ApiService) {
    $scope.farms = [];
    $scope.form = { soilType: 'Black Soil', irrigationType: 'Borewell' };
    $scope.editingId = null;
    $scope.message = '';
    $scope.profilePhoto = $rootScope.profilePhotoData || '';
    $scope.profilePhotoPreview = '';
    $scope.photoError = '';
    $scope.photoMessage = '';
    $scope.photoSaving = false;
    $scope.searchText = '';
    $scope.soilFilter = '';
    $scope.irrigationFilter = '';
    $scope.soilTypes = ['Black Soil', 'Red Loamy Soil', 'Alluvial Soil', 'Sandy Loam', 'Clay Soil'];
    $scope.irrigationTypes = ['Borewell', 'Borewell + Drip', 'Canal', 'Sprinkler', 'Rainfed'];

    $scope.$watch(function() { return $rootScope.profilePhotoData; }, function(photo) {
        if (!$scope.profilePhotoPreview) $scope.profilePhoto = photo || '';
    });

    $scope.prepareProfilePhoto = function(file) {
        $scope.photoError = '';
        $scope.photoMessage = '';
        $scope.profilePhotoPreview = '';
        if (!file) return;
        if (!/^image\/(jpeg|png|webp)$/i.test(file.type || '')) {
            $scope.photoError = 'Choose a JPEG, PNG or WebP image.';
            return;
        }
        if (file.size > 10 * 1024 * 1024) {
            $scope.photoError = 'Choose an image smaller than 10 MB.';
            return;
        }

        var reader = new FileReader();
        reader.onerror = function() {
            $scope.$applyAsync(function() { $scope.photoError = 'The selected image could not be read.'; });
        };
        reader.onload = function(event) {
            var image = new Image();
            image.onerror = function() {
                $scope.$applyAsync(function() { $scope.photoError = 'Choose a valid photo image.'; });
            };
            image.onload = function() {
                var maxDimension = 512;
                var scale = Math.min(1, maxDimension / Math.max(image.naturalWidth, image.naturalHeight));
                var canvas = document.createElement('canvas');
                canvas.width = Math.max(1, Math.round(image.naturalWidth * scale));
                canvas.height = Math.max(1, Math.round(image.naturalHeight * scale));
                var context = canvas.getContext('2d');
                if (!context) {
                    $scope.$applyAsync(function() { $scope.photoError = 'Photo resizing is not supported on this device.'; });
                    return;
                }
                context.drawImage(image, 0, 0, canvas.width, canvas.height);
                var photoData;
                try {
                    photoData = canvas.toDataURL('image/jpeg', 0.82);
                } catch (error) {
                    $scope.$applyAsync(function() { $scope.photoError = 'The selected image could not be resized.'; });
                    return;
                }
                if (photoData.length > 480000) {
                    $scope.$applyAsync(function() { $scope.photoError = 'This photo is too detailed to save. Choose a smaller image.'; });
                    return;
                }
                $scope.$applyAsync(function() { $scope.profilePhotoPreview = photoData; });
            };
            image.src = event.target.result;
        };
        reader.readAsDataURL(file);
    };

    $scope.saveProfilePhoto = function() {
        if (!$scope.profilePhotoPreview || $scope.photoSaving) return;
        $scope.photoSaving = true;
        $scope.photoError = '';
        $scope.photoMessage = '';
        ApiService.post('/auth/profile-photo', { profilePhoto: $scope.profilePhotoPreview }).then(function(res) {
            $scope.profilePhoto = res.data.profilePhoto || $scope.profilePhotoPreview;
            $rootScope.profilePhotoData = $scope.profilePhoto;
            $scope.profilePhotoPreview = '';
            $scope.photoMessage = 'Profile photo saved to your account.';
        }, function(err) {
            $scope.photoError = (err.data && err.data.error) || 'Profile photo could not be saved. Please try again.';
        }).finally(function() { $scope.photoSaving = false; });
    };

    $scope.cancelProfilePhoto = function() {
        $scope.profilePhotoPreview = '';
        $scope.photoError = '';
        $scope.photoMessage = '';
    };

    $scope.removeProfilePhoto = function() {
        if ($scope.photoSaving) return;
        $scope.photoSaving = true;
        $scope.photoError = '';
        $scope.photoMessage = '';
        ApiService.delete('/auth/profile-photo').then(function() {
            $scope.profilePhoto = '';
            $rootScope.profilePhotoData = '';
            $scope.photoMessage = 'Profile photo removed.';
        }, function(err) {
            $scope.photoError = (err.data && err.data.error) || 'Profile photo could not be removed.';
        }).finally(function() { $scope.photoSaving = false; });
    };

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
