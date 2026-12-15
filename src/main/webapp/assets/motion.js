(function () {
  'use strict';
  var ns = 'http://www.w3.org/2000/svg';
  function svg(name, attrs) {
    var el = document.createElementNS(ns, name);
    Object.keys(attrs || {}).forEach(function (key) { el.setAttribute(key, attrs[key]); });
    return el;
  }
  var reduced = window.matchMedia('(prefers-reduced-motion: reduce)');
  var fine = window.matchMedia('(hover: hover) and (pointer: fine)');
  var borders = [];
  function border(element) {
    var effect = svg('svg', { 'class': 'border-effect', 'aria-hidden': 'true', focusable: 'false' });
    var glow = svg('path', { 'class': 'border-glow', pathLength: '100' });
    var tail = svg('path', { 'class': 'border-tail', pathLength: '100' });
    var core = svg('path', { 'class': 'border-core', pathLength: '100' });
    var orbit = svg('g', {});
    var flare = svg('g', { 'class': 'star-flare' });
    flare.appendChild(svg('path', { 'class': 'orbit-star', d: 'M0 -7 Q1 -1 7 0 Q1 1 0 7 Q-1 1 -7 0 Q-1 -1 0 -7Z' }));
    orbit.appendChild(flare);
    effect.appendChild(glow);
    effect.appendChild(tail);
    effect.appendChild(core);
    effect.appendChild(orbit);
    element.classList.add('motion-star');
    element.appendChild(effect);
    function resize() {
      var w = element.offsetWidth, h = element.offsetHeight;
      if (!w || !h) return;
      var r = Math.min(parseFloat(getComputedStyle(element).borderTopLeftRadius) || 10, w / 2, h / 2);
      var a = 2, b = w - 2, c = h - 2;
      r = Math.max(1, r - a);
      var d = 'M' + (a + r) + ' ' + a + ' H' + (b - r) +
        ' Q' + b + ' ' + a + ' ' + b + ' ' + (a + r) +
        ' V' + (c - r) + ' Q' + b + ' ' + c + ' ' + (b - r) + ' ' + c +
        ' H' + (a + r) + ' Q' + a + ' ' + c + ' ' + a + ' ' + (c - r) +
        ' V' + (a + r) + ' Q' + a + ' ' + a + ' ' + (a + r) + ' ' + a + ' Z';
      effect.setAttribute('viewBox', '0 0 ' + w + ' ' + h);
      glow.setAttribute('d', d);
      tail.setAttribute('d', d);
      core.setAttribute('d', d);
      var seconds = element.classList.contains('auth-card') ? 6 : 4.5;
      entry.length = core.getTotalLength();
      entry.duration = seconds * 1000;
      entry.points = [];
      for (var i = 0; i <= 128; i++) {
        var point = core.getPointAtLength(entry.length * i / 128);
        entry.points.push({ x: point.x, y: point.y });
      }
    }
    var entry = { core: core, glow: glow, tail: tail, orbit: orbit, length: 0, duration: 6000, element: element, points: [] };
    borders.push(entry);
    resize();
    if (window.ResizeObserver) new ResizeObserver(resize).observe(element);
    else window.addEventListener('resize', resize);
  }
  document.querySelectorAll('.btn-primary:not(:disabled)').forEach(function (element) {
    if (!element.closest('.auth-card')) border(element);
  });
  var animationFrame = 0, lastBorderFrame = 0;
  function animateBorders(time) {
    animationFrame = 0;
    if (reduced.matches || document.hidden) return;
    if (time - lastBorderFrame < 33) {
      animationFrame = requestAnimationFrame(animateBorders);
      return;
    }
    lastBorderFrame = time;
    borders.forEach(function (entry) {
      if (!entry.points.length || !entry.element.isConnected) return;
      var progress = (time % entry.duration) / entry.duration;
      var position = progress * 128;
      var index = Math.floor(position), fraction = position - index;
      var start = entry.points[index], end = entry.points[index + 1];
      var point = { x: start.x + (end.x - start.x) * fraction, y: start.y + (end.y - start.y) * fraction };
      entry.core.style.strokeDashoffset = String(4 - progress * 100);
      entry.tail.style.strokeDashoffset = String(11 - progress * 100);
      entry.glow.style.strokeDashoffset = String(16 - progress * 100);
      entry.orbit.setAttribute('transform', 'translate(' + point.x + ' ' + point.y + ')');
    });
    animationFrame = requestAnimationFrame(animateBorders);
  }
  function resumeBorders() {
    if (animationFrame) cancelAnimationFrame(animationFrame);
    animationFrame = 0;
    if (!reduced.matches && !document.hidden && borders.length) animationFrame = requestAnimationFrame(animateBorders);
  }
  resumeBorders();
  document.addEventListener('visibilitychange', resumeBorders);
  if (reduced.addEventListener) reduced.addEventListener('change', resumeBorders);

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
