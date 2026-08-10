(function ($, StockFlow) {
  'use strict';

  function hasAnyRole(names) {
    var session = StockFlow.getSession();
    var assigned = session && session.user ? session.user.roles : [];
    return names.some(function (name) { return assigned.indexOf(name) >= 0; });
  }

  function cancel(path, reload) {
    if (!window.confirm(StockFlow.t('Cancel this record?'))) return;
    StockFlow.api(path + '/cancel', { method: 'POST' })
      .done(reload)
      .fail(function (xhr) { window.alert(StockFlow.errorMessage(xhr)); });
  }

  function enhancePurchaseOrders() {
    if (!hasAnyRole(['ADMIN', 'MANAGER'])) return;
    $('#purchaseOrderRows tr').each(function () {
      var row = $(this), actions = row.find('.row-actions');
      if (!actions.length || actions.find('[data-cancel-order]').length) return;
      var view = actions.find('[data-view-order]'), status = row.children('td').eq(3).text().trim();
      var cancellable = actions.find('[data-submit-order],[data-approve-order]').length > 0 || status === StockFlow.t('Approved');
      if (cancellable) actions.append('<button data-cancel-order="' + view.data('view-order') + '">' + StockFlow.escapeHtml(StockFlow.t('Cancel')) + '</button>');
    });
  }

  function enhanceSalesOrders() {
    if (!hasAnyRole(['ADMIN', 'MANAGER', 'SALES_EMPLOYEE'])) return;
    $('#salesOrderRows tr').each(function () {
      var actions = $(this).find('.row-actions');
      if (!actions.length || actions.find('[data-cancel-sales]').length) return;
      var active = actions.find('[data-submit-sales],[data-complete-sales]');
      if (active.length) {
        var id = actions.find('[data-view-sales]').data('view-sales');
        actions.append('<button data-cancel-sales="' + id + '">' + StockFlow.escapeHtml(StockFlow.t('Cancel')) + '</button>');
      }
    });
  }

  function enforceSupplierPermissions() {
    if (!hasAnyRole(['ADMIN', 'MANAGER'])) $('#supplierRows [data-supplier]').remove();
  }

  function observe(id, callback) {
    var element = document.getElementById(id);
    if (!element) return;
    new MutationObserver(callback).observe(element, { childList: true, subtree: true });
    callback();
  }

  var purchaseRows = document.getElementById('purchaseOrderRows');
  if (purchaseRows) purchaseRows.addEventListener('click', function (event) {
    var button = event.target.closest('[data-cancel-order]');
    if (!button) return;
    event.preventDefault(); event.stopImmediatePropagation();
    cancel('/purchasing/orders/' + button.getAttribute('data-cancel-order'), StockFlow.Purchasing.loadOrders);
  }, true);

  var salesRows = document.getElementById('salesOrderRows');
  if (salesRows) salesRows.addEventListener('click', function (event) {
    var button = event.target.closest('[data-cancel-sales]');
    if (!button) return;
    event.preventDefault(); event.stopImmediatePropagation();
    cancel('/sales/orders/' + button.getAttribute('data-cancel-sales'), StockFlow.Sales.loadOrders);
  }, true);

  observe('purchaseOrderRows', enhancePurchaseOrders);
  observe('salesOrderRows', enhanceSalesOrders);
  observe('supplierRows', enforceSupplierPermissions);
})(jQuery, window.StockFlow);
