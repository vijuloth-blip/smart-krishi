app.controller('MarketController', ['$scope', '$rootScope', 'ApiService', function($scope, $rootScope, ApiService) {
    $scope.marketCrop = '';
    $scope.marketState = ($rootScope.currentUser && $rootScope.currentUser.state) || '';
    $scope.marketDistrict = ($rootScope.currentUser && $rootScope.currentUser.district) || '';
    $scope.locationStates = [];
    $scope.locationDistricts = [];
    $scope.locationTaluks = [];
    $scope.locationHoblis = [];
    $scope.locationVillages = [];
    $scope.selectedLocationState = null;
    $scope.selectedLocationDistrict = null;
    $scope.selectedLocationTaluk = null;
    $scope.selectedLocationHobli = null;
    $scope.selectedLocationVillage = null;
    $scope.locationPin = '';
    $scope.locationError = '';
    $scope.locationLoading = false;
    $scope.isKarnataka = false;
    $scope.soilType = '';
    $scope.marketData = { records: [], available: false, configured: false, message: 'Loading official market data…' };
    $scope.cropGuide = { ideas: [], season: '', basis: '' };
    $scope.loadingMarket = false;
    $scope.loadingGuide = false;
    $scope.staffVerifiedPrices = [];

    function locationRequest(url, onSuccess) {
        $scope.locationLoading = true;
        $scope.locationError = '';
        ApiService.get(url).then(function(res) {
            onSuccess((res.data && res.data.data) || []);
        }, function() {
            $scope.locationError = 'The location directory is unavailable right now. You can still search prices by state and district.';
        }).finally(function() { $scope.locationLoading = false; });
    }

    function resetBelowState() {
        $scope.locationDistricts = [];
        $scope.locationTaluks = [];
        $scope.locationHoblis = [];
        $scope.locationVillages = [];
        $scope.selectedLocationDistrict = null;
        $scope.selectedLocationTaluk = null;
        $scope.selectedLocationHobli = null;
        $scope.selectedLocationVillage = null;
        $scope.locationPin = '';
        $scope.marketDistrict = '';
    }

    $scope.selectMarketState = function() {
        resetBelowState();
        $scope.marketState = $scope.selectedLocationState ? $scope.selectedLocationState.name : '';
        if (!$scope.selectedLocationState) return;
        $scope.isKarnataka = String($scope.selectedLocationState.code) === '29';
        var url = $scope.isKarnataka ? '/public/locations/karnataka/districts'
            : '/public/locations/districts?state=' + encodeURIComponent($scope.selectedLocationState.code);
        locationRequest(url, function(rows) {
            $scope.locationDistricts = rows;
            var savedDistrict = ($rootScope.currentUser && $rootScope.currentUser.district) || '';
            var match = rows.find(function(row) { return String(row.name || '').toLowerCase() === savedDistrict.toLowerCase(); });
            if (match) {
                $scope.selectedLocationDistrict = match;
                $scope.selectMarketDistrict();
            }
        });
        $scope.loadCropGuide();
    };

    $scope.selectMarketDistrict = function() {
        $scope.locationTaluks = [];
        $scope.locationHoblis = [];
        $scope.locationVillages = [];
        $scope.selectedLocationTaluk = null;
        $scope.selectedLocationHobli = null;
        $scope.selectedLocationVillage = null;
        $scope.locationPin = '';
        $scope.marketDistrict = $scope.selectedLocationDistrict ? $scope.selectedLocationDistrict.name : '';
        if (!$scope.selectedLocationDistrict) return;
        var url = $scope.isKarnataka
            ? '/public/locations/karnataka/taluks?district=' + encodeURIComponent($scope.selectedLocationDistrict.name)
            : '/public/locations/subdistricts?district=' + encodeURIComponent($scope.selectedLocationDistrict.code);
        locationRequest(url, function(rows) { $scope.locationTaluks = rows; });
    };

    $scope.selectMarketTaluk = function() {
        $scope.locationHoblis = [];
        $scope.locationVillages = [];
        $scope.selectedLocationHobli = null;
        $scope.selectedLocationVillage = null;
        $scope.locationPin = '';
        if (!$scope.selectedLocationTaluk) return;
        if ($scope.isKarnataka) {
            var url = '/public/locations/karnataka/hoblis?district=' + encodeURIComponent($scope.selectedLocationDistrict.name)
                + '&taluk=' + encodeURIComponent($scope.selectedLocationTaluk.name);
            locationRequest(url, function(rows) { $scope.locationHoblis = rows; });
        } else {
            locationRequest('/public/locations/villages?subdistrict=' + encodeURIComponent($scope.selectedLocationTaluk.code), function(rows) {
                $scope.locationVillages = rows;
            });
        }
    };

    $scope.selectMarketHobli = function() {
        $scope.locationVillages = [];
        $scope.selectedLocationVillage = null;
        $scope.locationPin = '';
        if (!$scope.selectedLocationHobli) return;
        var url = '/public/locations/karnataka/villages?district=' + encodeURIComponent($scope.selectedLocationDistrict.name)
            + '&taluk=' + encodeURIComponent($scope.selectedLocationTaluk.name)
            + '&hobli=' + encodeURIComponent($scope.selectedLocationHobli.code);
        locationRequest(url, function(rows) { $scope.locationVillages = rows; });
    };

    $scope.selectMarketVillage = function() {
        $scope.locationPin = ($scope.selectedLocationVillage && $scope.selectedLocationVillage.pincode) || '';
    };

    function loadLocations() {
        locationRequest('/public/locations/states', function(rows) {
            $scope.locationStates = rows;
            var savedState = ($rootScope.currentUser && $rootScope.currentUser.state) || '';
            var match = rows.find(function(row) { return String(row.name || '').toLowerCase() === savedState.toLowerCase(); });
            if (match) {
                $scope.selectedLocationState = match;
                $scope.selectMarketState();
            }
        });
    }

    $scope.loadPrices = function() {
        $scope.loadingMarket = true;
        var params = [];
        if ($scope.marketState) params.push('state=' + encodeURIComponent($scope.marketState));
        if ($scope.marketDistrict) params.push('district=' + encodeURIComponent($scope.marketDistrict));
        if ($scope.marketCrop) params.push('commodity=' + encodeURIComponent($scope.marketCrop));
        ApiService.get('/farmer/market/verified-prices' + (params.length ? '?' + params.join('&') : '')).then(function(res) { $scope.staffVerifiedPrices = res.data || []; }, function() { $scope.staffVerifiedPrices = []; });
        ApiService.get('/public/market-prices' + (params.length ? '?' + params.join('&') : '')).then(function(res) {
            $scope.marketData = res.data || $scope.marketData;
        }, function() {
            $scope.marketData.message = 'Could not reach the official market-price service. Try again later.';
        }).finally(function() { $scope.loadingMarket = false; });
    };

    $scope.loadCropGuide = function() {
        $scope.loadingGuide = true;
        var params = [];
        if ($scope.marketState) params.push('state=' + encodeURIComponent($scope.marketState));
        if ($scope.soilType) params.push('soil=' + encodeURIComponent($scope.soilType));
        ApiService.get('/public/crop-guide' + (params.length ? '?' + params.join('&') : '')).then(function(res) {
            $scope.cropGuide = res.data || $scope.cropGuide;
        }, function() {
            $scope.cropGuide.basis = 'Crop guidance is temporarily unavailable.';
        }).finally(function() { $scope.loadingGuide = false; });
    };

    $scope.refreshMarket = function() {
        $scope.loadPrices();
        $scope.loadCropGuide();
    };

    loadLocations();
    $scope.loadPrices();
    $scope.loadCropGuide();
}]);
