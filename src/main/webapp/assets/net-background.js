(function () {
  'use strict';
  var reduced = window.matchMedia('(prefers-reduced-motion: reduce)');
  var small = window.matchMedia('(max-width: 700px)');
  var stage = document.createElement('div');
  stage.className = 'net-background';
  stage.setAttribute('aria-hidden', 'true');
  var effect = null;
  var currentConfig = '';

  function stop() {
    if (!effect) return;
    var renderer = effect.renderer;
    effect.destroy();
    if (renderer) {
      renderer.dispose();
      if (renderer.forceContextLoss) renderer.forceContextLoss();
    }
    effect = null;
    currentConfig = '';
    stage.replaceChildren();
  }

  function start() {
    if (reduced.matches || document.hidden || !window.VANTA || !window.THREE) {
      stop();
      return;
    }
    var light = document.documentElement.dataset.theme === 'light';
    var config = String(light) + ':' + String(small.matches);
    if (effect && config === currentConfig) return;
    stop();
    try {
      effect = window.VANTA.NET({
        el: stage,
        THREE: window.THREE,
        mouseControls: true,
        touchControls: false,
        gyroControls: false,
        minHeight: 200,
        minWidth: 200,
        scale: 1.5,
        scaleMobile: 2.5,
        color: light ? 0xa34b61 : 0xe36b83,
        backgroundColor: light ? 0xf1edeb : 0x090809,
        points: small.matches ? 7 : 9,
        maxDistance: 19,
        spacing: 18,
        showDots: true
      });
      currentConfig = config;
    } catch (error) {
      stage.replaceChildren();
    }
  }

  if (!window.VANTA || !window.THREE) return;
  document.body.prepend(stage);
  document.body.classList.add('has-net-background');
  start();
  new MutationObserver(start).observe(document.documentElement, {
    attributes: true,
    attributeFilter: ['data-theme']
  });
  document.addEventListener('visibilitychange', start);
  if (reduced.addEventListener) reduced.addEventListener('change', start);
  if (small.addEventListener) small.addEventListener('change', start);
  window.addEventListener('pagehide', stop);
  window.addEventListener('pageshow', start);
})();
