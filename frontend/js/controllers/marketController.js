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
    $scope.showHobli = false;
    $scope.soilType = '';
    $scope.marketData = { records: [], available: false, configured: false, message: 'Loading official market data…' };
    $scope.cropGuide = { ideas: [], season: '', basis: '' };
    $scope.loadingMarket = false;
    $scope.localPricesSubmitted = false;
    $scope.loadingGuide = false;
    $scope.staffVerifiedPrices = [];

    function locationRequest(url, onSuccess, onError) {
        $scope.locationLoading = true;
        $scope.locationError = '';
        ApiService.get(url).then(function(res) {
            onSuccess((res.data && res.data.data) || []);
        }, function() {
            if (onError) onError();
            else $scope.locationError = 'The location directory is unavailable right now. You can still search prices by state and district.';
        }).finally(function() { $scope.locationLoading = false; });
    }

    function loadLgdVillages(message) {
        $scope.showHobli = false;
        $scope.locationHoblis = [];
        if (!$scope.selectedLocationTaluk) return;
        var url = '/public/locations/villages?subdistrict=' + encodeURIComponent($scope.selectedLocationTaluk.code);
        locationRequest(url, function(rows) {
            $scope.locationVillages = rows;
            if (message) $scope.locationError = message;
        });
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
        $scope.showHobli = false;
        $scope.marketDistrict = '';
    }

    $scope.selectMarketState = function() {
        resetBelowState();
        $scope.marketState = $scope.selectedLocationState ? $scope.selectedLocationState.name : '';
        if (!$scope.selectedLocationState) return;
        $scope.isKarnataka = String($scope.selectedLocationState.code) === '29';
        var url = '/public/locations/districts?state=' + encodeURIComponent($scope.selectedLocationState.code);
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
        $scope.showHobli = false;
        $scope.marketDistrict = $scope.selectedLocationDistrict ? $scope.selectedLocationDistrict.name : '';
        if (!$scope.selectedLocationDistrict) return;
        var url = '/public/locations/subdistricts?district=' + encodeURIComponent($scope.selectedLocationDistrict.code);
        locationRequest(url, function(rows) { $scope.locationTaluks = rows; });
    };

    $scope.selectMarketTaluk = function() {
        $scope.locationHoblis = [];
        $scope.locationVillages = [];
        $scope.selectedLocationHobli = null;
        $scope.selectedLocationVillage = null;
        $scope.locationPin = '';
        $scope.showHobli = false;
        if (!$scope.selectedLocationTaluk) return;
        if ($scope.isKarnataka) {
            var url = '/public/locations/karnataka/hoblis?district=' + encodeURIComponent($scope.selectedLocationDistrict.name)
                + '&taluk=' + encodeURIComponent($scope.selectedLocationTaluk.name);
            locationRequest(url, function(rows) {
                if (rows.length) {
                    $scope.locationHoblis = rows;
                    $scope.showHobli = true;
                } else {
                    loadLgdVillages('Hobli names are unavailable for this taluk; showing its villages and PIN codes instead.');
                }
            }, function() {
                loadLgdVillages('Hobli names are unavailable right now; showing villages and PIN codes by taluk.');
            });
        } else {
            loadLgdVillages();
        }
    };

    $scope.selectMarketHobli = function() {
        $scope.locationVillages = [];
        $scope.selectedLocationVillage = null;
        $scope.locationPin = '';
        if (!$scope.selectedLocationHobli) {
            loadLgdVillages();
            return;
        }
        var url = '/public/locations/karnataka/villages?district=' + encodeURIComponent($scope.selectedLocationDistrict.name)
            + '&taluk=' + encodeURIComponent($scope.selectedLocationTaluk.name)
            + '&hobli=' + encodeURIComponent($scope.selectedLocationHobli.code);
        locationRequest(url, function(rows) {
            if (rows.length) $scope.locationVillages = rows;
            else loadLgdVillages('Village names for this hobli are unavailable; showing villages and PIN codes by taluk.');
        }, function() {
            loadLgdVillages('Village names for this hobli are unavailable right now; showing villages and PIN codes by taluk.');
        });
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

    $scope.loadPrices = function(options) {
        options = options || {};
        $scope.loadingMarket = true;
        var params = [];
        if ($scope.marketState) params.push('state=' + encodeURIComponent($scope.marketState));
        if ($scope.marketDistrict) params.push('district=' + encodeURIComponent($scope.marketDistrict));
        if ($scope.marketCrop) params.push('commodity=' + encodeURIComponent($scope.marketCrop));
        if (options.allCommodities) params.push('all=true');
        ApiService.get('/farmer/market/verified-prices' + (params.length ? '?' + params.join('&') : '')).then(function(res) { $scope.staffVerifiedPrices = res.data || []; }, function() { $scope.staffVerifiedPrices = []; });
        ApiService.get('/public/market-prices' + (params.length ? '?' + params.join('&') : '')).then(function(res) {
            $scope.marketData = res.data || $scope.marketData;
        }, function() {
            $scope.marketData.message = 'Could not reach the official market-price service. Try again later.';
        }).finally(function() { $scope.loadingMarket = false; });
    };

    $scope.submitLocalPrices = function() {
        if (!$scope.selectedLocationState || !$scope.selectedLocationDistrict) {
            $scope.locationError = 'Choose a state and district, then submit to view local mandi prices.';
            return;
        }
        $scope.locationError = '';
        $scope.marketState = $scope.selectedLocationState.name;
        $scope.marketDistrict = $scope.selectedLocationDistrict.name;
        $scope.marketCrop = '';
        $scope.localPricesSubmitted = true;
        $scope.loadPrices({ allCommodities: true });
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
