app.controller('MarketController', ['$scope', '$rootScope', function($scope, $rootScope) {
    $scope.marketCrop = '';
    $scope.marketLocation = '';
    $scope.marketConnected = false;
    $scope.marketCrops = [
        { name: 'Ragi', category: 'Millet', tag: 'Climate-resilient' },
        { name: 'Jowar', category: 'Millet', tag: 'Dryland grain' },
        { name: 'Tur', category: 'Pulse', tag: 'Pulse crop' },
        { name: 'Turmeric', category: 'High-value spice', tag: 'Storable crop' },
        { name: 'Basmati Rice', category: 'Specialty grain', tag: 'Premium grain' },
        { name: 'Pomegranate', category: 'Horticulture', tag: 'Fruit crop' },
        { name: 'Ashwagandha', category: 'Medicinal & aromatic', tag: 'Specialty crop' }
    ];
    $scope.marketCategories = ['Millets', 'Spices', 'Pulses & Oilseeds', 'Specialty Grains', 'Horticulture', 'Medicinal & Aromatic'];

    $scope.marketLocation = $rootScope.currentUser.district || '';

    $scope.clearMarketFilters = function() {
        $scope.marketCrop = '';
    };
}]);
