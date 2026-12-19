app.service('PageTranslationService', ['$http', '$q', 'API_BASE', function($http, $q, API_BASE) {
    var cacheByLanguage = {};

    function loadCache(code) {
        if (cacheByLanguage[code]) return cacheByLanguage[code];
        try {
            cacheByLanguage[code] = JSON.parse(localStorage.getItem('sk_translation_' + code) || '{}');
        } catch (error) {
            cacheByLanguage[code] = {};
        }
        return cacheByLanguage[code];
    }

    function saveCache(code, cache) {
        var entries = Object.entries(cache);
        if (entries.length > 1200) cache = Object.fromEntries(entries.slice(-900));
        cacheByLanguage[code] = cache;
        try { localStorage.setItem('sk_translation_' + code, JSON.stringify(cache)); } catch (error) { /* Browser storage can be full or disabled. */ }
    }

    this.isConfigured = function() { return $http.get(API_BASE + '/public/language'); };

    this.translate = function(code, texts) {
        var cache = loadCache(code);
        if (texts.every(function(text) { return Object.prototype.hasOwnProperty.call(cache, text.trim()); })) {
            return $q.when({ data: { translations: texts.map(function(text) { return cache[text.trim()]; }) } });
        }
        return $http.post(API_BASE + '/public/language/translate', { targetLanguage: code, texts: texts }).then(function(response) {
            if (response.data && Array.isArray(response.data.translations) && response.data.translations.length === texts.length) {
                texts.forEach(function(text, index) { cache[text.trim()] = response.data.translations[index]; });
                saveCache(code, cache);
            }
            return response;
        });
    };

    this.cache = loadCache;
    this.saveCache = saveCache;
}]);

