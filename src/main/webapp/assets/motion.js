(function () {
  'use strict';
  var reduced = window.matchMedia('(prefers-reduced-motion: reduce)');
  var fine = window.matchMedia('(hover: hover) and (pointer: fine)');
  var particles = document.createElement('div');
  particles.className = 'motion-particles';
  particles.setAttribute('aria-hidden', 'true');
  document.body.append(particles);
  var active = false, lastX = 0, lastY = 0, lastTime = 0;
  function hide() {
    active = false;
    if (particles.childElementCount) particles.replaceChildren();
  }
  function particle(x, y, dx, dy, spark) {
    if (particles.childElementCount >= 16) return;
    var p = document.createElement('span');
    p.className = 'motion-particle' + (spark ? ' spark' : '');
    p.style.left = x + 'px';
    p.style.top = y + 'px';
    p.style.setProperty('--dx', dx + 'px');
    p.style.setProperty('--dy', dy + 'px');
    p.style.setProperty('--turn', (Math.random() * 180 - 90) + 'deg');
    p.style.setProperty('--life', spark ? '.65s' : '.45s');
    particles.appendChild(p);
    p.addEventListener('animationend', function () { p.remove(); }, { once: true });
  }
  document.addEventListener('pointermove', function (e) {
    var el = e.target instanceof Element ? e.target : null;
    if (e.pointerType !== 'mouse' || reduced.matches || !fine.matches ||
        (el && el.closest('textarea, input:not([type="checkbox"]):not([type="radio"]):not([type="submit"]):not([type="button"]), [contenteditable="true"], select'))) {
      hide();
      return;
    }
    var now = performance.now();
    if (active && now - lastTime > 45 && Math.hypot(e.clientX - lastX, e.clientY - lastY) > 5) {
      particle(lastX, lastY, (Math.random() - .5) * 12, (Math.random() - .5) * 12, false);
      lastTime = now;
    }
    lastX = e.clientX;
    lastY = e.clientY;
    active = true;
  }, { passive: true });
  document.addEventListener('pointerdown', function (e) {
    if (reduced.matches || !fine.matches || e.pointerType !== 'mouse') return;
    if (e.target instanceof Element && e.target.closest('input, textarea, [contenteditable="true"]')) return;
    for (var i = 0; i < 4; i++) {
      var angle = i * Math.PI * 2 / 4;
      var distance = 12 + Math.random() * 10;
      particle(e.clientX, e.clientY, Math.cos(angle) * distance, Math.sin(angle) * distance, true);
    }
  }, { passive: true });
  document.documentElement.addEventListener('pointerleave', hide);
  window.addEventListener('blur', hide);
  document.addEventListener('visibilitychange', hide);
  if (reduced.addEventListener) reduced.addEventListener('change', hide);
  if (fine.addEventListener) fine.addEventListener('change', hide);
})();
