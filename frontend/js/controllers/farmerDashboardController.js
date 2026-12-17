app.controller('FarmerDashboardController', ['$scope', 'ApiService', '$timeout',
function($scope, ApiService, $timeout) {
    $scope.data = { cropProfitability: [], expenseByCategory: [] };
    $scope.loading = true;
    $scope.searchText = '';

    ApiService.get('/dashboard/farmer').then(function(res) {
        $scope.data = res.data;
        $scope.loading = false;
        $timeout(function() {
            renderCharts(res.data);
        }, 100);
    });

    $scope.filterCropOverview = function(item) {
        if (!$scope.searchText) return true;
        var q = $scope.searchText.toLowerCase();
        return ((item.cropName || '') + ' ' + (item.farmName || '') + ' ' + (item.season || '') + ' ' + (item.status || ''))
            .toLowerCase().indexOf(q) !== -1;
    };

    function renderCharts(d) {
        var expCtx = document.getElementById('expenseChart');
        if (expCtx && d.expenseByCategory && d.expenseByCategory.length > 0) {
            new Chart(expCtx, {
                type: 'doughnut',
                data: {
                    labels: d.expenseByCategory.map(function(x) { return x.category; }),
                    datasets: [{
                        data: d.expenseByCategory.map(function(x) { return x.amount; }),
                        backgroundColor: ['#2e7d32', '#f9a825', '#1565c0', '#c62828', '#6a1b9a', '#00838f', '#ef6c00']
                    }]
                },
                options: { responsive: true, plugins: { legend: { position: 'bottom' } } }
            });
        }

        var plCtx = document.getElementById('cropProfitChart');
        if (plCtx && d.cropProfitability && d.cropProfitability.length > 0) {
            new Chart(plCtx, {
                type: 'bar',
                data: {
                    labels: d.cropProfitability.map(function(x) { return x.cropName; }),
                    datasets: [
                        { label: 'Expense (Rs)', data: d.cropProfitability.map(function(x) { return x.totalExpense; }), backgroundColor: '#ef5350' },
                        { label: 'Income (Rs)', data: d.cropProfitability.map(function(x) { return x.totalIncome; }), backgroundColor: '#43a047' }
                    ]
                },
                options: { responsive: true, plugins: { legend: { position: 'bottom' } } }
            });
        }
    }
}]);
