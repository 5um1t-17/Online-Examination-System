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
    }
    var entry = { core: core, glow: glow, tail: tail, orbit: orbit, length: 0, duration: 6000, element: element };
    borders.push(entry);
    resize();
    if (window.ResizeObserver) new ResizeObserver(resize).observe(element);
    else window.addEventListener('resize', resize);
  }
  document.querySelectorAll('.btn-primary:not(:disabled)').forEach(function (element) {
    if (!element.closest('.auth-card')) border(element);
  });
  document.querySelectorAll('main > .auth-card').forEach(function (card) {
    var area = card.parentElement;
    area.classList.add('auth-motion-area');
    var atmosphere = document.createElement('div');
    atmosphere.className = 'auth-atmosphere';
    atmosphere.setAttribute('aria-hidden', 'true');
    var drawing = svg('svg', { viewBox: '0 0 1320 650', preserveAspectRatio: 'none', focusable: 'false' });
    var paths = [
      'M-35 410 C120 430 195 150 475 225',
      'M-45 445 C125 468 210 190 480 252',
      'M-25 475 C130 500 235 238 485 281',
      'M845 340 C1060 395 1130 115 1360 175',
      'M840 368 C1065 430 1150 150 1365 207',
      'M835 397 C1080 465 1170 190 1360 240'
    ];
    paths.forEach(function (d, index) {
      drawing.appendChild(svg('path', { d: d, 'class': 'flow-line', pathLength: '100' }));
      if (index === 1 || index === 4) {
        drawing.appendChild(svg('path', {
          d: d, pathLength: '100',
          'class': 'flow-light' + (index === 4 ? ' secondary' : '')
        }));
      }
    });
    [[110, 350], [205, 265], [315, 230], [155, 425], [1040, 350], [1150, 230], [1240, 185], [1110, 410]].forEach(function (point, index) {
      drawing.appendChild(svg('circle', {
        cx: point[0], cy: point[1], r: index % 3 === 0 ? 2 : 1.3, 'class': 'dust'
      }));
    });
    atmosphere.appendChild(drawing);
    area.insertBefore(atmosphere, card);
  });
  var animationFrame = 0;
  function animateBorders(time) {
    animationFrame = 0;
    if (reduced.matches || document.hidden) return;
    borders.forEach(function (entry) {
      if (!entry.length || !entry.element.isConnected) return;
      var progress = (time % entry.duration) / entry.duration;
      var point = entry.core.getPointAtLength(progress * entry.length);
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

  var pointer = document.createElement('div');
  pointer.className = 'motion-pointer';
  pointer.setAttribute('aria-hidden', 'true');
  pointer.innerHTML = '<svg viewBox="0 0 32 36" focusable="false"><path fill="currentColor" d="M29.4 1.9 2.8 13.4c-1.8.8-1.7 2.8.2 3.4l11 3.8 4.6 12c.7 1.9 2.8 1.9 3.4-.1l9.1-28.5c.6-2-0.1-3-1.7-2.1Z"/></svg>';
  var target = document.createElement('div');
  target.className = 'motion-target';
  target.setAttribute('aria-hidden', 'true');
  target.innerHTML = '<i></i><i></i><i></i><i></i>';
  var particles = document.createElement('div');
  particles.className = 'motion-particles';
  particles.setAttribute('aria-hidden', 'true');
  document.body.append(particles, target, pointer);
  var root = document.documentElement;
  var active = false, current = null, lastX = 0, lastY = 0, lastTime = 0;
  function hide() {
    active = false;
    current = null;
    root.classList.remove('motion-cursor-active');
    pointer.style.opacity = '0';
    target.style.opacity = '0';
    particles.replaceChildren();
  }
  function particle(x, y, dx, dy, spark) {
    if (particles.childElementCount > 80) return;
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
  function updateTarget() {
    if (!current || !current.isConnected) { target.style.opacity = '0'; return; }
    var rect = current.getBoundingClientRect();
    target.style.transform = 'translate3d(' + (rect.left - 4) + 'px,' + (rect.top - 4) + 'px,0)';
    target.style.width = (rect.width + 8) + 'px';
    target.style.height = (rect.height + 8) + 'px';
    target.style.opacity = '.55';
  }
  document.addEventListener('pointermove', function (e) {
    var el = e.target instanceof Element ? e.target : null;
    if (e.pointerType !== 'mouse' || reduced.matches || !fine.matches ||
        (el && el.closest('textarea, input:not([type="checkbox"]):not([type="radio"]):not([type="submit"]):not([type="button"]), [contenteditable="true"], select'))) {
      hide();
      return;
    }
    var now = performance.now();
    if (active && now - lastTime > 18 && Math.hypot(e.clientX - lastX, e.clientY - lastY) > 3) {
      particle(lastX, lastY, (Math.random() - .5) * 22, (Math.random() - .5) * 22, false);
      lastTime = now;
    }
    lastX = e.clientX;
    lastY = e.clientY;
    active = true;
    root.classList.add('motion-cursor-active');
    pointer.style.opacity = '1';
    pointer.style.transform = 'translate3d(' + (e.clientX - 15) + 'px,' + (e.clientY - 1) + 'px,0)';
    current = el && el.closest('a[href], button:not(:disabled), .option-row, .exam-question-choice, input[type="checkbox"], input[type="radio"]');
    if (current) updateTarget();
    else target.style.opacity = '0';
  }, { passive: true });
  document.addEventListener('pointerdown', function (e) {
    if (!active || e.pointerType !== 'mouse') return;
    for (var i = 0; i < 10; i++) {
      var angle = i * Math.PI * 2 / 10;
      var distance = 22 + Math.random() * 22;
      particle(e.clientX, e.clientY, Math.cos(angle) * distance, Math.sin(angle) * distance, true);
    }
  }, { passive: true });
  window.addEventListener('scroll', updateTarget, { passive: true, capture: true });
  window.addEventListener('resize', updateTarget);
  document.documentElement.addEventListener('pointerleave', hide);
  window.addEventListener('blur', hide);
  document.addEventListener('visibilitychange', hide);
  if (reduced.addEventListener) reduced.addEventListener('change', hide);
  if (fine.addEventListener) fine.addEventListener('change', hide);
})();
