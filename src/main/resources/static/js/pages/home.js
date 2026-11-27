/* =========================================================================
   TROYA — pages/home.js
   Vitrine rotativa da hero e seletor de containers (showroom).
   Os dados são lidos dos atributos data-* do HTML, que no Spring Boot
   serão preenchidos pelo Thymeleaf a partir da lista ${destaques}.
   ========================================================================= */
(function () {
  'use strict';

  var reduceMotion = (window.Troya && window.Troya.reduceMotion) || false;

  function swapImage(img, src, alt) {
    if (img.getAttribute('src') === src) return;
    img.classList.add('is-swapping');
    var pre = new Image();
    pre.src = src;
    var done = function () {
      setTimeout(function () {
        img.src = src;
        if (alt !== undefined) img.alt = alt;
        requestAnimationFrame(function () { img.classList.remove('is-swapping'); });
      }, reduceMotion ? 0 : 260);
    };
    if (pre.complete) done();
    else { pre.onload = done; pre.onerror = done; }
  }

  /* ---------- Vitrine rotativa (hero) ---------- */
  var spot = document.querySelector('[data-spot]');
  if (spot) {
    var items = Array.prototype.map.call(spot.querySelectorAll('.hero-spot__data li'), function (li) {
      return { code: li.dataset.code, name: li.dataset.name, img: li.dataset.img, href: li.dataset.href };
    });
    var el = {
      img: spot.querySelector('[data-spot-img]'),
      link: spot.querySelector('[data-spot-link]'),
      code: spot.querySelector('[data-spot-code]'),
      name: spot.querySelector('[data-spot-name]'),
      current: spot.querySelector('[data-spot-current]'),
      total: spot.querySelector('[data-spot-total]'),
      bar: spot.querySelector('[data-spot-bar]')
    };
    var DURATION = 5200;
    var index = 0;
    var anim = null;
    var pad = function (n) { return (n < 10 ? '0' : '') + n; };

    items.forEach(function (it) { var i = new Image(); i.src = it.img; });
    el.total.textContent = pad(items.length);

    function show(i) {
      index = (i + items.length) % items.length;
      var it = items[index];
      swapImage(el.img, it.img);
      el.link.href = it.href;
      el.link.setAttribute('aria-label', 'Ver ' + it.name + ' no catálogo');
      el.code.textContent = it.code;
      el.name.textContent = it.name;
      el.current.textContent = pad(index + 1);
      runBar();
    }

    function runBar() {
      if (anim) anim.cancel();
      if (reduceMotion || !el.bar.animate) {
        clearTimeout(spot._t);
        spot._t = setTimeout(function () { show(index + 1); }, DURATION);
        return;
      }
      anim = el.bar.animate([{ transform: 'scaleX(0)' }, { transform: 'scaleX(1)' }], { duration: DURATION, easing: 'linear' });
      anim.onfinish = function () { show(index + 1); };
    }

    spot.addEventListener('mouseenter', function () { if (anim) anim.pause(); });
    spot.addEventListener('mouseleave', function () { if (anim) anim.play(); });
    spot.addEventListener('focusin', function () { if (anim) anim.pause(); });
    spot.addEventListener('focusout', function () { if (anim) anim.play(); });
    document.addEventListener('visibilitychange', function () {
      if (!anim) return;
      if (document.hidden) anim.pause(); else anim.play();
    });

    if (items.length > 1) runBar();
  }

  /* ---------- Showroom: seletor de containers ---------- */
  var showroom = document.querySelector('[data-showroom]');
  if (showroom) {
    var tabs = Array.prototype.slice.call(showroom.querySelectorAll('.showroom__item'));
    var stage = {
      img: showroom.querySelector('[data-stage-img]'),
      code: showroom.querySelector('[data-stage-code]'),
      name: showroom.querySelector('[data-stage-name]'),
      desc: showroom.querySelector('[data-stage-desc]'),
      s1: showroom.querySelector('[data-stage-spec1]'),
      s2: showroom.querySelector('[data-stage-spec2]'),
      s3: showroom.querySelector('[data-stage-spec3]'),
      quote: showroom.querySelector('[data-stage-quote]'),
      link: showroom.querySelector('[data-stage-link]')
    };
    tabs.forEach(function (t) { var i = new Image(); i.src = t.dataset.img; });

    function select(tab, focus) {
      tabs.forEach(function (t) {
        var on = t === tab;
        t.classList.toggle('is-active', on);
        t.setAttribute('aria-selected', String(on));
        t.tabIndex = on ? 0 : -1;
      });
      var d = tab.dataset;
      swapImage(stage.img, d.img, d.name);
      stage.code.textContent = d.code;
      stage.name.textContent = d.name;
      stage.desc.textContent = d.desc;
      stage.s1.textContent = d.spec1;
      stage.s2.textContent = d.spec2;
      stage.s3.textContent = d.spec3;
      stage.quote.href = (stage.quote.dataset.base || 'solicitar-cotacao.html') + '?container=' + encodeURIComponent(d.id);
      stage.link.href = (stage.link.dataset.base || 'catalogo.html') + '#eq-' + encodeURIComponent(d.slug);
      if (focus) tab.focus();
    }

    tabs.forEach(function (tab, i) {
      tab.tabIndex = tab.classList.contains('is-active') ? 0 : -1;
      tab.addEventListener('click', function () { select(tab); });
      tab.addEventListener('keydown', function (e) {
        var next = null;
        if (e.key === 'ArrowDown' || e.key === 'ArrowRight') next = tabs[(i + 1) % tabs.length];
        if (e.key === 'ArrowUp' || e.key === 'ArrowLeft') next = tabs[(i - 1 + tabs.length) % tabs.length];
        if (e.key === 'Home') next = tabs[0];
        if (e.key === 'End') next = tabs[tabs.length - 1];
        if (next) { e.preventDefault(); select(next, true); }
      });
    });
  }
})();
