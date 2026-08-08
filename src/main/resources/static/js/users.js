(function ($, StockFlow) {
  'use strict';
  var page = 0, pages = 0, users = [], roles = [];

  function load() {
    var q = $('#userSearch').val() || '';
    $('#userRows').html('<tr class="loading"><td colspan="6">' + StockFlow.t('Loading users…') + '</td></tr>');
    StockFlow.api('/admin/users?q=' + encodeURIComponent(q) + '&page=' + page + '&size=15')
      .done(function (data) { users = data.content; pages = data.totalPages; render(); })
      .fail(function (xhr) { $('#userRows').html('<tr><td colspan="6">' + StockFlow.escapeHtml(StockFlow.errorMessage(xhr)) + '</td></tr>'); });
  }

  function render() {
    var escape = StockFlow.escapeHtml;
    $('#userEmpty').prop('hidden', users.length > 0);
    $('#userRows').html(users.map(function (u) { return '<tr><td><strong>' + escape(u.firstName + ' ' + u.lastName) + '</strong></td><td>' + escape(u.email) + '</td><td>' + escape(u.roles.join(', ')) + '</td><td><span class="badge ' + (u.enabled ? 'ok' : 'no') + '">' + StockFlow.t(u.enabled ? 'Enabled' : 'Disabled') + '</span></td><td>' + escape(StockFlow.formatDate(u.createdAt)) + '</td><td><div class="row-actions"><button data-user="' + u.id + '">' + StockFlow.t('Manage') + '</button></div></td></tr>'; }).join(''));
    $('#userPageInfo').text(pages ? StockFlow.t('Page {{current}} of {{total}}', { current: page + 1, total: pages }) : StockFlow.t('No pages')); $('#prevUsers').prop('disabled', page === 0); $('#nextUsers').prop('disabled', page >= pages - 1);
  }

  function roleLabel(role) { return StockFlow.t({ ADMIN: 'Administrator', MANAGER: 'Manager', WAREHOUSE_EMPLOYEE: 'Warehouse employee', VIEWER: 'Viewer' }[role] || role); }
  function openUser(user) {
    function show() {
      $('#userModal').prop('hidden', false); $('#userModalAlert').removeClass('error').empty(); $('#userModalTitle').text(StockFlow.t(user ? 'Manage user' : 'Add user')); $('#userId').val(user ? user.id : '');
      $('#userFirstName').val(user ? user.firstName : ''); $('#userLastName').val(user ? user.lastName : ''); $('#userEmail').val(user ? user.email : '');
      $('#userPassword').val('').prop('required', !user); $('#userPasswordLabel').toggle(!user); $('#userEnabled').prop('checked', user ? user.enabled : true).prop('disabled', !user); $('#resetUserPassword').prop('hidden', !user);
      $('#userRoles').html(roles.map(function (role) { var checked = user ? user.roles.indexOf(role) >= 0 : role === 'VIEWER'; return '<label><input type="checkbox" value="' + role + '" ' + (checked ? 'checked' : '') + '> ' + StockFlow.escapeHtml(roleLabel(role)) + '</label>'; }).join(''));
    }
    if (roles.length) show(); else StockFlow.api('/admin/roles').done(function (data) { roles = data; show(); }).fail(function (xhr) { window.alert(StockFlow.errorMessage(xhr)); });
  }

  function init() {
    $('#addUserBtn').on('click', function () { openUser(null); }); $('#searchUsers').on('click', function () { page = 0; load(); });
    $('#userSearch').on('keydown', function (e) { if (e.key === 'Enter') { page = 0; load(); } }); $('#prevUsers').on('click', function () { if (page > 0) { page--; load(); } }); $('#nextUsers').on('click', function () { if (page < pages - 1) { page++; load(); } });
    $('#userRows').on('click', 'button[data-user]', function () { var id = Number($(this).data('user')); openUser(users.find(function (u) { return u.id === id; })); });
    $('#userForm').on('submit', function (e) { e.preventDefault(); var id = $('#userId').val(), selected = []; $('#userRoles input:checked').each(function () { selected.push(this.value); }); var data = { firstName: $('#userFirstName').val(), lastName: $('#userLastName').val(), email: $('#userEmail').val(), roles: selected }; if (id) data.enabled = $('#userEnabled').is(':checked'); else data.password = $('#userPassword').val(); StockFlow.api('/admin/users' + (id ? '/' + id : ''), { method: id ? 'PUT' : 'POST', data: data }).done(function () { $('#userModal').prop('hidden', true); load(); }).fail(function (xhr) { $('#userModalAlert').addClass('error').text(StockFlow.errorMessage(xhr)); }); });
    $('#resetUserPassword').on('click', function () { var password = window.prompt(StockFlow.t('Enter a new temporary password (at least 12 characters):')); if (password === null) return; StockFlow.api('/admin/users/' + $('#userId').val() + '/reset-password', { method: 'POST', data: { password: password } }).done(function () { $('#userModalAlert').removeClass('error').addClass('success').text(StockFlow.t('Password reset. Existing refresh sessions were revoked.')); }).fail(function (xhr) { $('#userModalAlert').addClass('error').text(StockFlow.errorMessage(xhr)); }); });
  }

  StockFlow.Users = { init: init, load: load };
})(jQuery, window.StockFlow);
