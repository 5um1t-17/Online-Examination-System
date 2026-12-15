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
    button.addEventListener('click', function () {
      showPassword(input.type === 'password');
    });
    window.addEventListener('pageshow', function (event) {
      if (event.persisted) showPassword(false);
    });
    button.hidden = false;
  });
})();
