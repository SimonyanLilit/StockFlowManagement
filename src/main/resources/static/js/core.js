(function (window, $) {
  'use strict';

  var key = 'stockflow.session';
  var session = null;
  var storage = window.sessionStorage;
  var currency = (document.querySelector('meta[name="stockflow-currency"]') || {}).content || 'AMD';
  $.ajaxSetup({ headers: { 'Accept-Language': window.StockFlowI18n ? window.StockFlowI18n.language() : 'en' } });

  function restoreSession() {
    var local = window.localStorage.getItem(key);
    var raw = window.sessionStorage.getItem(key) || local;
    if (!raw) return null;
    try {
      session = JSON.parse(raw);
      storage = local ? window.localStorage : window.sessionStorage;
      return session;
    } catch (_) {
      clearSession();
      return null;
    }
  }

  function saveSession(value, remember) {
    session = value;
    storage = remember ? window.localStorage : window.sessionStorage;
    window.localStorage.removeItem(key);
    window.sessionStorage.removeItem(key);
    if (value) storage.setItem(key, JSON.stringify(value));
  }

  function clearSession() { saveSession(null, false); }

  function api(path, options) {
    options = options || {};
    var headers = $.extend({ 'Content-Type': 'application/json', 'Accept-Language': window.StockFlowI18n ? window.StockFlowI18n.language() : 'en' }, options.headers || {});
    if (session && session.accessToken) headers.Authorization = 'Bearer ' + session.accessToken;
    return $.ajax({
      url: '/api/v1' + path,
      method: options.method || 'GET',
      headers: headers,
      data: options.data ? JSON.stringify(options.data) : undefined
    });
  }

  function refresh() {
    if (!session || !session.refreshToken) return $.Deferred().reject().promise();
    return $.ajax({
      url: '/api/v1/auth/refresh', method: 'POST', contentType: 'application/json',
      data: JSON.stringify({ refreshToken: session.refreshToken })
    }).done(function (data) { saveSession(data, storage === window.localStorage); });
  }

  function signOut(callApi) {
    var token = session && session.refreshToken;
    var finish = function () { clearSession(); window.location.replace('/'); };
    if (callApi && token) api('/auth/logout', { method: 'POST', data: { refreshToken: token } }).always(finish);
    else finish();
  }

  function errorMessage(xhr) {
    var fallback = 'Unable to reach the StockFlow API.';
    return (xhr.responseJSON && (xhr.responseJSON.message || xhr.responseJSON.error)) || (window.StockFlowI18n ? window.StockFlowI18n.t(fallback) : fallback);
  }

  function escapeHtml(value) { return $('<div>').text(value == null ? '' : value).html(); }

  window.StockFlow = {
    api: api, refresh: refresh, restoreSession: restoreSession, saveSession: saveSession,
    clearSession: clearSession, signOut: signOut, errorMessage: errorMessage,
    escapeHtml: escapeHtml, getSession: function () { return session; },
    t: function (value, variables) { return window.StockFlowI18n ? window.StockFlowI18n.t(value, variables) : value; },
    language: function () { return window.StockFlowI18n ? window.StockFlowI18n.language() : 'en'; },
    currency: function () { return currency; },
    formatDate: function (value) { return new Intl.DateTimeFormat(window.StockFlowI18n ? window.StockFlowI18n.language() : 'en').format(new Date(value)); },
    formatQuantity: function (value) { return new Intl.NumberFormat(window.StockFlowI18n ? window.StockFlowI18n.language() : 'en', { maximumFractionDigits: 0 }).format(Number(value || 0)); },
    formatCurrency: function (value) { return new Intl.NumberFormat(window.StockFlowI18n ? window.StockFlowI18n.language() : 'en', { style: 'currency', currency: currency, currencyDisplay: 'narrowSymbol', minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(Number(value || 0)); },
    formatNumber: function (value, options) { return new Intl.NumberFormat(window.StockFlowI18n ? window.StockFlowI18n.language() : 'en', options).format(value); }
  };
})(window, jQuery);
