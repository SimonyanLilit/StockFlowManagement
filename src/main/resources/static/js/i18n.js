(function (window, document) {
  'use strict';
  var STORAGE_KEY = 'stockflow.language';
  var supported = ['en', 'hy', 'ru'];
  var messages = {};
  var ready = false;

  function language() {
    var selected = window.localStorage.getItem(STORAGE_KEY);
    return supported.indexOf(selected) >= 0 ? selected : 'en';
  }

  function interpolate(value, variables) {
    Object.keys(variables || {}).forEach(function (key) {
      value = value.replace(new RegExp('\\{\\{' + key + '\\}\\}', 'g'), variables[key]);
    });
    return value;
  }

  function t(value, variables) { return interpolate(messages[value] || value, variables); }

  function translateNode(node) {
    if (node.nodeType === 3 && node.nodeValue.trim()) {
      var original = node.nodeValue, value = original.trim(), translated = t(value);
      if (translated !== value) node.nodeValue = original.replace(value, translated);
    }
    if (node.nodeType !== 1) return;
    ['placeholder', 'title', 'aria-label'].forEach(function (attribute) {
      if (node.hasAttribute(attribute)) node.setAttribute(attribute, t(node.getAttribute(attribute)));
    });
    Array.prototype.forEach.call(node.childNodes, translateNode);
  }

  function apply() {
    document.documentElement.lang = language();
    document.title = t(document.title);
    translateNode(document.body);
    document.querySelectorAll('[data-language]').forEach(function (select) { select.value = language(); });
  }

  function load() {
    return window.fetch('/api/v1/i18n/messages?lang=' + encodeURIComponent(language()), {
      headers: { 'Accept-Language': language() }
    }).then(function (response) {
      if (!response.ok) throw new Error('Translation bundle could not be loaded');
      return response.json();
    }).then(function (bundle) {
      messages = bundle; ready = true; apply();
      document.dispatchEvent(new CustomEvent('stockflow:language-ready'));
    }).catch(function () { ready = true; apply(); });
  }

  document.addEventListener('DOMContentLoaded', function () {
    load();
    document.addEventListener('change', function (event) {
      if (event.target.matches('[data-language]')) {
        window.localStorage.setItem(STORAGE_KEY, event.target.value);
        window.location.reload();
      }
    });
    new MutationObserver(function (mutations) {
      if (!ready) return;
      mutations.forEach(function (mutation) { mutation.addedNodes.forEach(translateNode); });
    }).observe(document.body, { childList: true, subtree: true });
  });

  window.StockFlowI18n = { t: t, language: language, ready: load, supported: supported.slice() };
})(window, document);
