app.controller('AdminController', ['$scope', '$location', '$window', 'ApiService', function($scope, $location, $window, ApiService) {
    $scope.stats = {}; $scope.farmers = []; $scope.activities = []; $scope.staff = [];
    $scope.records = []; $scope.requests = []; $scope.futurePlans = []; $scope.advisories = []; $scope.error = ''; $scope.message = '';
    $scope.farmerFilter = { search: '', status: 'ACTIVE', kycStatus: '', state: '', district: '' }; $scope.requestFilter = {};
    $scope.recordTab = 'crops'; $scope.advisoryForm = { category:'', language:'English' };
    function fail(err) { $scope.error = err && err.data && err.data.error ? err.data.error : 'Could not load this section. Please try again.'; }
    function done(message) { $scope.error=''; $scope.message=message; }
    function refreshFarmers() {
        var url = $scope.farmerFilter.status === 'DELETED' ? '/admin/farmers/deleted' : '/admin/farmers';
        ApiService.get(url).then(function(res){$scope.farmers=res.data||[];$scope.farmerStates=Array.from(new Set($scope.farmers.map(function(f){return f.state;}).filter(Boolean))).sort();$scope.farmerDistricts=Array.from(new Set($scope.farmers.map(function(f){return f.district;}).filter(Boolean))).sort();},fail);
    }
    $scope.refreshFarmers=refreshFarmers;
    $scope.editFarmer=function(f){$scope.editingFarmer=angular.copy(f);$scope.editingFarmer.password='';$scope.error='';$scope.message='';};
    $scope.cancelFarmerEdit=function(){$scope.editingFarmer=null;};
    $scope.saveFarmer=function(){var f=angular.copy($scope.editingFarmer);ApiService.put('/admin/farmers/'+f.id,f).then(function(){$scope.editingFarmer=null;done('Farmer profile updated.');refreshFarmers();},fail);};
    $scope.setKyc=function(f){ApiService.patch('/admin/farmers/'+f.id+'/kyc-status',{status:f.kycStatus}).then(function(){done('KYC status updated.');},fail);};
    $scope.toggleFarmer=function(f){ApiService.patch('/admin/farmers/'+f.id+'/toggle-status').then(function(){done('Farmer account status updated.');refreshFarmers();},fail);};
    $scope.removeFarmer=function(f){if(!$window.confirm('Temporarily delete '+f.fullName+"'s account? You can restore it later."))return;ApiService.patch('/admin/farmers/'+f.id+'/soft-delete').then(function(){done('Farmer account moved to deleted accounts.');refreshFarmers();},fail);};
    $scope.restoreFarmer=function(f){ApiService.patch('/admin/farmers/'+f.id+'/restore').then(function(){done('Farmer account restored.');refreshFarmers();},fail);};
    $scope.reviewRequest=function(r){ApiService.patch('/admin/requests/'+r.id,{status:r.nextStatus||'IN_PROGRESS',response:r.nextResponse||''}).then(function(){done('Request review saved.');loadRequests();},fail);};
    function loadRequests(){ApiService.get('/admin/requests').then(function(res){$scope.requests=res.data||[];},fail);}
    function loadFuturePlans(){ApiService.get('/admin/future-plans').then(function(res){$scope.futurePlans=res.data||[];},fail);}
    $scope.reviewStorageRequest=function(request){ApiService.patch('/admin/future-plans/storage-requests/'+request.id,{status:request.nextStatus||'IN_REVIEW',response:request.nextResponse||''}).then(function(){done('Cold-storage request review saved.');loadFuturePlans();},fail);};
    function loadAdvisories(){ApiService.get('/admin/advisories').then(function(res){$scope.advisories=res.data||[];},fail);}
    $scope.createAdvisory=function(){var payload=angular.copy($scope.advisoryForm);if(payload.expiresAt instanceof Date)payload.expiresAt=payload.expiresAt.toISOString().slice(0,19);ApiService.post('/admin/advisories',payload).then(function(){$scope.advisoryForm={category:'',language:'English'};done('Advisory published.');loadAdvisories();},fail);};
    $scope.toggleAdvisory=function(a){ApiService.patch('/admin/advisories/'+a.id+'/toggle').then(function(){done('Advisory status updated.');loadAdvisories();},fail);};
    $scope.marketFilter={state:'',district:'',commodity:''};
    $scope.mandiForm={priceType:'MANDI',unit:'INR/quintal'};$scope.mandiPrices=[];
    $scope.loadAdminMarket=function(){var q=[];['state','district','commodity'].forEach(function(k){if($scope.marketFilter[k])q.push(k+'='+encodeURIComponent($scope.marketFilter[k]));});ApiService.get('/public/market-prices'+(q.length?'?'+q.join('&'):'')).then(function(res){$scope.marketData=res.data||{records:[]};},fail);};
    function loadMandiPrices(){ApiService.get('/admin/mandi-prices').then(function(res){$scope.mandiPrices=res.data||[];},fail);}
    $scope.createMandiPrice=function(){var p=angular.copy($scope.mandiForm);if(p.priceDate instanceof Date){var d=p.priceDate;p.priceDate=d.getFullYear()+'-'+String(d.getMonth()+1).padStart(2,'0')+'-'+String(d.getDate()).padStart(2,'0');}ApiService.post('/admin/mandi-prices',p).then(function(){$scope.mandiForm={priceType:'MANDI',unit:'INR/quintal'};done('Staff-verified price observation saved and logged.');loadMandiPrices();},fail);};
    $scope.toggleMandiPrice=function(p){ApiService.patch('/admin/mandi-prices/'+p.id+'/toggle').then(function(){done('Price observation visibility updated.');loadMandiPrices();},fail);};
    $scope.downloadAdminCsv=function(){var rows=[['Metric','Value'],['Farmers',$scope.stats.totalFarmers||0],['Farms',$scope.stats.totalFarms||0],['Crop records',$scope.stats.totalCrops||0],['Pending requests',$scope.stats.pendingRequests||0],['Total sales INR',$scope.stats.totalSystemSales||0],['Total expenses INR',$scope.stats.totalSystemExpenses||0],['Net system profit INR',$scope.stats.netSystemProfit||0]];var csv=rows.map(function(row){return row.map(function(c){return '"'+String(c).replace(/"/g,'""')+'"';}).join(',');}).join('\r\n');var link=document.createElement('a');link.href=URL.createObjectURL(new Blob([csv],{type:'text/csv'}));link.download='smart-krishi-admin-summary.csv';link.click();URL.revokeObjectURL(link.href);};
    $scope.printAdminReport=function(){$window.print();};
    $scope.staffForm={role:'FIELD_OFFICER'};
    $scope.createStaff=function(){ApiService.post('/admin/roles',$scope.staffForm).then(function(){$scope.staffForm={role:'FIELD_OFFICER'};done('Staff account created. Share initial credentials securely with the employee.');loadStaff();},fail);};
    $scope.toggleStaff=function(s){ApiService.patch('/admin/roles/'+s.id+'/toggle').then(function(){done('Staff access updated.');loadStaff();},fail);};
    function loadStaff(){ApiService.get('/admin/roles').then(function(res){$scope.staff=res.data||[];},fail);}

    var path=$location.path();
    if(['/admin/dashboard','/admin/reports'].indexOf(path)!==-1){ApiService.get('/admin/dashboard').then(function(res){$scope.stats=res.data||{};},fail);}
    if(path==='/admin/farmers')refreshFarmers();
    if(path==='/admin/records'){ApiService.get('/admin/records').then(function(res){$scope.records=res.data||[];},fail);loadRequests();loadFuturePlans();}
    if(path==='/admin/advisories')loadAdvisories();
    if(path==='/admin/markets'){$scope.loadAdminMarket();loadMandiPrices();}
    if(path==='/admin/roles'){loadStaff();ApiService.get('/admin/activities').then(function(res){$scope.activities=res.data||[];},fail);}
}]);
