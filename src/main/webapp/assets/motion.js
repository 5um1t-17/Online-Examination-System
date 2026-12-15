(function () {
  'use strict';
  var star = '<svg viewBox="0 0 24 24" aria-hidden="true" focusable="false"><path fill="currentColor" d="M12 0c1.4 7 3.7 9.8 12 12-8.3 2.2-10.6 5-12 12C10.6 17 8.3 14.2 0 12 8.3 9.8 10.6 7 12 0Z"/></svg>';
  var reduced = window.matchMedia('(prefers-reduced-motion: reduce)');
  var finePointer = window.matchMedia('(hover: hover) and (pointer: fine)');
  document.querySelectorAll('.auth-card, .btn-primary:not(:disabled)').forEach(function (element) {
    element.classList.add('motion-star');
    var track = document.createElement('span');
    track.className = 'star-track';
    track.setAttribute('aria-hidden', 'true');
    track.innerHTML = star;
    var echo = track.firstElementChild.cloneNode(true);
    echo.classList.add('star-echo');
    track.appendChild(echo);
    element.appendChild(track);
  });

  var cursor = document.createElement('div');
  cursor.className = 'exam-cursor';
  cursor.setAttribute('aria-hidden', 'true');
  cursor.innerHTML = star;
  var ring = document.createElement('div');
  ring.className = 'exam-cursor-ring';
  ring.setAttribute('aria-hidden', 'true');
  document.body.appendChild(ring);
  document.body.appendChild(cursor);
  var root = document.documentElement;
  var x = 0, y = 0, rx = 0, ry = 0, frame = 0, visible = false;
  function hide() {
    visible = false;
    root.classList.remove('custom-cursor-active');
    cursor.classList.remove('is-visible');
    ring.classList.remove('is-visible', 'is-interactive', 'is-clicking');
    if (frame) cancelAnimationFrame(frame);
    frame = 0;
  }
  function animate() {
    frame = 0;
    if (!visible) return;
    rx += (x - rx) * .22;
    ry += (y - ry) * .22;
    ring.style.transform = 'translate3d(' + (rx - 15) + 'px,' + (ry - 15) + 'px,0)';
    if (Math.abs(x - rx) + Math.abs(y - ry) > .2) frame = requestAnimationFrame(animate);
  }
  document.addEventListener('pointermove', function (event) {
    if (event.pointerType !== 'mouse' || reduced.matches || !finePointer.matches) {
      hide();
      return;
    }
    var target = event.target instanceof Element ? event.target : null;
    var editing = target && target.closest('textarea, [contenteditable="true"], input:not([type="checkbox"]):not([type="radio"]):not([type="submit"]):not([type="button"])');
    if (editing) { hide(); return; }
    x = event.clientX;
    y = event.clientY;
    if (!visible) { rx = x; ry = y; }
    visible = true;
    root.classList.add('custom-cursor-active');
    cursor.classList.add('is-visible');
    ring.classList.add('is-visible');
    ring.classList.toggle('is-interactive', !!(target && target.closest('a, button, label, select, [role="button"], .option-row')));
    cursor.style.transform = 'translate3d(' + (x - 11) + 'px,' + (y - 11) + 'px,0)';
    if (!frame) frame = requestAnimationFrame(animate);
  }, { passive: true });
  document.addEventListener('pointerdown', function () { if (visible) ring.classList.add('is-clicking'); }, { passive: true });
  document.addEventListener('pointerup', function () { ring.classList.remove('is-clicking'); }, { passive: true });
  document.documentElement.addEventListener('pointerleave', hide);
  window.addEventListener('blur', hide);
  document.addEventListener('visibilitychange', hide);
  if (reduced.addEventListener) reduced.addEventListener('change', hide);
  if (finePointer.addEventListener) finePointer.addEventListener('change', hide);
})();
