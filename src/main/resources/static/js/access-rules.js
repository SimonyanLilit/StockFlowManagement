(function ($, StockFlow) {
  'use strict';
  var rules = [], roles = [];

  function load() {
    $('#accessRuleRows').html('<tr class="loading"><td colspan="7">' + StockFlow.t('Loading access rules…') + '</td></tr>');
    StockFlow.api('/admin/access-rules').done(function (data) { rules = data; render(); })
      .fail(function (xhr) { $('#accessRuleRows').html('<tr><td colspan="7">' + StockFlow.escapeHtml(StockFlow.errorMessage(xhr)) + '</td></tr>'); });
  }

  function render() {
    var escape = StockFlow.escapeHtml;
    $('#accessRuleEmpty').prop('hidden', rules.length > 0);
    $('#accessRuleRows').html(rules.map(function (rule) {
      return '<tr><td><strong>' + rule.priority + '</strong></td><td>' + escape(rule.name) + '</td><td><span class="badge ok">' + escape(rule.httpMethod || 'ANY') + '</span></td><td><code>' + escape(rule.pathPattern) + '</code></td><td>' + escape(rule.roles.join(', ')) + '</td><td><span class="badge ' + (rule.enabled ? 'ok' : 'no') + '">' + StockFlow.t(rule.enabled ? 'Enabled' : 'Disabled') + '</span></td><td><div class="row-actions"><button data-rule="' + rule.id + '">' + StockFlow.t('Edit') + '</button></div></td></tr>';
    }).join(''));
  }

  function roleLabel(role) { return StockFlow.t({ ADMIN: 'Administrator', MANAGER: 'Manager', WAREHOUSE_EMPLOYEE: 'Warehouse employee', VIEWER: 'Viewer' }[role] || role); }

  function openRule(rule) {
    function show() {
      $('#accessRuleModal').prop('hidden', false); $('#accessRuleAlert').removeClass('error success').empty();
      $('#accessRuleModalTitle').text(StockFlow.t(rule ? 'Edit access rule' : 'Add access rule')); $('#accessRuleId').val(rule ? rule.id : '');
      $('#accessRuleName').val(rule ? rule.name : ''); $('#accessRulePriority').val(rule ? rule.priority : 100); $('#accessRuleMethod').val(rule ? rule.httpMethod || '' : '');
      $('#accessRulePath').val(rule ? rule.pathPattern : ''); $('#accessRuleEnabled').prop('checked', rule ? rule.enabled : true); $('#deleteAccessRule').prop('hidden', !rule);
      $('#accessRuleRoles').html(roles.map(function (role) { var checked = rule && rule.roles.indexOf(role) >= 0; return '<label><input type="checkbox" value="' + role + '" ' + (checked ? 'checked' : '') + '> ' + StockFlow.escapeHtml(roleLabel(role)) + '</label>'; }).join(''));
    }
    if (roles.length) show(); else StockFlow.api('/admin/roles').done(function (data) { roles = data; show(); }).fail(function (xhr) { window.alert(StockFlow.errorMessage(xhr)); });
  }

  function init() {
    $('#addAccessRuleBtn').on('click', function () { openRule(null); });
    $('#accessRuleRows').on('click', 'button[data-rule]', function () { var id = Number($(this).data('rule')); openRule(rules.find(function (rule) { return rule.id === id; })); });
    $('#accessRuleForm').on('submit', function (event) {
      event.preventDefault(); var id = $('#accessRuleId').val(), selected = [];
      $('#accessRuleRoles input:checked').each(function () { selected.push(this.value); });
      var data = { name: $('#accessRuleName').val(), pathPattern: $('#accessRulePath').val(), httpMethod: $('#accessRuleMethod').val() || null, priority: Number($('#accessRulePriority').val()), enabled: $('#accessRuleEnabled').is(':checked'), roles: selected };
      StockFlow.api('/admin/access-rules' + (id ? '/' + id : ''), { method: id ? 'PUT' : 'POST', data: data })
        .done(function () { $('#accessRuleModal').prop('hidden', true); load(); })
        .fail(function (xhr) { $('#accessRuleAlert').addClass('error').text(StockFlow.errorMessage(xhr)); });
    });
    $('#deleteAccessRule').on('click', function () {
      if (!window.confirm(StockFlow.t('Delete this access rule? Requests that no longer match another rule will be denied.'))) return;
      StockFlow.api('/admin/access-rules/' + $('#accessRuleId').val(), { method: 'DELETE' })
        .done(function () { $('#accessRuleModal').prop('hidden', true); load(); })
        .fail(function (xhr) { $('#accessRuleAlert').addClass('error').text(StockFlow.errorMessage(xhr)); });
    });
  }

  StockFlow.AccessRules = { init: init, load: load };
})(jQuery, window.StockFlow);
