(function ($, StockFlow) {
  'use strict';
  function money(value) { return StockFlow.formatCurrency(value); }
  function dateTime(value) { return new Intl.DateTimeFormat(document.documentElement.lang || undefined, { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(value)); }
  function detail(item) {
    var parts = item.detail.split(' · ');
    if ((item.type === 'SALE' || item.type === 'PURCHASE') && parts.length > 2) parts[parts.length - 1] = StockFlow.formatCurrency(parts[parts.length - 1]);
    return parts.join(' · ');
  }
  function renderList(selector, emptySelector, items) {
    var escape = StockFlow.escapeHtml;
    $(emptySelector).prop('hidden', items.length > 0);
    $(selector).html(items.map(function (item) {
      return '<article class="activity-row"><span class="activity-icon ' + escape(item.type.toLowerCase()) + '">' + escape(item.type.charAt(0)) + '</span><div><strong>' + escape(item.title) + '</strong><small>' + escape(detail(item)) + '</small></div><time datetime="' + escape(item.occurredAt) + '">' + escape(dateTime(item.occurredAt)) + '</time></article>';
    }).join(''));
  }
  function load() {
    $('#refreshDashboard').prop('disabled', true); $('#dashboardAlert').prop('hidden', true).removeClass('error').empty(); $('.activity-list').addClass('is-loading');
    $.when(StockFlow.api('/reports/dashboard'), StockFlow.api('/reports/dashboard/movements'), StockFlow.api('/reports/dashboard/activity'))
      .done(function (summary, movements, activity) {
        summary = summary[0]; $('#overviewProducts').text(StockFlow.formatNumber(summary.activeProducts)); $('#overviewWarehouses').text(StockFlow.formatNumber(summary.warehouses)); $('#overviewValue').text(money(summary.inventoryValue)); $('#overviewSales').text(money(summary.todaySales)); $('#overviewLowStock').text(StockFlow.formatNumber(summary.lowStockItems));
        renderList('#overviewMovements', '#overviewMovementsEmpty', movements[0]); renderList('#overviewBusiness', '#overviewBusinessEmpty', activity[0]);
      }).fail(function (xhr) { $('#dashboardAlert').prop('hidden', false).addClass('error').text(StockFlow.errorMessage(xhr)); })
      .always(function () { $('#refreshDashboard').prop('disabled', false); $('.activity-list').removeClass('is-loading'); });
  }
  function init() { $('#refreshDashboard').on('click', load); }
  StockFlow.Overview = { init: init, load: load };
})(jQuery, window.StockFlow);
