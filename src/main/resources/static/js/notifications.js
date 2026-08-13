(function ($, StockFlow) {
  'use strict';
  function load() {
    $.when(StockFlow.api('/notifications?limit=50'), StockFlow.api('/notifications/unread-count')).done(function (items, count) {
      items = items[0]; count = count[0].count;
      $('#notificationBadge').text(count).prop('hidden', count === 0);
      $('#topbarNotificationBadge').text(count).prop('hidden', count === 0);
      $('#notificationsEmpty').prop('hidden', items.length > 0);
      $('#notificationList').html(items.map(function (item) {
        return '<article class="activity-row notification-row' + (item.read ? '' : ' unread') + '" data-id="' + item.id + '"><span class="activity-icon sale">!</span><div><strong>' + StockFlow.escapeHtml(StockFlow.t(item.title)) + '</strong><small>' + StockFlow.escapeHtml(StockFlow.t(item.message)) + '</small></div><time>' + StockFlow.escapeHtml(StockFlow.formatDate(item.createdAt)) + '</time></article>';
      }).join(''));
    });
  }
  function init() {
    $('#notificationList').on('click', '.notification-row.unread', function () {
      var row = $(this); StockFlow.api('/notifications/' + row.data('id') + '/read', { method: 'POST' }).done(function () { row.removeClass('unread'); load(); });
    });
  }
  StockFlow.Notifications = { init: init, load: load };
})(jQuery, window.StockFlow);
