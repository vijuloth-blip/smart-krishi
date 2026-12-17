app.service('ApiService', ['$http', 'API_BASE', function($http, API_BASE) {
    this.get = function(url) { return $http.get(API_BASE + url); };
    this.post = function(url, data) { return $http.post(API_BASE + url, data); };
    this.put = function(url, data) { return $http.put(API_BASE + url, data); };
    this.patch = function(url, data) { return $http.patch(API_BASE + url, data || {}); };
    this.delete = function(url) { return $http.delete(API_BASE + url); };
}]);
