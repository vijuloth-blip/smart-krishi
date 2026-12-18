app.controller('AuthController', ['$scope', '$rootScope', '$location', '$timeout', 'ApiService',
function($scope, $rootScope, $location, $timeout, ApiService) {
    $scope.portal = $location.path() === '/admin/login' ? 'ADMIN' : 'FARMER';
    $scope.loginForm = { identifier: '', password: '', channel: $scope.portal === 'ADMIN' ? 'EMAIL' : 'SMS', staffRole: 'AUTO', code: '' };
    $scope.regForm = { fullName: '', email: '', phone: '', village: '', district: '', state: '' };
    $scope.otpChannels = { email: false, sms: false, whatsapp: false };
    $scope.language = 'English';
    $scope.t = function(key) {
        var copy = {
            English: {farmerTitle:'Farmer sign in',adminTitle:'Administrator sign in',farmerLead:'Sign in securely with a one-time verification code.',adminLead:'Secure access for authorized administrators and employees.',email:'Email address',mobile:'Mobile number',employee:'Official email or employee ID',password:'Password',secondFactor:'Second factor delivery',send:'Send one-time code',adminSend:'Verify and send code',verify:'Verify and sign in',code:'6-digit verification code',remember:'Remember this device',newFarmer:'Create farmer account'},
            Hindi: {farmerTitle:'किसान लॉगिन',adminTitle:'प्रशासक लॉगिन',farmerLead:'एक बार के सत्यापन कोड से सुरक्षित लॉगिन करें।',adminLead:'अधिकृत प्रशासकों और कर्मचारियों के लिए सुरक्षित प्रवेश।',email:'ईमेल पता',mobile:'मोबाइल नंबर',employee:'आधिकारिक ईमेल या कर्मचारी आईडी',password:'पासवर्ड',secondFactor:'दूसरा सत्यापन माध्यम',send:'एक बार का कोड भेजें',adminSend:'सत्यापित करें और कोड भेजें',verify:'सत्यापित करें और लॉगिन करें',code:'6 अंकों का सत्यापन कोड',remember:'इस डिवाइस को याद रखें',newFarmer:'किसान खाता बनाएँ'},
            Kannada: {farmerTitle:'ರೈತ ಲಾಗಿನ್',adminTitle:'ನಿರ್ವಾಹಕ ಲಾಗಿನ್',farmerLead:'ಒಮ್ಮೆ ಮಾತ್ರ ಬಳಸುವ ದೃಢೀಕರಣ ಕೋಡ್ ಮೂಲಕ ಸುರಕ್ಷಿತವಾಗಿ ಲಾಗಿನ್ ಮಾಡಿ.',adminLead:'ಅಧಿಕೃತ ನಿರ್ವಾಹಕರು ಮತ್ತು ಉದ್ಯೋಗಿಗಳಿಗೆ ಸುರಕ್ಷಿತ ಪ್ರವೇಶ.',email:'ಇಮೇಲ್ ವಿಳಾಸ',mobile:'ಮೊಬೈಲ್ ಸಂಖ್ಯೆ',employee:'ಅಧಿಕೃತ ಇಮೇಲ್ ಅಥವಾ ಉದ್ಯೋಗಿ ಐಡಿ',password:'ಪಾಸ್‌ವರ್ಡ್',secondFactor:'ಎರಡನೇ ದೃಢೀಕರಣ ವಿಧಾನ',send:'ಒಂದು ಬಾರಿ ಬಳಸುವ ಕೋಡ್ ಕಳುಹಿಸಿ',adminSend:'ಪರಿಶೀಲಿಸಿ ಮತ್ತು ಕೋಡ್ ಕಳುಹಿಸಿ',verify:'ಪರಿಶೀಲಿಸಿ ಮತ್ತು ಲಾಗಿನ್ ಮಾಡಿ',code:'6 ಅಂಕಿಯ ದೃಢೀಕರಣ ಕೋಡ್',remember:'ಈ ಸಾಧನವನ್ನು ನೆನಪಿಡಿ',newFarmer:'ರೈತ ಖಾತೆ ರಚಿಸಿ'}
        };
        return (copy[$scope.language] || copy.English)[key] || copy.English[key] || key;
    };
    $scope.farmerChannels = [{ value: 'SMS', label: 'SMS OTP' }, { value: 'WHATSAPP', label: 'WhatsApp OTP' }, { value: 'EMAIL', label: 'Email OTP' }];
    $scope.staffChannels = [{ value: 'EMAIL', label: 'Email OTP' }, { value: 'SMS', label: 'SMS OTP' }, { value: 'WHATSAPP', label: 'WhatsApp OTP' }];
    $scope.captcha = {};
    $scope.staffRoles = [
        { value: 'AUTO', label: 'Select role / auto-detect' },
        { value: 'ADMIN', label: 'Super Admin' },
        { value: 'DISTRICT_OFFICER', label: 'District Officer' },
        { value: 'AGRONOMIST', label: 'Agronomist' },
        { value: 'FIELD_OFFICER', label: 'Field Officer' }
    ];
    $scope.challenge = null;
    $scope.error = '';
    $scope.success = '';
    $scope.loading = false;

    ApiService.get('/auth/otp/channels').then(function(res) { $scope.otpChannels = res.data || $scope.otpChannels; });
    if ($scope.portal === 'ADMIN') $scope.loadCaptcha = function() {
        ApiService.get('/auth/otp/captcha').then(function(res) { $scope.captcha = res.data; $scope.loginForm.captchaAnswer = ''; });
    }, $scope.loadCaptcha();

    $scope.channelReady = function(channel) {
        var key = channel === 'EMAIL' ? 'email' : channel === 'SMS' ? 'sms' : 'whatsapp';
        return !!$scope.otpChannels[key];
    };
    $scope.selectChannel = function(channel) {
        $scope.loginForm.channel = channel;
        $scope.loginForm.identifier = '';
        $scope.error = '';
        $scope.success = '';
    };
    $scope.requestOtp = function() {
        $scope.error = '';
        $scope.success = '';
        $scope.loading = true;
        var payload = {
            portal: $scope.portal,
            channel: $scope.loginForm.channel,
            identifier: $scope.loginForm.identifier,
            password: $scope.portal === 'ADMIN' ? $scope.loginForm.password : '',
            staffRole: $scope.portal === 'ADMIN' ? $scope.loginForm.staffRole : ''
        };
        if ($scope.portal === 'ADMIN') {
            payload.captchaId = $scope.captcha.captchaId;
            payload.captchaAnswer = $scope.loginForm.captchaAnswer;
        }
        ApiService.post('/auth/otp/request', payload).then(function(res) {
            $scope.challenge = res.data;
            $scope.success = res.data.message || 'One-time code sent.';
        }, function(err) {
            $scope.error = (err.data && err.data.error) ? err.data.error : 'Could not send the one-time code.';
            if ($scope.portal === 'ADMIN') $scope.loadCaptcha();
        }).finally(function() { $scope.loading = false; });
    };
    $scope.verifyOtp = function() {
        $scope.error = '';
        $scope.loading = true;
        ApiService.post('/auth/otp/verify', { challengeId: $scope.challenge.challengeId, code: $scope.loginForm.code }).then(function(res) {
            var storage = $scope.portal === 'FARMER' && $scope.rememberMe ? localStorage : sessionStorage;
            var otherStorage = storage === localStorage ? sessionStorage : localStorage;
            storage.setItem('sk_token', res.data.token);
            storage.setItem('sk_user', JSON.stringify(res.data.user));
            otherStorage.removeItem('sk_token');
            otherStorage.removeItem('sk_user');
            $rootScope.currentUser = res.data.user;
            $location.path(res.data.user.role === 'FARMER' ? '/farmer/dashboard' : '/admin/dashboard');
        }, function(err) {
            $scope.error = (err.data && err.data.error) ? err.data.error : 'The one-time code could not be verified.';
        }).finally(function() { $scope.loading = false; });
    };
    $scope.resendOtp = function() { $scope.challenge = null; $scope.loginForm.code = ''; $scope.requestOtp(); };
    $scope.backToLogin = function() { $scope.challenge = null; $scope.loginForm.code = ''; $scope.error = ''; $scope.success = ''; if ($scope.portal === 'ADMIN') $scope.loadCaptcha(); };
    $scope.loginHeading = function() { return $scope.portal === 'ADMIN' ? 'SMART KRISHI' : 'SMART KRISHI'; };

    $scope.register = function() {
        $scope.error = '';
        $scope.success = '';
        $scope.loading = true;
        ApiService.post('/auth/register', $scope.regForm).then(function(res) {
            $scope.success = res.data.message || 'Registration submitted.';
            $timeout(function() { $location.path('/login'); }, 1800);
        }, function(err) {
            $scope.error = (err.data && err.data.error) ? err.data.error : 'Registration failed.';
        }).finally(function() { $scope.loading = false; });
    };
}]);
