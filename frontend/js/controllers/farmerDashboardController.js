app.controller('FarmerDashboardController', ['$scope', 'ApiService', '$timeout',
function($scope, ApiService, $timeout) {
    $scope.data = { cropProfitability: [], expenseByCategory: [] };
    $scope.loading = true;
    $scope.searchText = '';
    $scope.overviewFarm = '';
    $scope.overviewSeason = '';
    $scope.overviewYear = '';
    $scope.overviewYears = [];
    $scope.farms = [];

    ApiService.get('/farms').then(function(res) { $scope.farms = res.data; });

    ApiService.get('/dashboard/farmer').then(function(res) {
        $scope.data = res.data;
        $scope.overviewYears = (res.data.yearlyPerformance || []).map(function(y) { return String(y.year); }).reverse();
        $scope.overviewYear = $scope.overviewYears[0] || '';
        $scope.loading = false;
        $timeout(function() {
            renderCharts(res.data);
        }, 100);
    });

    $scope.filterCropOverview = function(item) {
        if ($scope.overviewFarm && String(item.farmId) !== String($scope.overviewFarm)) return false;
        if ($scope.overviewSeason && item.season !== $scope.overviewSeason) return false;
        if ($scope.overviewYear && String(item.year) !== String($scope.overviewYear)) return false;
        if (!$scope.searchText) return true;
        var q = $scope.searchText.toLowerCase();
        return ((item.cropName || '') + ' ' + (item.farmName || '') + ' ' + (item.season || '') + ' ' + (item.status || ''))
            .toLowerCase().indexOf(q) !== -1;
    };

    $scope.clearOverviewFilters = function() {
        $scope.searchText = '';
        $scope.overviewFarm = '';
        $scope.overviewSeason = '';
        $scope.overviewYear = '';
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

        var yearCtx = document.getElementById('yearlyPerformanceChart');
        if (yearCtx && d.yearlyPerformance && d.yearlyPerformance.length > 0) {
            new Chart(yearCtx, {
                type: 'bar',
                data: {
                    labels: d.yearlyPerformance.map(function(x) { return x.year; }),
                    datasets: [
                        { label: 'Revenue (₹)', data: d.yearlyPerformance.map(function(x) { return x.totalIncome; }), backgroundColor: '#43a047' },
                        { label: 'Expenses (₹)', data: d.yearlyPerformance.map(function(x) { return x.totalExpenses; }), backgroundColor: '#f9a825' },
                        { label: 'Net Profit (₹)', data: d.yearlyPerformance.map(function(x) { return x.netProfit; }), type: 'line', borderColor: '#1565c0', backgroundColor: '#1565c0', tension: 0.25 }
                    ]
                },
                options: { responsive: true, plugins: { legend: { position: 'bottom' } }, scales: { y: { beginAtZero: true } } }
            });
        }
    }
}]);
