/* =========================================================================
   TROYA — main.js
   Comportamentos globais: header, menu, navegação ativa, revelação ao rolar,
   efeitos de rolagem discretos e utilitários compartilhados (window.Troya).
   ========================================================================= */
(function () {
  'use strict';

  var root = document.documentElement;
  var reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  var Troya = (window.Troya = window.Troya || {});
  Troya.reduceMotion = reduceMotion;

  /* ---------- Header: estado ao rolar ---------- */
  var header = document.querySelector('[data-header]');
  function updateHeader() {
    if (!header) return;
    header.classList.toggle('is-scrolled', window.scrollY > 12);
  }

  /* ---------- Menu (viewports estreitos) ---------- */
  var toggle = document.querySelector('[data-menu-toggle]');
  if (toggle && header) {
    toggle.addEventListener('click', function () {
      var open = header.classList.toggle('is-menu-open');
      toggle.setAttribute('aria-expanded', String(open));
      toggle.setAttribute('aria-label', open ? 'Fechar menu' : 'Abrir menu');
    });
    document.addEventListener('keydown', function (e) {
      if (e.key === 'Escape' && header.classList.contains('is-menu-open')) toggle.click();
    });
  }

  /* ---------- Navegação ativa (fallback quando servido como HTML estático) ---------- */
  var page = document.body.getAttribute('data-page');
  var pageMap = { home: ['index', '/'], about: ['quem-somos'], catalog: ['catalogo'], quote: ['cotacao'] };
  if (page && pageMap[page] && !document.querySelector('.nav__link.is-active')) {
    document.querySelectorAll('.nav__link').forEach(function (link) {
      var href = link.getAttribute('href') || '';
      var match = pageMap[page].some(function (key) {
        return key === '/' ? href === '/' : href.indexOf(key) !== -1;
      });
      if (match) {
        link.classList.add('is-active');
        link.setAttribute('aria-current', 'page');
      }
    });
  }

  /* ---------- Revelação ao rolar ---------- */
  var revealTargets = document.querySelectorAll('.reveal, [data-steps]');
  if ('IntersectionObserver' in window && !reduceMotion) {
    var io = new IntersectionObserver(
      function (entries) {
        entries.forEach(function (entry) {
          if (entry.isIntersecting) {
            entry.target.classList.add('is-visible');
            io.unobserve(entry.target);
          }
        });
      },
      { rootMargin: '0px 0px -8% 0px', threshold: 0.12 }
    );
    revealTargets.forEach(function (el) { io.observe(el); });
  } else {
    revealTargets.forEach(function (el) { el.classList.add('is-visible'); });
  }
  Troya.reveal = function (el) { el.classList.add('is-visible'); };

  /* ---------- Texto que acende conforme a leitura ([data-words]) ---------- */
  var wordBlocks = [];
  document.querySelectorAll('[data-words]').forEach(function (block) {
    var words = block.textContent.trim().split(/\s+/);
    block.setAttribute('aria-label', words.join(' '));
    block.innerHTML = words
      .map(function (w) { return '<span class="w" aria-hidden="true">' + w + '</span>'; })
      .join(' ');
    wordBlocks.push({ el: block, words: block.querySelectorAll('.w') });
  });
  function updateWords() {
    var vh = window.innerHeight;
    wordBlocks.forEach(function (b) {
      var r = b.el.getBoundingClientRect();
      // progresso de 0 (bloco entrando por baixo) a 1 (bloco no terço superior)
      var p = (vh * 0.85 - r.top) / (vh * 0.85 - vh * 0.3 + r.height * 0.4);
      p = Math.max(0, Math.min(1, p));
      var lit = reduceMotion ? b.words.length : Math.round(p * b.words.length);
      b.words.forEach(function (w, i) { w.classList.toggle('is-lit', i < lit); });
    });
  }

  /* ---------- Parallax vertical sutil e deslocamento horizontal ---------- */
  var parallax = Array.prototype.slice.call(document.querySelectorAll('[data-parallax]'));
  var drift = Array.prototype.slice.call(document.querySelectorAll('[data-drift]'));
  function updateMotion() {
    if (reduceMotion) return;
    var vh = window.innerHeight;
    parallax.forEach(function (el) {
      var r = el.parentElement.getBoundingClientRect();
      if (r.bottom < 0 || r.top > vh) return;
      var speed = parseFloat(el.getAttribute('data-parallax')) || 0.06;
      var center = r.top + r.height / 2 - vh / 2;
      el.style.transform = 'translate3d(0,' + (-center * speed - r.height * 0.07).toFixed(1) + 'px,0)';
    });
    drift.forEach(function (el) {
      var r = el.getBoundingClientRect();
      if (r.bottom < 0 || r.top > vh) return;
      var p = Math.max(0, Math.min(1, (vh - r.top) / (vh + r.height)));
      el.style.transform = 'translate3d(' + ((1 - p) * 9 - 3).toFixed(2) + '%,0,0)';
    });
  }

  /* ---------- Loop de rolagem (rAF) ---------- */
  var ticking = false;
  function onScroll() {
    if (ticking) return;
    ticking = true;
    requestAnimationFrame(function () {
      updateHeader();
      updateWords();
      updateMotion();
      ticking = false;
    });
  }
  window.addEventListener('scroll', onScroll, { passive: true });
  window.addEventListener('resize', onScroll);
  onScroll();

  /* ---------- Ano corrente ---------- */
  document.querySelectorAll('[data-year]').forEach(function (el) {
    el.textContent = new Date().getFullYear();
  });

  /* ---------- Toast ---------- */
  var toastEl = document.querySelector('[data-toast]');
  var toastTimer;
  Troya.toast = function (message) {
    if (!toastEl) return;
    toastEl.textContent = message;
    toastEl.classList.add('is-visible');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(function () { toastEl.classList.remove('is-visible'); }, 3200);
  };

  /* ---------- Modal acessível (reutilizado pelo catálogo) ---------- */
  Troya.modal = function (modal) {
    var lastFocus = null;
    var panel = modal.querySelector('.modal__panel');
    function focusables() {
      return panel.querySelectorAll('a[href], button:not([disabled]), input, select, textarea, [tabindex]:not([tabindex="-1"])');
    }
    function onKey(e) {
      if (e.key === 'Escape') close();
      if (e.key === 'Tab') {
        var f = focusables();
        if (!f.length) return;
        var first = f[0], last = f[f.length - 1];
        if (e.shiftKey && document.activeElement === first) { e.preventDefault(); last.focus(); }
        else if (!e.shiftKey && document.activeElement === last) { e.preventDefault(); first.focus(); }
      }
    }
    function open() {
      lastFocus = document.activeElement;
      modal.classList.add('is-open');
      modal.setAttribute('aria-hidden', 'false');
      document.body.classList.add('is-locked');
      document.addEventListener('keydown', onKey);
      setTimeout(function () { var f = focusables(); if (f.length) f[0].focus(); }, 60);
    }
    function close() {
      modal.classList.remove('is-open');
      modal.setAttribute('aria-hidden', 'true');
      document.body.classList.remove('is-locked');
      document.removeEventListener('keydown', onKey);
      if (lastFocus) lastFocus.focus();
    }
    modal.querySelectorAll('[data-modal-close]').forEach(function (btn) { btn.addEventListener('click', close); });
    return { open: open, close: close, panel: panel };
  };

  /* ---------- Página carregada: dispara animações de entrada ---------- */
  function markLoaded() { requestAnimationFrame(function () { root.classList.add('is-loaded'); }); }
  if (document.readyState === 'complete') markLoaded();
  else window.addEventListener('load', markLoaded);
  // Garantia: não depende do carregamento completo de imagens
  setTimeout(function () { root.classList.add('is-loaded'); }, 900);
})();
