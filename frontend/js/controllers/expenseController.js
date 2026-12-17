app.controller('ExpenseController', ['$scope', 'ApiService', function($scope, ApiService) {
    $scope.expenses = [];
    $scope.crops = [];
    $scope.categories = [];
    $scope.filterCropId = '';
    $scope.searchText = '';
    $scope.form = { paymentMode: 'Cash', expenseDate: new Date() };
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

    function loadData() {
        var url = $scope.filterCropId ? '/expenses?cropId=' + $scope.filterCropId : '/expenses';
        ApiService.get(url).then(function(res) { $scope.expenses = res.data; });
    }
    ApiService.get('/crops').then(function(res) { $scope.crops = res.data; });
    ApiService.get('/expenses/categories').then(function(res) { $scope.categories = res.data; });
    loadData();

    $scope.filterChanged = function() { loadData(); };

    $scope.filterExpense = function(e) {
        if (!$scope.searchText) return true;
        var q = $scope.searchText.toLowerCase();
        var cropName = e.cropRecord ? e.cropRecord.cropName : '';
        var catName = e.category ? e.category.name : '';
        var hay = [e.expenseDate, cropName, catName, e.title, e.paymentMode, e.amount].join(' ').toLowerCase();
        return hay.indexOf(q) !== -1;
    };

    $scope.addExpense = function() {
        $scope.message = '';
        $scope.error = '';
        var payload = {
            cropRecordId: $scope.form.cropRecordId,
            categoryId: $scope.form.categoryId,
            title: $scope.form.title,
            amount: $scope.form.amount,
            expenseDate: toIsoDate($scope.form.expenseDate),
            paymentMode: $scope.form.paymentMode || 'Cash',
            notes: $scope.form.notes || ''
        };
        ApiService.post('/expenses', payload).then(function() {
            $scope.message = 'Expense recorded successfully!';
            $scope.form = { paymentMode: 'Cash', expenseDate: new Date() };
            loadData();
        }, function(err) {
            $scope.error = (err.data && err.data.error) ? err.data.error : 'Failed to save expense.';
        });
    };

    $scope.deleteExpense = function(id) {
        if (confirm('Delete this expense entry?')) {
            ApiService.delete('/expenses/' + id).then(function() { loadData(); });
        }
    };

    $scope.totalShown = function() {
        return $scope.expenses
            .filter($scope.filterExpense)
            .reduce(function(sum, e) { return sum + Number(e.amount || 0); }, 0);
    };
}]);