(function ($, StockFlow) {
  'use strict';

  if (StockFlow.restoreSession()) {
    window.location.replace('/app.html');
    return;
  }

  $('#loginForm').on('submit', function (event) {
    event.preventDefault();
    var email = $('#email').val().trim();
    var password = $('#password').val();
    if (!email || !password) {
      $('#loginAlert').addClass('error').text(StockFlow.t('Enter both your email and password.'));
      return;
    }
    $('#loginAlert').removeClass('error').empty();
    $('#loginBtn').prop('disabled', true).find('span').text('Verifying…');
    $.ajax({
      url: '/api/v1/auth/login', method: 'POST', contentType: 'application/json',
      data: JSON.stringify({ email: email, password: password })
    }).done(function (data) {
      StockFlow.saveSession(data, $('#remember').is(':checked'));
      window.location.replace('/app.html');
    }).fail(function (xhr) {
      $('#loginAlert').addClass('error').text(StockFlow.errorMessage(xhr));
    }).always(function () {
      $('#loginBtn').prop('disabled', false).find('span').text('Sign in securely');
    });
  });

  $('#togglePassword').on('click', function () {
    var input = $('#password');
    var show = input.attr('type') === 'password';
    input.attr('type', show ? 'text' : 'password');
    $(this).text(StockFlow.t(show ? 'Hide' : 'Show'));
  });
  function requestForgotCode() {
    var email = $('#forgotEmail').val().trim();
    $('#forgotAlert').removeClass('error success').empty();
    return $.ajax({ url: '/api/v1/auth/forgot-password', method: 'POST', contentType: 'application/json', data: JSON.stringify({ email: email }) })
      .done(function () { $('#forgotAlert').addClass('success').text(StockFlow.t('If that account exists, a verification code has been sent.')); $('#forgotRequestForm').prop('hidden', true); $('#forgotConfirmForm').prop('hidden', false); $('#forgotCode').trigger('focus'); })
      .fail(function (xhr) { $('#forgotAlert').addClass('error').text(StockFlow.errorMessage(xhr)); });
  }
  $('#forgotBtn').on('click', function () { $('#forgotModal').prop('hidden', false); $('#forgotEmail').val($('#email').val()); $('#forgotAlert').removeClass('error success').empty(); $('#forgotRequestForm').prop('hidden', false); $('#forgotConfirmForm').prop('hidden', true); });
  $('#closeForgot').on('click', function () { $('#forgotModal').prop('hidden', true); });
  $('#forgotRequestForm').on('submit', function (e) { e.preventDefault(); requestForgotCode(); });
  $('#resendForgotCode').on('click', requestForgotCode);
  $('#forgotConfirmForm').on('submit', function (e) {
    e.preventDefault(); $('#forgotAlert').removeClass('error success').empty();
    $.ajax({ url: '/api/v1/auth/forgot-password/confirm', method: 'POST', contentType: 'application/json', data: JSON.stringify({ email: $('#forgotEmail').val().trim(), code: $('#forgotCode').val(), newPassword: $('#forgotNewPassword').val() }) })
      .done(function () { $('#forgotAlert').addClass('success').text(StockFlow.t('Password reset. You can now sign in.')); $('#password').val('').trigger('focus'); window.setTimeout(function () { $('#forgotModal').prop('hidden', true); }, 1200); })
      .fail(function (xhr) { $('#forgotAlert').addClass('error').text(StockFlow.errorMessage(xhr)); });
  });
})(jQuery, window.StockFlow);
