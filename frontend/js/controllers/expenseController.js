app.controller('ExpenseController', ['$scope', 'ApiService', function($scope, ApiService) {
    $scope.expenses = [];
    $scope.crops = [];
    $scope.categories = [];
    $scope.filterCropId = '';
    $scope.filterCategoryId = '';
    $scope.dateFrom = '';
    $scope.dateTo = '';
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
        if ($scope.filterCropId && String(e.cropRecord && e.cropRecord.id) !== String($scope.filterCropId)) return false;
        if ($scope.filterCategoryId && String(e.category && e.category.id) !== String($scope.filterCategoryId)) return false;
        var date = String(e.expenseDate || '').slice(0, 10);
        var dateFrom = $scope.dateFrom instanceof Date ? localDate($scope.dateFrom) : String($scope.dateFrom || '').slice(0, 10);
        var dateTo = $scope.dateTo instanceof Date ? localDate($scope.dateTo) : String($scope.dateTo || '').slice(0, 10);
        if (dateFrom && date < dateFrom) return false;
        if (dateTo && date > dateTo) return false;
        if (!$scope.searchText) return true;
        var q = $scope.searchText.toLowerCase();
        var cropName = e.cropRecord ? e.cropRecord.cropName : '';
        var catName = e.category ? e.category.name : '';
        var hay = [e.expenseDate, cropName, catName, e.title, e.paymentMode, e.amount].join(' ').toLowerCase();
        return hay.indexOf(q) !== -1;
    };

    $scope.clearFilters = function() {
        $scope.filterCropId = '';
        $scope.filterCategoryId = '';
        $scope.dateFrom = '';
        $scope.dateTo = '';
        $scope.searchText = '';
        loadData();
    };

    $scope.addExpense = function() {
        $scope.message = '';
        $scope.error = '';
        var payload = {
            id: $scope.form.id,
            cropRecordId: $scope.form.cropRecordId,
            categoryId: $scope.form.categoryId,
            title: $scope.form.title,
            amount: $scope.form.amount,
            expenseDate: toIsoDate($scope.form.expenseDate),
            paymentMode: $scope.form.paymentMode || 'Cash',
            notes: $scope.form.notes || ''
        };
        var saving = payload.id ? ApiService.put('/expenses/' + payload.id, payload) : ApiService.post('/expenses', payload);
        saving.then(function() {
            $scope.message = payload.id ? 'Expense updated successfully.' : 'Expense recorded successfully!';
            $scope.form = { paymentMode: 'Cash', expenseDate: new Date() };
            loadData();
        }, function(err) {
            $scope.error = (err.data && err.data.error) ? err.data.error : 'Failed to save expense.';
        });
    };

    $scope.editExpense = function(expense) {
        $scope.form = { id: expense.id, cropRecordId: expense.cropRecord.id, categoryId: expense.category.id,
            title: expense.title, amount: Number(expense.amount), expenseDate: new Date(String(expense.expenseDate).slice(0, 10) + 'T00:00:00'),
            paymentMode: expense.paymentMode || 'Cash', notes: expense.notes || '' };
        window.scrollTo({ top: 0, behavior: 'smooth' });
    };

    $scope.cancelEdit = function() { $scope.form = { paymentMode: 'Cash', expenseDate: new Date() }; };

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

    function localDate(value) {
        var year = value.getFullYear();
        var month = String(value.getMonth() + 1).padStart(2, '0');
        var day = String(value.getDate()).padStart(2, '0');
        return year + '-' + month + '-' + day;
    }
}]);
