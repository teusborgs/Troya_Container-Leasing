/* =========================================================================
   TROYA — pages/catalog.js
   Filtros, modos de visualização, ficha técnica (modal) e comparação.
   Toda a informação é lida do HTML renderizado (cards .equip), portanto o
   script funciona igualmente com os dados estáticos ou vindos do backend.
   ========================================================================= */
(function () {
  'use strict';

  var Troya = window.Troya || {};
  var toast = Troya.toast || function () {};
  var MAX_COMPARE = 3;

  var grid = document.querySelector('[data-catalog-grid]');
  if (!grid) return;

  var cards = Array.prototype.slice.call(grid.querySelectorAll('[data-equip]'));
  var emptyState = document.querySelector('[data-empty]');
  var countEl = document.querySelector('[data-result-count]');
  var categoryBtns = Array.prototype.slice.call(document.querySelectorAll('[data-filter-category]'));
  var sizeBtns = Array.prototype.slice.call(document.querySelectorAll('[data-filter-size]'));
  var viewBtns = Array.prototype.slice.call(document.querySelectorAll('[data-view]'));

  /* ---------- Utilitários ---------- */
  function cardData(card) {
    var quote = card.querySelector('.equip__actions a');
    var status = card.querySelector('.status');
    return {
      slug: card.dataset.slug,
      code: text(card, '.equip__code'),
      name: text(card, '.equip__name'),
      desc: text(card, '.equip__desc'),
      category: text(card, '.equip__top .label'),
      status: status ? status.textContent.trim() : '',
      available: status ? status.classList.contains('status--available') : false,
      img: card.querySelector('.equip__media img').getAttribute('src'),
      alt: card.querySelector('.equip__media img').getAttribute('alt'),
      quoteHref: quote ? quote.getAttribute('href') : 'cotacao.html',
      specs: Array.prototype.map.call(card.querySelectorAll('[data-sheet] > div'), function (row) {
        return { label: text(row, 'dt'), value: text(row, 'dd') };
      }),
      apps: Array.prototype.map.call(card.querySelectorAll('[data-applications] li'), function (li) {
        return li.textContent.trim();
      })
    };
  }
  function text(scope, sel) {
    var el = scope.querySelector(sel);
    return el ? el.textContent.trim() : '';
  }
  function esc(str) {
    return String(str).replace(/[&<>"']/g, function (c) {
      return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
    });
  }
  function findCard(slug) {
    for (var i = 0; i < cards.length; i++) if (cards[i].dataset.slug === slug) return cards[i];
    return null;
  }

  /* ---------- Estado inicial (URL) ---------- */
  var params = new URLSearchParams(window.location.search);
  var state = {
    category: params.get('categoria') || 'all',
    size: params.get('tamanho') || 'all',
    view: 'grid'
  };
  try { state.view = localStorage.getItem('troya.catalog.view') || 'grid'; } catch (e) { /* armazenamento indisponível */ }

  // Contagem por categoria a partir dos cards renderizados
  document.querySelectorAll('[data-count]').forEach(function (el) {
    var key = el.getAttribute('data-count');
    el.textContent = cards.filter(function (c) { return key === 'all' || c.dataset.category === key; }).length;
  });

  /* ---------- Filtros ---------- */
  function setPressed(btns, attr, value) {
    btns.forEach(function (b) { b.setAttribute('aria-pressed', String(b.getAttribute(attr) === value)); });
  }

  function render(animate) {
    var visible = 0;
    cards.forEach(function (card) {
      var show = (state.category === 'all' || card.dataset.category === state.category) &&
                 (state.size === 'all' || card.dataset.size === state.size);
      card.hidden = !show;
      if (show) {
        card.style.setProperty('--i', visible);
        if (animate) { card.style.animation = 'none'; void card.offsetWidth; card.style.animation = ''; }
        visible++;
      }
    });
    countEl.textContent = visible;
    emptyState.hidden = visible > 0;
    grid.hidden = visible === 0;
    setPressed(categoryBtns, 'data-filter-category', state.category);
    setPressed(sizeBtns, 'data-filter-size', state.size);
  }

  function update() {
    grid.classList.add('is-updating');
    setTimeout(function () {
      render(true);
      grid.classList.remove('is-updating');
    }, 180);
    // Mantém a URL compartilhável sem recarregar a página
    var p = new URLSearchParams();
    if (state.category !== 'all') p.set('categoria', state.category);
    if (state.size !== 'all') p.set('tamanho', state.size);
    var qs = p.toString();
    history.replaceState(null, '', window.location.pathname + (qs ? '?' + qs : ''));
  }

  categoryBtns.forEach(function (btn) {
    btn.addEventListener('click', function () {
      state.category = btn.getAttribute('data-filter-category');
      update();
    });
  });
  sizeBtns.forEach(function (btn) {
    btn.addEventListener('click', function () {
      state.size = btn.getAttribute('data-filter-size');
      update();
    });
  });
  var resetBtn = document.querySelector('[data-reset]');
  if (resetBtn) resetBtn.addEventListener('click', function () { state.category = 'all'; state.size = 'all'; update(); });

  /* ---------- Modo de visualização ---------- */
  function setView(view) {
    state.view = view;
    grid.classList.toggle('is-list', view === 'list');
    setPressed(viewBtns, 'data-view', view);
    try { localStorage.setItem('troya.catalog.view', view); } catch (e) { /* ignora */ }
  }
  viewBtns.forEach(function (btn) {
    btn.addEventListener('click', function () {
      grid.classList.add('is-updating');
      setTimeout(function () { setView(btn.getAttribute('data-view')); grid.classList.remove('is-updating'); }, 180);
    });
  });

  setView(state.view);
  render(false);

  /* ---------- Destaque por âncora (#eq-slug) ---------- */
  function focusHash() {
    var id = window.location.hash.slice(1);
    if (!id) return;
    var card = document.getElementById(id);
    if (!card || !card.matches('[data-equip]')) return;
    if (card.hidden) { state.category = 'all'; state.size = 'all'; render(false); }
    setTimeout(function () {
      card.scrollIntoView({ behavior: Troya.reduceMotion ? 'auto' : 'smooth', block: 'center' });
      card.classList.add('is-target');
      setTimeout(function () { card.classList.remove('is-target'); }, 2400);
    }, 250);
  }
  window.addEventListener('hashchange', focusHash);
  focusHash();

  /* ---------- Ficha técnica ---------- */
  var detailsEl = document.querySelector('[data-modal-details]');
  var details = detailsEl && Troya.modal ? Troya.modal(detailsEl) : null;
  var currentDetail = null;

  function openDetails(card) {
    if (!details) return;
    var d = cardData(card);
    currentDetail = card;
    var q = function (sel) { return detailsEl.querySelector(sel); };
    q('[data-d-img]').src = d.img;
    q('[data-d-img]').alt = d.alt;
    q('[data-d-code]').textContent = d.code;
    q('[data-d-cat]').textContent = d.category;
    q('[data-d-status]').textContent = d.status;
    q('[data-d-status]').classList.toggle('status--available', d.available);
    q('[data-d-name]').textContent = d.name;
    q('[data-d-desc]').textContent = d.desc;
    q('[data-d-specs]').innerHTML = d.specs.map(function (s) {
      return '<div><dt>' + esc(s.label) + '</dt><dd>' + esc(s.value) + '</dd></div>';
    }).join('');
    q('[data-d-apps]').innerHTML = d.apps.map(function (a) { return '<li>' + esc(a) + '</li>'; }).join('');
    q('[data-d-quote]').href = d.quoteHref;
    syncDetailCompareBtn();
    details.panel.scrollTop = 0;
    details.open();
  }

  function syncDetailCompareBtn() {
    if (!currentDetail) return;
    var btn = detailsEl.querySelector('[data-d-compare]');
    var on = currentDetail.querySelector('[data-compare]').checked;
    btn.textContent = on ? 'Remover da comparação' : 'Adicionar à comparação';
  }

  grid.addEventListener('click', function (e) {
    var btn = e.target.closest('[data-details]');
    if (btn) openDetails(btn.closest('[data-equip]'));
  });
  if (detailsEl) {
    detailsEl.querySelector('[data-d-compare]').addEventListener('click', function () {
      if (!currentDetail) return;
      var cb = currentDetail.querySelector('[data-compare]');
      cb.checked = !cb.checked;
      cb.dispatchEvent(new Event('change', { bubbles: true }));
      syncDetailCompareBtn();
    });
  }

  /* ---------- Comparação ---------- */
  var selected = [];
  var tray = document.querySelector('[data-compare-tray]');
  var slots = document.querySelector('[data-compare-slots]');
  var compareCount = document.querySelector('[data-compare-count]');
  var compareOpen = document.querySelector('[data-compare-open]');
  var compareEl = document.querySelector('[data-modal-compare]');
  var compareModal = compareEl && Troya.modal ? Troya.modal(compareEl) : null;

  grid.addEventListener('change', function (e) {
    if (!e.target.matches('[data-compare]')) return;
    var card = e.target.closest('[data-equip]');
    var slug = card.dataset.slug;
    if (e.target.checked) {
      if (selected.length >= MAX_COMPARE) {
        e.target.checked = false;
        toast('Compare até ' + MAX_COMPARE + ' equipamentos por vez.');
        syncDetailCompareBtn();
        return;
      }
      selected.push(slug);
    } else {
      selected = selected.filter(function (s) { return s !== slug; });
    }
    card.classList.toggle('is-compared', e.target.checked);
    renderTray();
  });

  function setCompared(slug, on) {
    var card = findCard(slug);
    if (!card) return;
    card.querySelector('[data-compare]').checked = on;
    card.classList.toggle('is-compared', on);
  }

  function renderTray() {
    tray.hidden = selected.length === 0;
    compareCount.textContent = selected.length;
    compareOpen.classList.toggle('is-disabled', selected.length < 2);
    compareOpen.setAttribute('aria-disabled', String(selected.length < 2));
    var html = '';
    for (var i = 0; i < MAX_COMPARE; i++) {
      var slug = selected[i];
      if (slug) {
        var d = cardData(findCard(slug));
        html += '<li class="compare-slot" title="' + esc(d.name) + '">' +
          '<img class="photo-product" src="' + esc(d.img) + '" alt="">' +
          '<button class="compare-slot__remove" type="button" data-remove="' + esc(slug) + '" aria-label="Remover ' + esc(d.name) + ' da comparação">' +
          '<svg class="icon" viewBox="0 0 24 24" aria-hidden="true"><path d="M6 6l12 12M18 6 6 18"/></svg></button></li>';
      } else {
        html += '<li class="compare-slot compare-slot--empty" aria-hidden="true"></li>';
      }
    }
    slots.innerHTML = html;
  }

  slots.addEventListener('click', function (e) {
    var btn = e.target.closest('[data-remove]');
    if (!btn) return;
    var slug = btn.getAttribute('data-remove');
    selected = selected.filter(function (s) { return s !== slug; });
    setCompared(slug, false);
    renderTray();
  });

  document.querySelector('[data-compare-clear]').addEventListener('click', function () {
    selected.forEach(function (s) { setCompared(s, false); });
    selected = [];
    renderTray();
  });

  compareOpen.addEventListener('click', function () {
    if (selected.length < 2) { toast('Selecione ao menos dois equipamentos para comparar.'); return; }
    var items = selected.map(function (s) { return cardData(findCard(s)); });
    var labels = items[0].specs.map(function (s) { return s.label; });

    var head = '<thead><tr><th scope="col"><span class="sr-only">Especificação</span></th>' +
      items.map(function (d) {
        return '<th scope="col"><div class="compare-col">' +
          '<div class="compare-col__img"><img class="photo-product" src="' + esc(d.img) + '" alt=""></div>' +
          '<span class="code">' + esc(d.code) + '</span>' +
          '<span class="compare-col__name">' + esc(d.name) + '</span>' +
          '</div></th>';
      }).join('') + '</tr></thead>';

    var body = '<tbody>' + labels.map(function (label, i) {
      var values = items.map(function (d) { return d.specs[i] ? d.specs[i].value : '—'; });
      var same = values.every(function (v) { return v === values[0]; });
      return '<tr class="' + (same ? 'is-same' : 'is-diff') + '"><th scope="row">' + esc(label) + '</th>' +
        values.map(function (v) { return '<td>' + esc(v) + '</td>'; }).join('') + '</tr>';
    }).join('') +
      '<tr><th scope="row">Disponibilidade</th>' + items.map(function (d) { return '<td>' + esc(d.status) + '</td>'; }).join('') + '</tr>' +
      '<tr><th scope="row"><span class="sr-only">Ação</span></th>' + items.map(function (d) {
        return '<td><a class="btn btn--primary btn--sm" href="' + esc(d.quoteHref) + '">Solicitar cotação</a></td>';
      }).join('') + '</tr></tbody>';

    compareEl.querySelector('[data-compare-table]').innerHTML = head + body;
    if (compareModal) compareModal.open();
  });

  // Restaura seleção caso o navegador preserve o estado dos checkboxes
  cards.forEach(function (card) {
    var cb = card.querySelector('[data-compare]');
    if (cb.checked && selected.length < MAX_COMPARE) { selected.push(card.dataset.slug); card.classList.add('is-compared'); }
    else cb.checked = false;
  });
  renderTray();
})();
