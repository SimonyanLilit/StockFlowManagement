(function (window, $, StockFlow) {
  'use strict';

  var socket;
  var reconnectTimer;
  var refreshTimer;
  var sequence = 0;
  var subscriptions = {};
  var connected = false;

  function frame(command, headers, body) {
    var lines = [command];
    Object.keys(headers || {}).forEach(function (key) { lines.push(key + ':' + headers[key]); });
    return lines.concat(['', body || '']).join('\n') + '\0';
  }

  function connect() {
    var session = StockFlow.getSession();
    if (!session || !session.accessToken || socket) return;
    var protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    socket = new WebSocket(protocol + '//' + window.location.host + '/ws', ['v12.stomp']);
    socket.onopen = function () {
      socket.send(frame('CONNECT', {
        'accept-version': '1.2', 'heart-beat': '10000,10000',
        Authorization: 'Bearer ' + session.accessToken
      }));
    };
    socket.onmessage = onData;
    socket.onerror = function () { socket.close(); };
    socket.onclose = function () {
      socket = null; connected = false; subscriptions = {};
      $('#liveStatus').removeClass('online').attr('title', StockFlow.t('Live updates disconnected')).find('span').text(StockFlow.t('Offline'));
      clearTimeout(reconnectTimer); reconnectTimer = setTimeout(connect, 3000);
    };
  }

  function onData(event) {
    event.data.split('\0').forEach(function (raw) {
      if (!raw.trim()) return;
      var split = raw.indexOf('\n\n');
      var head = (split < 0 ? raw : raw.substring(0, split)).split('\n');
      var command = head.shift();
      if (command === 'CONNECTED') { connected = true; subscribeDefaults(); return; }
      if (command === 'ERROR') { socket.close(); return; }
      if (command !== 'MESSAGE') return;
      try { dispatch(JSON.parse(split < 0 ? '{}' : raw.substring(split + 2))); } catch (_) { /* malformed server message */ }
    });
  }

  function subscribe(destination) {
    if (!connected || subscriptions[destination]) return;
    var id = 'sub-' + (++sequence);
    subscriptions[destination] = id;
    socket.send(frame('SUBSCRIBE', { id: id, destination: destination, ack: 'auto' }));
  }

  function subscribeDefaults() {
    ['/topic/dashboard', '/topic/inventory', '/topic/activity', '/user/queue/notifications'].forEach(subscribe);
    var roles = (StockFlow.getSession().user || {}).roles || [];
    if (roles.indexOf('ADMIN') >= 0 || roles.indexOf('MANAGER') >= 0) subscribe('/topic/low-stock');
    $('#liveStatus').addClass('online').attr('title', StockFlow.t('Live updates connected')).find('span').text(StockFlow.t('Live'));
  }

  function dispatch(message) {
    window.dispatchEvent(new CustomEvent('stockflow:realtime', { detail: message }));
    if (message.type === 'STOCK_CHANGED') scheduleDashboardRefresh();
    if (message.type === 'ORDER_STATUS_CHANGED') scheduleDashboardRefresh();
    if (message.type === 'LOW_STOCK') {
      notify(message.message || ((message.data || {}).productSku + ' — ' + StockFlow.t('Low stock')));
      if (StockFlow.Notifications) StockFlow.Notifications.load();
    }
  }

  function scheduleDashboardRefresh() {
    clearTimeout(refreshTimer);
    refreshTimer = setTimeout(function () {
      if ($('#overviewPage').is(':visible') && StockFlow.Overview) StockFlow.Overview.load();
    }, 300);
  }

  function notify(text) {
    var item = $('<div class="live-toast" role="status"></div>').text(text).appendTo('#liveNotifications');
    setTimeout(function () { item.addClass('leaving'); setTimeout(function () { item.remove(); }, 250); }, 5000);
  }

  window.addEventListener('beforeunload', function () {
    clearTimeout(reconnectTimer);
    if (socket && connected) socket.send(frame('DISCONNECT', { receipt: 'close' }));
  });
  StockFlow.Realtime = { connect: connect };
})(window, jQuery, window.StockFlow);
