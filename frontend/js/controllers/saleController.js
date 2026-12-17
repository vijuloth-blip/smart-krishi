app.controller('SaleController', ['$scope', 'ApiService', function($scope, ApiService) {
    $scope.sales = [];
    $scope.crops = [];
    $scope.searchText = '';
    $scope.form = { unit: 'Quintal', saleDate: new Date() };
    $scope.message = '';
    $scope.error = '';

    function toIsoDate(val) {
        if (!val) return null;
        if (val instanceof Date && !isNaN(val.getTime())) {
            var y = val.getFullYear();
            var m = String(val.getMonth() + 1).padStart(2, '0');
            var d = String(val.getDate()).padStart(2, '0');
            return y + '-' + m + '-' + d;
        }
        return String(val).slice(0, 10);
    }

    function loadSales() {
        ApiService.get('/sales').then(function(res) { $scope.sales = res.data; });
    }
    ApiService.get('/crops').then(function(res) { $scope.crops = res.data; });
    loadSales();

    $scope.filterSale = function(s) {
        if (!$scope.searchText) return true;
        var q = $scope.searchText.toLowerCase();
        var cropName = s.cropRecord ? s.cropRecord.cropName : '';
        var hay = [s.saleDate, cropName, s.buyerOrMandi, s.unit, s.notes, s.totalAmount].join(' ').toLowerCase();
        return hay.indexOf(q) !== -1;
    };

    $scope.addSale = function() {
        $scope.message = '';
        $scope.error = '';
        var payload = {
            cropRecordId: $scope.form.cropRecordId,
            saleDate: toIsoDate($scope.form.saleDate),
            quantity: $scope.form.quantity,
            unit: $scope.form.unit || 'Quintal',
            pricePerUnit: $scope.form.pricePerUnit,
            buyerOrMandi: $scope.form.buyerOrMandi || 'Local APMC Mandi',
            notes: $scope.form.notes || ''
        };
        ApiService.post('/sales', payload).then(function() {
            $scope.message = 'Crop sale income recorded!';
            $scope.form = { unit: 'Quintal', saleDate: new Date() };
            loadSales();
        }, function(err) {
            $scope.error = (err.data && err.data.error) ? err.data.error : 'Failed to record sale.';
        });
    };

    $scope.deleteSale = function(id) {
        if (confirm('Delete this sale record?')) {
            ApiService.delete('/sales/' + id).then(function() { loadSales(); });
        }
    };

    $scope.totalIncome = function() {
        return $scope.sales
            .filter($scope.filterSale)
            .reduce(function(sum, s) { return sum + Number(s.totalAmount || 0); }, 0);
    };
}]);