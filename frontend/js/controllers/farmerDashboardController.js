app.controller('FarmerDashboardController', ['$scope', 'ApiService', '$timeout', '$location',
function($scope, ApiService, $timeout, $location) {
    $scope.data = { cropProfitability: [], yearlyPerformance: [] };
    $scope.summary = { totalIncome: 0, totalExpenses: 0, netProfit: 0, netMargin: 0 };
    $scope.summaryYearsCount = '3';
    $scope.summaryChartYears = [];
    $scope.activeCrops = [];
    $scope.activeAcreage = 0;
    $scope.marketHighlights = [];
    $scope.marketFeedAvailable = false;
    $scope.marketFeedMessage = 'Official daily mandi prices are not configured yet.';
    var performanceChart = null;

    $scope.requestForm = { requestType: 'PRESENT', priority: 'NORMAL' };
    $scope.farmerRequests = [];
    $scope.farmerAdvisories = [];
    $scope.error = '';
    $scope.message = '';
    if ($location.path() === '/farmer/requests') {
        ApiService.get('/farmer/requests').then(function(res) { $scope.farmerRequests = res.data || []; }, function(err) { $scope.error = err.data && err.data.error || 'Could not load your requests.'; });
        ApiService.get('/crops').then(function(res) { $scope.farmerCrops = res.data || []; });
    }
    if ($location.path() === '/farmer/schemes') {
        ApiService.get('/farmer/advisories').then(function(res) { $scope.farmerAdvisories = res.data || []; }, function(err) { $scope.error = err.data && err.data.error || 'Could not load advisories.'; });
    }
    $scope.submitFarmerRequest = function() {
        $scope.error = ''; $scope.message = ''; $scope.loading = true;
        ApiService.post('/farmer/requests', $scope.requestForm).then(function(res) {
            $scope.message = 'Request submitted for staff review.'; $scope.farmerRequests.unshift(res.data); $scope.requestForm = { requestType: 'PRESENT', priority: 'NORMAL' };
        }, function(err) { $scope.error = err.data && err.data.error || 'Request could not be submitted.'; }).finally(function() { $scope.loading = false; });
    };

    ApiService.get('/public/market-prices').then(function(res) {
        var feed = res.data || {};
        $scope.marketFeedAvailable = !!feed.available;
        $scope.marketFeedMessage = feed.message || $scope.marketFeedMessage;
        $scope.marketHighlights = (feed.records || []).slice(0, 4).map(function(row) {
            return {
                crop: row.commodity,
                icon: $scope.cropEmoji(row.commodity),
                note: '₹' + (row.modal_price || '—') + ' / qtl · ₹' + (row.modal_price_per_kg || '—') + ' / kg · ' + (row.market || row.district || row.state)
            };
        });
    });

    ApiService.get('/dashboard/farmer').then(function(res) {
        $scope.data = res.data || $scope.data;
        $scope.data.cropProfitability = $scope.data.cropProfitability || [];
        $scope.data.yearlyPerformance = $scope.data.yearlyPerformance || [];
        $scope.activeCrops = $scope.data.cropProfitability.filter(function(crop) {
            return !['SOLD', 'HARVESTED'].includes(String(crop.status || '').toUpperCase());
        });
        $scope.activeAcreage = $scope.activeCrops.reduce(function(total, crop) {
            return total + Number(crop.areaAcres || 0);
        }, 0);
        $scope.updateFinancialSummary();
    });

    $scope.updateFinancialSummary = function() {
        var allYears = $scope.data.yearlyPerformance || [];
        var count = Number($scope.summaryYearsCount || 3);
        $scope.summaryChartYears = allYears.slice(-count);
        var totals = $scope.summaryChartYears.reduce(function(acc, year) {
            acc.income += Number(year.totalIncome || 0);
            acc.expenses += Number(year.totalExpenses || 0);
            acc.profit += Number(year.netProfit || 0);
            return acc;
        }, { income: 0, expenses: 0, profit: 0 });
        var firstYear = $scope.summaryChartYears[0];
        var lastYear = $scope.summaryChartYears[$scope.summaryChartYears.length - 1];
        $scope.summary = {
            totalIncome: totals.income,
            totalExpenses: totals.expenses,
            netProfit: totals.profit,
            netMargin: totals.income ? totals.profit * 100 / totals.income : 0,
            rangeLabel: firstYear && lastYear ? firstYear.year + '–' + lastYear.year : 'No yearly records'
        };
        $timeout(renderFinancialChart, 100);
    };

    $scope.barHeight = function(value, years) {
        var max = Math.max.apply(null, (years || []).map(function(y) { return Math.max(Number(y.totalIncome || 0), Number(y.totalExpenses || 0)); }).concat([1]));
        return Math.max(4, Number(value || 0) * 100 / max);
    };

    $scope.cropEmoji = function(name) {
        var crop = String(name || '').toLowerCase();
        if (crop.indexOf('paddy') !== -1 || crop.indexOf('rice') !== -1) return '🌾';
        if (crop.indexOf('cotton') !== -1) return '☁️';
        if (crop.indexOf('maize') !== -1) return '🌽';
        if (crop.indexOf('onion') !== -1) return '🧅';
        if (crop.indexOf('tomato') !== -1) return '🍅';
        return '🌱';
    };

    function renderFinancialChart() {
        var canvas = document.getElementById('yearlyPerformanceChart');
        if (!canvas || !window.Chart || !$scope.summaryChartYears.length) return;
        if (performanceChart) performanceChart.destroy();
        performanceChart = new Chart(canvas, {
            type: 'bar',
            data: {
                labels: $scope.summaryChartYears.map(function(y) { return y.year; }),
                datasets: [
                    { label: 'Revenue (₹)', data: $scope.summaryChartYears.map(function(y) { return y.totalIncome; }), backgroundColor: '#2c9b50', borderRadius: 5 },
                    { label: 'Expenses (₹)', data: $scope.summaryChartYears.map(function(y) { return y.totalExpenses; }), backgroundColor: '#f3bd48', borderRadius: 5 },
                    { label: 'Net Profit (₹)', data: $scope.summaryChartYears.map(function(y) { return y.netProfit; }), type: 'line', borderColor: '#3977ba', backgroundColor: '#3977ba', tension: 0.25 }
                ]
            },
            options: { responsive: true, maintainAspectRatio: true, plugins: { legend: { display: false } }, scales: { y: { beginAtZero: true, grid: { color: '#edf1eb' } }, x: { grid: { display: false } } } }
        });
    }
}]);
