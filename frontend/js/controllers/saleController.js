app.controller('SaleController', ['$scope', 'ApiService', function($scope, ApiService) {
    $scope.sales = [];
    $scope.crops = [];
    $scope.searchText = '';
    $scope.cropFilter = '';
    $scope.yearFilter = '';
    $scope.paymentFilter = '';
    $scope.years = [];
    $scope.form = { unit: 'Quintal', paymentStatus: 'PENDING', saleDate: new Date() };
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
        ApiService.get('/sales').then(function(res) {
            $scope.sales = res.data;
            var seen = {};
            $scope.years = $scope.sales.map(function(s) { return String(s.saleDate || '').slice(0, 4); })
                .filter(function(year) { if (!year || seen[year]) return false; seen[year] = true; return true; })
                .sort().reverse();
        });
    }
    ApiService.get('/crops').then(function(res) { $scope.crops = res.data; });
    loadSales();

    $scope.filterSale = function(s) {
        if ($scope.cropFilter && String(s.cropRecord && s.cropRecord.id) !== String($scope.cropFilter)) return false;
        if ($scope.yearFilter && String(s.saleDate || '').slice(0, 4) !== String($scope.yearFilter)) return false;
        if ($scope.paymentFilter && String(s.paymentStatus || 'PENDING').toUpperCase() !== $scope.paymentFilter) return false;
        if (!$scope.searchText) return true;
        var q = $scope.searchText.toLowerCase();
        var cropName = s.cropRecord ? s.cropRecord.cropName : '';
        var hay = [s.saleDate, cropName, s.buyerOrMandi, s.qualityGrade, s.paymentStatus, s.unit, s.notes, s.totalAmount].join(' ').toLowerCase();
        return hay.indexOf(q) !== -1;
    };

    $scope.clearFilters = function() {
        $scope.cropFilter = '';
        $scope.yearFilter = '';
        $scope.paymentFilter = '';
        $scope.searchText = '';
    };

    $scope.updatePaymentStatus = function(s) {
        ApiService.patch('/sales/' + s.id + '/payment-status', { paymentStatus: s.paymentStatus }).then(function(res) {
            s.paymentStatus = res.data.paymentStatus;
            $scope.message = 'Sale payment status updated.';
        }, function(err) {
            $scope.error = (err.data && err.data.error) ? err.data.error : 'Could not update payment status.';
            loadSales();
        });
    };

    $scope.addSale = function() {
        $scope.message = '';
        $scope.error = '';
        var payload = {
            id: $scope.form.id,
            cropRecordId: $scope.form.cropRecordId,
            saleDate: toIsoDate($scope.form.saleDate),
            quantity: $scope.form.quantity,
            unit: $scope.form.unit || 'Quintal',
            pricePerUnit: $scope.form.pricePerUnit,
            buyerOrMandi: $scope.form.buyerOrMandi || 'Local APMC Mandi',
            qualityGrade: $scope.form.qualityGrade || '',
            paymentStatus: $scope.form.paymentStatus || 'PENDING',
            notes: $scope.form.notes || ''
        };
        var saving = payload.id ? ApiService.put('/sales/' + payload.id, payload) : ApiService.post('/sales', payload);
        saving.then(function() {
            $scope.message = payload.id ? 'Sale record updated.' : 'Crop sale income recorded!';
            $scope.form = { unit: 'Quintal', paymentStatus: 'PENDING', saleDate: new Date() };
            loadSales();
        }, function(err) {
            $scope.error = (err.data && err.data.error) ? err.data.error : 'Failed to record sale.';
        });
    };

    $scope.editSale = function(sale) {
        $scope.form = { id: sale.id, cropRecordId: sale.cropRecord.id,
            saleDate: new Date(String(sale.saleDate).slice(0, 10) + 'T00:00:00'), quantity: Number(sale.quantity),
            unit: sale.unit, pricePerUnit: Number(sale.pricePerUnit), buyerOrMandi: sale.buyerOrMandi || '',
            qualityGrade: sale.qualityGrade || '', paymentStatus: sale.paymentStatus || 'PENDING', notes: sale.notes || '' };
        window.scrollTo({ top: 0, behavior: 'smooth' });
    };

    $scope.cancelEdit = function() { $scope.form = { unit: 'Quintal', paymentStatus: 'PENDING', saleDate: new Date() }; };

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
