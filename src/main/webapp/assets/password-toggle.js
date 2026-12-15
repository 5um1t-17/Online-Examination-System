(function () {
  'use strict';
  document.querySelectorAll('.password-toggle').forEach(function (button) {
    var input = document.getElementById(button.getAttribute('aria-controls'));
    if (!input || input.type !== 'password') return;
    function showPassword(show) {
      input.type = show ? 'text' : 'password';
      button.setAttribute('aria-pressed', String(show));
      button.setAttribute('aria-label', show ? 'Hide password' : 'Show password');
    }
    function syncVisibility() {
      var hasPassword = input.value.length > 0;
      if (!hasPassword && input.type !== 'password') showPassword(false);
      button.hidden = !hasPassword;
    }
    input.addEventListener('input', syncVisibility);
    input.addEventListener('change', syncVisibility);
    input.addEventListener('focus', syncVisibility);
    input.addEventListener('animationstart', function (event) {
      if (event.animationName === 'password-autofill') syncVisibility();
    });
    button.addEventListener('click', function () {
      showPassword(input.type === 'password');
    });
    window.addEventListener('pageshow', function (event) {
      if (event.persisted) showPassword(false);
      syncVisibility();
    });
    if (input.form) input.form.addEventListener('reset', function () {
      window.setTimeout(syncVisibility, 0);
    });
    syncVisibility();
  });
})();
