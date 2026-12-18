app.controller('ReportController', ['$scope', 'ApiService', function($scope, ApiService) {
    $scope.report = { cropProfitability: [] };
    $scope.searchText = '';
    $scope.farms = [];
    $scope.farmFilter = '';
    $scope.seasonFilter = '';
    $scope.yearFilter = '';
    $scope.years = [];

    ApiService.get('/dashboard/farmer').then(function(res) {
        $scope.report = res.data;
        var seen = {};
        $scope.years = ($scope.report.cropProfitability || []).map(function(r) { return String(r.year || ''); })
            .filter(function(year) { if (!year || seen[year]) return false; seen[year] = true; return true; })
            .sort().reverse();
        renderYearlyChart($scope.report.yearlyPerformance || []);
    });
    ApiService.get('/farms').then(function(res) { $scope.farms = res.data; });

    $scope.filterReport = function(r) {
        if ($scope.farmFilter && String(r.farmId) !== String($scope.farmFilter)) return false;
        if ($scope.seasonFilter && r.season !== $scope.seasonFilter) return false;
        if ($scope.yearFilter && String(r.year) !== String($scope.yearFilter)) return false;
        if (!$scope.searchText) return true;
        var q = $scope.searchText.toLowerCase();
        var hay = [r.cropName, r.farmName, r.season, r.status, r.year].join(' ').toLowerCase();
        return hay.indexOf(q) !== -1;
    };

    $scope.clearFilters = function() {
        $scope.searchText = '';
        $scope.farmFilter = '';
        $scope.seasonFilter = '';
        $scope.yearFilter = '';
    };

    $scope.printReport = function() { window.print(); };

    function renderYearlyChart(years) {
        if (!years.length) return;
        setTimeout(function() {
            var canvas = document.getElementById('reportYearlyChart');
            if (!canvas) return;
            new Chart(canvas, {
                type: 'bar',
                data: {
                    labels: years.map(function(y) { return y.year; }),
                    datasets: [
                        { label: 'Revenue (₹)', data: years.map(function(y) { return y.totalIncome; }), backgroundColor: '#43a047' },
                        { label: 'Expenses (₹)', data: years.map(function(y) { return y.totalExpenses; }), backgroundColor: '#f9a825' },
                        { label: 'Net Profit (₹)', data: years.map(function(y) { return y.netProfit; }), type: 'line', borderColor: '#1565c0', backgroundColor: '#1565c0', tension: 0.25 }
                    ]
                },
                options: { responsive: true, plugins: { legend: { position: 'bottom' } }, scales: { y: { beginAtZero: true } } }
            });
        }, 100);
    }
}]);
