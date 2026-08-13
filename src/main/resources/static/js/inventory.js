(function ($, StockFlow) {
  'use strict';
  var page = 0, pages = 0, products = [];

  function hasAnyRole(names) {
    var assigned = StockFlow.getSession().user.roles;
    return names.some(function (name) { return assigned.indexOf(name) >= 0; });
  }

  function load() {
    var q = $('#productSearch').val() || '';
    $('#productRows').html('<tr class="loading"><td colspan="7">Loading products…</td></tr>');
    StockFlow.api('/inventory/products?q=' + encodeURIComponent(q) + '&page=' + page + '&size=15')
      .done(function (data) { products = data.content; pages = data.totalPages; render(); })
      .fail(function (xhr) { $('#productRows').html('<tr><td colspan="7">' + StockFlow.escapeHtml(StockFlow.errorMessage(xhr)) + '</td></tr>'); });
  }

  function loadSummary() {
    StockFlow.api('/inventory/summary').done(function (summary) {
      $('#overviewProducts').text(summary.products); $('#overviewWarehouses').text(summary.warehouses); $('#overviewLowStock').text(summary.lowStock);
    });
  }

  function render() {
    var escape = StockFlow.escapeHtml, manage = hasAnyRole(['ADMIN', 'MANAGER']), moveStock = hasAnyRole(['ADMIN', 'MANAGER', 'WAREHOUSE_EMPLOYEE']);
    $('#productEmpty').prop('hidden', products.length > 0);
    $('#productRows').html(products.map(function (p) {
      var actions = (moveStock ? '<button data-stock="' + p.id + '">' + StockFlow.t('Stock') + '</button>' : '') + (manage ? '<button data-edit="' + p.id + '">' + StockFlow.t('Edit') + '</button>' : '');
      return '<tr><td><strong>' + escape(p.name) + '</strong><br><small>' + escape(StockFlow.t({UNIT:'Unit',KG:'Kilogram',LITER:'Liter',BOX:'Box'}[p.unit] || p.unit)) + '</small></td><td>' + escape(p.sku) + '</td><td>' + escape(p.categoryName || '—') + '</td><td><strong>' + escape(StockFlow.formatQuantity(p.quantity)) + '</strong></td><td>' + escape(StockFlow.formatQuantity(p.reorderLevel)) + '</td><td><span class="badge ' + (p.active ? (p.lowStock ? 'no' : 'ok') : 'no') + '">' + StockFlow.t(p.active ? (p.lowStock ? 'Low stock' : 'In stock') : 'Inactive') + '</span></td><td><div class="row-actions">' + actions + '</div></td></tr>';
    }).join(''));
    $('#productPageInfo').text(pages ? StockFlow.t('Page {{current}} of {{total}}', { current: page + 1, total: pages }) : StockFlow.t('No pages'));
    $('#prevProducts').prop('disabled', page === 0); $('#nextProducts').prop('disabled', page >= pages - 1);
  }

  function loadLookups(done) {
    $.when(StockFlow.api('/inventory/categories'), StockFlow.api('/inventory/warehouses')).done(function (categories, warehouses) {
      $('#productCategory').html('<option value="">' + StockFlow.t('No category') + '</option>' + categories[0].map(function (x) { return '<option value="' + x.id + '">' + StockFlow.escapeHtml(x.name) + '</option>'; }).join(''));
      $('#movementWarehouse').html(warehouses[0].map(function (x) { return '<option value="' + x.id + '">' + StockFlow.escapeHtml(x.code + ' · ' + x.name) + '</option>'; }).join(''));
      done();
    });
  }

  function openProduct(product) {
    loadLookups(function () {
      $('#inventoryModal').prop('hidden', false); $('#productForm').prop('hidden', false).show(); $('#movementForm').prop('hidden', true).hide();
      $('#inventoryModalTitle').text(StockFlow.t(product ? 'Edit product' : 'Add product')); $('#productId').val(product ? product.id : '');
      $('#productSku').val(product ? product.sku : ''); $('#productName').val(product ? product.name : ''); $('#productDescription').val(product ? product.description || '' : '');
      $('#productCategory').val(product ? product.categoryId || '' : ''); $('#productUnit').val(product ? product.unit : 'UNIT'); $('#productPrice').val(product ? product.unitPrice : 0); $('#productReorder').val(product ? product.reorderLevel : 0); $('#productActive').prop('checked', product ? product.active : true);
    });
  }

  function openMovement(product) {
    loadLookups(function () {
      $('#inventoryModal').prop('hidden', false); $('#productForm').prop('hidden', true).hide(); $('#movementForm').prop('hidden', false).show(); $('#inventoryModalTitle').text(StockFlow.t('Move stock'));
      $('#movementProductId').val(product.id); $('#movementProductName').text(product.name + ' · ' + product.sku + ' · ' + StockFlow.t('Current total: {{quantity}}', { quantity: StockFlow.formatQuantity(product.quantity) })); $('#movementQuantity').val('');
    });
  }

  function showError(xhr) { $('#inventoryModalAlert').addClass('error').text(StockFlow.errorMessage(xhr)); }

  function init() {
    $('#addProductBtn').toggle(hasAnyRole(['ADMIN', 'MANAGER']));
    $('#addProductBtn').on('click', function () { openProduct(null); });
    $('#searchProducts').on('click', function () { page = 0; load(); });
    $('#productSearch').on('keydown', function (e) { if (e.key === 'Enter') { page = 0; load(); } });
    $('#prevProducts').on('click', function () { if (page > 0) { page--; load(); } });
    $('#nextProducts').on('click', function () { if (page < pages - 1) { page++; load(); } });
    $('#productRows').on('click', 'button', function () { var id = Number($(this).data('edit') || $(this).data('stock')); var product = products.find(function (p) { return p.id === id; }); if ($(this).data('edit')) openProduct(product); else openMovement(product); });
    $('#productForm').on('submit', function (e) { e.preventDefault(); var id = $('#productId').val(); var data = { sku: $('#productSku').val(), name: $('#productName').val(), description: $('#productDescription').val(), categoryId: $('#productCategory').val() ? Number($('#productCategory').val()) : null, unit: $('#productUnit').val(), unitPrice: Number($('#productPrice').val()), reorderLevel: Number($('#productReorder').val()), active: $('#productActive').is(':checked') }; StockFlow.api('/inventory/products' + (id ? '/' + id : ''), { method: id ? 'PUT' : 'POST', data: data }).done(function () { $('#inventoryModal').prop('hidden', true); load(); }).fail(showError); });
    $('#movementForm').on('submit', function (e) { e.preventDefault(); var data = { productId: Number($('#movementProductId').val()), warehouseId: Number($('#movementWarehouse').val()), type: $('#movementType').val(), quantity: Number($('#movementQuantity').val()), reference: $('#movementReference').val(), notes: $('#movementNotes').val() }; StockFlow.api('/inventory/movements', { method: 'POST', data: data }).done(function () { $('#inventoryModal').prop('hidden', true); load(); }).fail(showError); });
  }

  StockFlow.Inventory = { init: init, load: load, loadSummary: loadSummary };
})(jQuery, window.StockFlow);
