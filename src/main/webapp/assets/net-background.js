(function () {
  'use strict';
  var reduced = window.matchMedia('(prefers-reduced-motion: reduce)');
  var stage = document.createElement('div');
  stage.className = 'net-background';
  stage.setAttribute('aria-hidden', 'true');
  var effect = null;
  var resizeTimer = 0;
  var resizeHandler = null;
  var stageObserver = null;
  var viewport = window.visualViewport;
  var theme = '';

  function stop() {
    if (!effect) return;
    if (resizeHandler) window.removeEventListener('resize', resizeHandler);
    if (resizeHandler && viewport) viewport.removeEventListener('resize', resizeHandler);
    if (stageObserver) stageObserver.disconnect();
    stageObserver = null;
    window.clearTimeout(resizeTimer);
    resizeHandler = null;
    var renderer = effect.renderer;
    effect.destroy();
    if (renderer) {
      renderer.dispose();
    }
    effect = null;
    theme = '';
    stage.replaceChildren();
  }

  function applyTheme(light) {
    var nextTheme = light ? 'light' : 'dark';
    if (theme === nextTheme) return;
    var color = light ? 0xa92e42 : 0xbf3047;
    effect.options.color = color;
    effect.options.backgroundColor = light ? 0xf1edeb : 0x090809;
    effect.points.forEach(function (point) {
      if (point.material) point.material.color.setHex(color);
    });
    effect.blending = light ? 'subtractive' : 'additive';
    effect.linesMesh.material.blending = light ? window.THREE.NormalBlending : window.THREE.AdditiveBlending;
    effect.linesMesh.material.needsUpdate = true;
    theme = nextTheme;
  }

  function stabilizeRenderer() {
    // Keep Vanta's canvas size stable during bursts of viewport resize events.
    window.removeEventListener('resize', effect.resize);
    resizeHandler = function () {
      window.clearTimeout(resizeTimer);
      resizeTimer = window.setTimeout(function () {
        if (effect) effect.resize();
      }, 160);
    };
    window.addEventListener('resize', resizeHandler, { passive: true });
    if (viewport) viewport.addEventListener('resize', resizeHandler, { passive: true });
    if (window.ResizeObserver) {
      stageObserver = new ResizeObserver(resizeHandler);
      stageObserver.observe(stage);
    }

    // The network moves on its own. Limit rendering work on high-refresh displays.
    var renderFrame = effect.animationLoop;
    var lastFrame = 0;
    effect.animationLoop = function (time) {
      if (time - lastFrame < 33) {
        effect.req = window.requestAnimationFrame(effect.animationLoop);
        return;
      }
      lastFrame = time;
      renderFrame();
    };
  }

  function start() {
    if (reduced.matches || !window.VANTA || !window.THREE) {
      stop();
      return;
    }
    var light = document.documentElement.dataset.theme === 'light';
    if (effect) {
      applyTheme(light);
      return;
    }
    if (document.hidden) return;
    try {
      effect = window.VANTA.NET({
        el: stage,
        THREE: window.THREE,
        mouseControls: true,
        mouseEase: true,
        touchControls: false,
        gyroControls: false,
        minHeight: 200,
        minWidth: 200,
        scale: 1.75,
        scaleMobile: 2.5,
        color: light ? 0xa92e42 : 0xbf3047,
        backgroundColor: light ? 0xf1edeb : 0x090809,
        backgroundAlpha: 0,
        points: 8,
        maxDistance: 19,
        spacing: 18,
        showDots: true
      });
      theme = light ? 'light' : 'dark';
      stabilizeRenderer();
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
  window.addEventListener('pagehide', stop);
  window.addEventListener('pageshow', start);
})();
