(function ($, StockFlow) {
  'use strict';
  function requestCode() {
    $('#securityAlert').removeClass('error success').empty();
    return StockFlow.api('/auth/password-change/code', { method: 'POST' }).done(function () {
      $('#securityAlert').addClass('success').text(StockFlow.t('Verification code sent. Check your email.'));
      $('#requestChangeCodeForm').prop('hidden', true); $('#confirmChangeForm').prop('hidden', false); $('#changeCode').trigger('focus');
    }).fail(function (xhr) { $('#securityAlert').addClass('error').text(StockFlow.errorMessage(xhr)); });
  }
  function init() {
    $('#requestChangeCodeForm').on('submit', function (e) { e.preventDefault(); requestCode(); });
    $('#resendChangeCode').on('click', requestCode);
    $('#confirmChangeForm').on('submit', function (e) {
      e.preventDefault(); $('#securityAlert').removeClass('error success').empty();
      StockFlow.api('/auth/password-change/confirm', { method: 'POST', data: { code: $('#changeCode').val(), newPassword: $('#changeNewPassword').val() } })
        .done(function () { $('#securityAlert').addClass('success').text(StockFlow.t('Password changed. Redirecting you to sign in…')); window.setTimeout(function () { StockFlow.signOut(false); }, 1200); })
        .fail(function (xhr) { $('#securityAlert').addClass('error').text(StockFlow.errorMessage(xhr)); });
    });
  }
  function show() { var session = StockFlow.getSession(); $('#securityEmail').text(session.user.email); }
  StockFlow.Account = { init: init, show: show };
})(jQuery, window.StockFlow);
