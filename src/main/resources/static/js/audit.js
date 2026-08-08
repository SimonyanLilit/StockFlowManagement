(function ($, StockFlow) {
  'use strict';
  var events = [];

  function load() {
    $('#auditRows').html('<tr class="loading"><td colspan="6">Loading table revisions…</td></tr>');
    StockFlow.api('/audit?limit=100').done(function (data) { events = data; render(); }).fail(function (xhr) { events = []; $('#auditRows').empty(); $('#auditEmpty').prop('hidden', false).text(xhr.status === 403 ? StockFlow.t('Table revisions are visible to administrators only.') : StockFlow.errorMessage(xhr)); });
  }

  function render() {
    var filter = $('#eventFilter').val(); var escape = StockFlow.escapeHtml;
    var rows = events.filter(function (event) { return !filter || event.operation === filter; });
    $('#auditEmpty').prop('hidden', rows.length > 0).text(StockFlow.t('No table revisions match this view.'));
    $('#auditRows').html(rows.map(function (event) {
      var label = StockFlow.t({ ADD: 'Created', MOD: 'Updated', DEL: 'Deleted' }[event.operation] || event.operation);
      var snapshot = (event.firstName || '') + ' ' + (event.lastName || '') + ' · ' + (event.email || '');
      return '<tr><td><strong>#' + escape(event.revision) + '</strong></td><td><span class="badge ' + (event.operation === 'DEL' ? 'no' : 'ok') + '">' + escape(label) + '</span></td><td class="event">users / ' + escape(event.userId) + '</td><td>' + escape(snapshot.trim()) + '<br><small>' + StockFlow.t(event.enabled ? 'Enabled' : 'Disabled') + '</small></td><td>' + escape((event.roles || []).join(', ') || '—') + '</td><td>' + escape(new Intl.DateTimeFormat(StockFlow.language(), {dateStyle:'medium',timeStyle:'short'}).format(new Date(event.changedAt))) + '</td></tr>';
    }).join(''));
  }

  function init() { $('#refreshAudit').on('click', load); $('#eventFilter').on('change', render); }
  StockFlow.Audit = { init: init, load: load };
})(jQuery, window.StockFlow);
