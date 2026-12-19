app.controller('ReportController', ['$scope', '$rootScope', 'ApiService', 'PageTranslationService', 'INDIAN_LANGUAGES', function($scope, $rootScope, ApiService, pageTranslation, languages) {
    $scope.report = { cropProfitability: [] };
    $scope.searchText = '';
    $scope.farms = [];
    $scope.farmFilter = '';
    $scope.seasonFilter = '';
    $scope.yearFilter = '';
    $scope.years = [];
    var reportChart = null;
    var reportChartLabels = ['Revenue (₹)', 'Expenses (₹)', 'Net Profit (₹)'];

    function setChartLanguage(language) {
        var selected = typeof language === 'string' ? languages.find(function(item) { return item.name === language; }) : language;
        var code = selected ? selected.code : 'en';
        if (code === 'en') {
            reportChartLabels = ['Revenue (₹)', 'Expenses (₹)', 'Net Profit (₹)'];
            if (reportChart) {
                reportChart.data.datasets.forEach(function(dataset, index) { dataset.label = reportChartLabels[index]; });
                reportChart.update();
            }
            return;
        }
        pageTranslation.translate(code, ['Revenue (₹)', 'Expenses (₹)', 'Net Profit (₹)']).then(function(response) {
            reportChartLabels = response.data.translations || reportChartLabels;
            if (reportChart) {
                reportChart.data.datasets.forEach(function(dataset, index) { dataset.label = reportChartLabels[index] || dataset.label; });
                reportChart.update();
            }
        }).catch(angular.noop);
    }
    var stopChartLanguage = $rootScope.$on('sk-language-changed', function(event, language) { setChartLanguage(language); });
    $scope.$on('$destroy', stopChartLanguage);
    setChartLanguage(localStorage.getItem('sk_language') || ($rootScope.currentUser && $rootScope.currentUser.preferredLanguage) || 'English');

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
            reportChart = new Chart(canvas, {
                type: 'bar',
                data: {
                    labels: years.map(function(y) { return y.year; }),
                    datasets: [
                        { label: reportChartLabels[0], data: years.map(function(y) { return y.totalIncome; }), backgroundColor: '#43a047' },
                        { label: reportChartLabels[1], data: years.map(function(y) { return y.totalExpenses; }), backgroundColor: '#f9a825' },
                        { label: reportChartLabels[2], data: years.map(function(y) { return y.netProfit; }), type: 'line', borderColor: '#1565c0', backgroundColor: '#1565c0', tension: 0.25 }
                    ]
                },
                options: { responsive: true, plugins: { legend: { position: 'bottom' } }, scales: { y: { beginAtZero: true } } }
            });
        }, 100);
    }
}]);
