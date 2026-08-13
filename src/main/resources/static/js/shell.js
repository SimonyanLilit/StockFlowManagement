(function ($, StockFlow) {
  'use strict';

  var session = StockFlow.restoreSession();
  if (!session) { window.location.replace('/'); return; }

  function renderIdentity(user) {
    $('#sideName').text(user.firstName + ' ' + user.lastName);
    var roleLabels = { ADMIN: 'Administrator', MANAGER: 'Manager', WAREHOUSE_EMPLOYEE: 'Warehouse employee', SALES_EMPLOYEE: 'Sales employee', VIEWER: 'Viewer' };
    $('#sideRole').text(user.roles.map(function (role) { return StockFlow.t(roleLabels[role] || role); }).join(' · '));
    $('#avatar').text((user.firstName[0] + user.lastName[0]).toUpperCase());
    $('#welcomeTitle').text(StockFlow.t('Good to see you') + ', ' + user.firstName);
    $('.admin-only').toggle(user.roles.indexOf('ADMIN') >= 0);
    $('.manager-only').prop('hidden', user.roles.indexOf('ADMIN') < 0 && user.roles.indexOf('MANAGER') < 0);
  }

  function showPage(name) {
    var $navigationItem = $('nav button[data-view="' + name + '"]');
    if (!$navigationItem.length || ($navigationItem.hasClass('admin-only') && $navigationItem.css('display') === 'none')) name = 'overview';
    $('.workspace-page').prop('hidden', true).hide();
    $('nav button[data-view]').removeClass('active').removeAttr('aria-current');
    $navigationItem = $('nav button[data-view="' + name + '"]').addClass('active').attr('aria-current', 'page');
    var viewLabel = $.trim($navigationItem.find('span').first().text()) || 'Overview';
    $('#currentViewLabel').text(viewLabel);
    document.title = viewLabel + ' · StockFlow';
    if (window.location.hash !== '#' + name) window.history.replaceState(null, '', '#' + name);
    if (name === 'overview') { $('#overviewPage').prop('hidden', false).show(); StockFlow.Overview.load(); return; }
    if (name === 'inventory') { $('#inventoryPage').prop('hidden', false).show(); StockFlow.Inventory.load(); return; }
    if (name === 'warehouses') { $('#warehousesPage').prop('hidden', false).show(); StockFlow.MasterData.loadWarehouses(); return; }
    if (name === 'categories') { $('#categoriesPage').prop('hidden', false).show(); StockFlow.MasterData.loadCategories(); return; }
    if (name === 'orders') { $('#ordersPage').prop('hidden', false).show(); StockFlow.Purchasing.loadOrders(); return; }
    if (name === 'suppliers') { $('#suppliersPage').prop('hidden', false).show(); StockFlow.Purchasing.loadSuppliers(); return; }
    if (name === 'sales-orders') { $('#salesOrdersPage').prop('hidden', false).show(); StockFlow.Sales.loadOrders(); return; }
    if (name === 'customers') { $('#customersPage').prop('hidden', false).show(); StockFlow.Sales.loadCustomers(); return; }
    if (name === 'transfers') { $('#transfersPage').prop('hidden', false).show(); StockFlow.Transfers.load(); return; }
    if (name === 'movements') { $('#movementsPage').prop('hidden', false).show(); StockFlow.Reports.loadMovements(); return; }
    if (name === 'reports') { $('#reportsPage').prop('hidden', false).show(); StockFlow.Reports.loadReports(); return; }
    if (name === 'notifications') { $('#notificationsPage').prop('hidden', false).show(); StockFlow.Notifications.load(); return; }
    if (name === 'users') { $('#usersPage').prop('hidden', false).show(); StockFlow.Users.load(); return; }
    if (name === 'access') { $('#accessPage').prop('hidden', false).show(); StockFlow.AccessRules.load(); return; }
    if (name === 'audit') { $('#auditPage').prop('hidden', false).show(); StockFlow.Audit.load(); return; }
    if (name === 'account') { $('#accountPage').prop('hidden', false).show(); StockFlow.Account.show(); return; }
    var copy = {
      orders: ['Orders', 'Track purchasing and sales orders.', 'No orders have been created'],
      suppliers: ['Suppliers', 'Manage vendors and supply relationships.', 'No suppliers have been added']
    }[name];
    $('#placeholderTitle').text(copy[0]); $('#placeholderText').text(copy[1]); $('#placeholderEmpty').text(copy[2]);
    $('#placeholderPage').prop('hidden', false).show();
  }

  function verifySession() {
    StockFlow.api('/auth/me').done(function (user) {
      session.user = user;
      StockFlow.saveSession(session, window.localStorage.getItem('stockflow.session') !== null);
      renderIdentity(user);
    }).fail(function (xhr) {
      if (xhr.status !== 401) return;
      StockFlow.refresh().done(function () { window.location.reload(); }).fail(function () { StockFlow.signOut(false); });
    });
  }

  renderIdentity(session.user);
  StockFlow.Inventory.init(); StockFlow.MasterData.init(); StockFlow.Overview.init(); StockFlow.Users.init(); StockFlow.Audit.init(); StockFlow.Account.init(); StockFlow.AccessRules.init(); StockFlow.Purchasing.init(); StockFlow.Sales.init(); StockFlow.Transfers.init(); StockFlow.Reports.init(); StockFlow.Notifications.init();
  $('nav button[data-view]').on('click', function () { showPage($(this).data('view')); });
  $('#topbarNotifications').on('click', function () { showPage('notifications'); });
  $('#mobileNavToggle').on('click', function () { var open=$('.sidebar').toggleClass('nav-open').hasClass('nav-open'); $(this).attr('aria-expanded',open); });
  $('.sidebar nav button[data-view]').on('click', function () { $('.sidebar').removeClass('nav-open'); $('#mobileNavToggle').attr('aria-expanded','false'); });
  $('#logoutBtn').on('click', function () { StockFlow.signOut(true); });
  function closeModal($modal) {
    $modal.prop('hidden', true); $modal.find('.alert').removeClass('error success').empty();
  }
  $('.modal-close').on('click', function () { closeModal($(this).closest('.modal')); });
  $('.modal').on('click', function (event) { if (event.target === this) closeModal($(this)); });
  $(document).on('keydown', function (event) {
    if (event.key === 'Escape') closeModal($('.modal:visible').last());
    if (event.altKey && event.key.toLowerCase() === 'h') { event.preventDefault(); showPage('overview'); }
  });
  $(window).on('hashchange', function () { showPage(window.location.hash.slice(1) || 'overview'); });
  showPage(window.location.hash.slice(1) || 'overview');
  verifySession();
  StockFlow.Realtime.connect();
  StockFlow.Notifications.load();
})(jQuery, window.StockFlow);