app.directive('smartTranslatePage', ['$rootScope', '$timeout', 'PageTranslationService', 'INDIAN_LANGUAGES',
function($rootScope, $timeout, translation, languages) {
    return {
        restrict: 'A',
        link: function(scope, element) {
            var root = element[0];
            var records = new WeakMap();
            var attributeRecords = new WeakMap();
            var queued = new Map();
            var activeLanguage = 'en';
            var timer = null;
            var requestInFlight = false;
            var destroyed = false;
            var providerConfigured = null;
            var observer;

            function publishStatus(message) {
                $rootScope.$evalAsync(function() { $rootScope.languageStatus = message || ''; });
            }

            function allowedText(node) {
                var parent = node.parentElement;
                if (!parent || !node.nodeValue || !node.nodeValue.trim()) return false;
                if (parent.closest('[data-no-translate],script,style,noscript,textarea,select,option,code,pre,[contenteditable="true"]')) return false;
                if (parent.closest('input,button') && !parent.closest('[data-translate-dynamic]')) return false;
                var safeDynamicRegion = parent.closest('[data-translate-dynamic]');
                if (!safeDynamicRegion && parent.closest('.ng-binding,[ng-bind],[ng-bind-html],[ng-repeat]')) return false;
                return true;
            }

            function applyNode(node, source, translated, code) {
                if (destroyed || code !== activeLanguage || !node.isConnected || node.nodeValue.trim() !== source.trim()) return;
                var leading = source.match(/^\s*/)[0];
                var trailing = source.match(/\s*$/)[0];
                node.nodeValue = leading + translated.trim() + trailing;
                records.set(node, { source: source, translated: node.nodeValue, language: code });
            }

            function applyItem(item, translated, code) {
                if (item.attribute) {
                    if (destroyed || code !== activeLanguage || !item.element.isConnected) return;
                    var current = item.element.getAttribute(item.attribute);
                    if (current == null || current.trim() !== item.source.trim()) return;
                    var leading = item.source.match(/^\s*/)[0];
                    var trailing = item.source.match(/\s*$/)[0];
                    var output = leading + translated.trim() + trailing;
                    item.element.setAttribute(item.attribute, output);
                    var byAttribute = attributeRecords.get(item.element) || {};
                    byAttribute[item.attribute] = { source: item.source, translated: output, language: code };
                    attributeRecords.set(item.element, byAttribute);
                    return;
                }
                applyNode(item.node, item.source, translated, code);
            }

            function settleGroup(code, texts, nodesByText, result) {
                var cache = translation.cache(code);
                texts.forEach(function(source, index) {
                    var translated = (result[index] || '').trim();
                    if (!translated) return;
                    cache[source] = translated;
                    (nodesByText.get(source) || []).forEach(function(item) { applyItem(item, translated, code); });
                });
                translation.saveCache(code, cache);
            }

            function sendBatch() {
                if (destroyed || providerConfigured === false || requestInFlight || queued.size === 0 || activeLanguage === 'en') return;
                var code = activeLanguage;
                var cache = translation.cache(code);
                var texts = [];
                var nodesByText = new Map();
                var size = 0;
                queued.forEach(function(nodes, text) {
                    if (texts.length >= 20 || size + text.length > 4500) return;
                    texts.push(text);
                    nodesByText.set(text, nodes);
                    size += text.length;
                    queued.delete(text);
                });
                if (!texts.length) return;
                requestInFlight = true;
                translation.translate(code, texts).then(function(response) {
                    var translated = response.data && response.data.translations;
                    if (!Array.isArray(translated) || translated.length !== texts.length) throw new Error('Incomplete language translation');
                    settleGroup(code, texts, nodesByText, translated);
                    publishStatus('');
                }).catch(function() {
                    if (code === activeLanguage) {
                        if (providerConfigured === false) publishStatus('Full translations need the BHASHINI service to be enabled by the app administrator.');
                        else publishStatus('Translation is temporarily unavailable. Some text may remain in English.');
                        queued.clear();
                    }
                }).finally(function() {
                    requestInFlight = false;
                    if (queued.size) timer = $timeout(sendBatch, 100, false);
                });
            }

            function queueNode(node) {
                if (!allowedText(node)) return;
                var value = node.nodeValue;
                var previous = records.get(node);
                if (previous && value === previous.translated && previous.language === activeLanguage) return;
                if (previous && value === previous.translated && previous.language !== activeLanguage) value = previous.source;
                var source = value;
                var cacheKey = source.trim();
                if (!cacheKey || cacheKey.length > 900 || !/[A-Za-z]/.test(cacheKey)) return;
                var cache = translation.cache(activeLanguage);
                if (Object.prototype.hasOwnProperty.call(cache, cacheKey)) {
                    applyNode(node, source, cache[cacheKey], activeLanguage);
                    return;
                }
                if (!queued.has(cacheKey)) queued.set(cacheKey, []);
                queued.get(cacheKey).push({ node: node, source: source });
                if (!timer && !requestInFlight) timer = $timeout(sendBatch, 120, false);
            }

            function queueAttribute(elementNode, name) {
                if (!elementNode || !name || !['placeholder', 'title', 'aria-label'].includes(name)) return;
                if (elementNode.closest('[data-no-translate]') || elementNode.hasAttribute('ng-attr-' + name)) return;
                if (elementNode.classList.contains('ng-binding')) return;
                var value = elementNode.getAttribute(name);
                if (!value || value.indexOf('{{') !== -1 || value.indexOf('}}') !== -1) return;
                var source = value;
                var byAttribute = attributeRecords.get(elementNode) || {};
                var previous = byAttribute[name];
                if (previous && value === previous.translated && previous.language === activeLanguage) return;
                if (previous && value === previous.translated && previous.language !== activeLanguage) source = previous.source;
                var cacheKey = source.trim();
                if (!cacheKey || cacheKey.length > 900 || !/[A-Za-z]/.test(cacheKey)) return;
                var cache = translation.cache(activeLanguage);
                if (Object.prototype.hasOwnProperty.call(cache, cacheKey)) {
                    applyItem({ attribute: name, element: elementNode, source: source }, cache[cacheKey], activeLanguage);
                    return;
                }
                if (!queued.has(cacheKey)) queued.set(cacheKey, []);
                queued.get(cacheKey).push({ attribute: name, element: elementNode, source: source });
                if (!timer && !requestInFlight) timer = $timeout(sendBatch, 120, false);
            }

            function scanElementAttributes(target) {
                if (!target || target.nodeType !== Node.ELEMENT_NODE) return;
                queueAttribute(target, 'placeholder');
                queueAttribute(target, 'title');
                queueAttribute(target, 'aria-label');
            }

            function scan(target) {
                if (activeLanguage === 'en' || !target) return;
                if (target.nodeType === Node.TEXT_NODE) { queueNode(target); return; }
                scanElementAttributes(target);
                var walker = document.createTreeWalker(target, NodeFilter.SHOW_ELEMENT | NodeFilter.SHOW_TEXT);
                var node;
                while ((node = walker.nextNode())) {
                    if (node.nodeType === Node.TEXT_NODE) queueNode(node);
                    else scanElementAttributes(node);
                }
            }

            function restoreTranslations() {
                var walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
                var node;
                while ((node = walker.nextNode())) {
                    var record = records.get(node);
                    if (record && node.nodeValue === record.translated) node.nodeValue = record.source;
                }
                var elements = document.createTreeWalker(root, NodeFilter.SHOW_ELEMENT);
                var child;
                while ((child = elements.nextNode())) {
                    var byAttribute = attributeRecords.get(child);
                    if (!byAttribute) continue;
                    Object.keys(byAttribute).forEach(function(name) {
                        var record = byAttribute[name];
                        if (child.getAttribute(name) === record.translated) child.setAttribute(name, record.source);
                    });
                }
                queued.clear();
            }

            function setLanguage(language) {
                var option = typeof language === 'string' ? languages.find(function(item) { return item.name === language || item.code === language; }) : language;
                var next = option ? option.code : 'en';
                if (next === activeLanguage) return;
                document.documentElement.lang = next;
                document.documentElement.dir = ['ur', 'ks', 'sd'].indexOf(next) !== -1 ? 'rtl' : 'ltr';
                if (timer) { $timeout.cancel(timer); timer = null; }
                activeLanguage = next;
                restoreTranslations();
                if (next === 'en') { publishStatus(''); return; }
                if (providerConfigured === false) publishStatus('Full translations need the BHASHINI service to be enabled by the app administrator.');
                scan(root);
            }

            observer = new MutationObserver(function(mutations) {
                if (activeLanguage === 'en' || destroyed) return;
                mutations.forEach(function(mutation) {
                    if (mutation.type === 'characterData') queueNode(mutation.target);
                    if (mutation.type === 'attributes') queueAttribute(mutation.target, mutation.attributeName);
                    mutation.addedNodes && mutation.addedNodes.forEach(function(node) { scan(node); });
                });
            });
            observer.observe(root, { childList: true, subtree: true, characterData: true, attributes: true, attributeFilter: ['placeholder', 'title', 'aria-label'] });

            translation.isConfigured().then(function(response) {
                providerConfigured = !!(response.data && response.data.configured);
                if (!providerConfigured) {
                    queued.clear();
                    if (activeLanguage !== 'en') publishStatus('Full translations need the BHASHINI service to be enabled by the app administrator.');
                } else if (activeLanguage !== 'en') {
                    scan(root);
                }
            }).catch(function() { providerConfigured = null; });

            var initial = localStorage.getItem('sk_language') || ($rootScope.currentUser && $rootScope.currentUser.preferredLanguage) || 'English';
            setLanguage(initial);
            var off = $rootScope.$on('sk-language-changed', function(event, language) { setLanguage(language); });
            scope.$on('$destroy', function() {
                destroyed = true;
                observer.disconnect();
                if (timer) $timeout.cancel(timer);
                off();
            });
        }
    };
}]);
