app.controller('MarketController', ['$scope', '$rootScope', 'ApiService', function($scope, $rootScope, ApiService) {
    $scope.marketCrop = '';
    $scope.marketState = ($rootScope.currentUser && $rootScope.currentUser.state) || '';
    $scope.marketDistrict = ($rootScope.currentUser && $rootScope.currentUser.district) || '';
    $scope.soilType = '';
    $scope.marketData = { records: [], available: false, configured: false, message: 'Loading official market data…' };
    $scope.cropGuide = { ideas: [], season: '', basis: '' };
    $scope.loadingMarket = false;
    $scope.loadingGuide = false;
    $scope.staffVerifiedPrices = [];
    $scope.states = ['Andhra Pradesh', 'Arunachal Pradesh', 'Assam', 'Bihar', 'Chhattisgarh', 'Goa', 'Gujarat', 'Haryana', 'Himachal Pradesh', 'Jharkhand', 'Karnataka', 'Kerala', 'Madhya Pradesh', 'Maharashtra', 'Manipur', 'Meghalaya', 'Mizoram', 'Nagaland', 'Odisha', 'Punjab', 'Rajasthan', 'Sikkim', 'Tamil Nadu', 'Telangana', 'Tripura', 'Uttar Pradesh', 'Uttarakhand', 'West Bengal'];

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

    $scope.refreshMarket();
}]);
