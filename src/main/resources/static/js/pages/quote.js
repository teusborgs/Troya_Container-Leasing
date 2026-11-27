/* =========================================================================
   TROYA — pages/quote.js
   Formulário de cotação: validação em tempo real, máscara de telefone,
   quantidade, progresso de preenchimento, prévia do container e envio.

   Modo de envio (atributo data-mode do <form>):
   - "demo"   → nenhum dado é enviado; o sucesso é simulado no navegador.
   - "server" → após validar, o formulário é enviado ao Spring Boot (th:action),
                que valida novamente e grava no PostgreSQL.
   ========================================================================= */
(function () {
  'use strict';

  var Troya = window.Troya || {};
  var toast = Troya.toast || function () {};
  var form = document.querySelector('[data-quote-form]');
  if (!form) return;

  var $ = function (sel, scope) { return (scope || document).querySelector(sel); };
  // Campos localizados pelo id; os atributos name seguem o objeto Cotacao do backend
  // (cliente.nome, itens[0].containerId, localEntrega...).
  var byId = function (id) { return form.querySelector('#' + id); };
  var fields = {
    nome: byId('nome'),
    empresa: byId('empresa'),
    email: byId('email'),
    telefone: byId('telefone'),
    container: byId('container'),
    quantidade: byId('quantidade'),
    local: byId('local'),
    mensagem: byId('mensagem')
  };

  /* ---------- Regras de validação ---------- */
  var EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;
  var rules = {
    nome: function (v) {
      if (!v) return 'Informe o seu nome.';
      if (v.length < 3) return 'O nome deve ter ao menos 3 caracteres.';
      return '';
    },
    empresa: function (v) {
      if (!v) return 'Informe o nome da empresa.';
      if (v.length < 2) return 'Nome da empresa muito curto.';
      return '';
    },
    email: function (v) {
      if (!v) return 'Informe o e-mail.';
      if (!EMAIL_RE.test(v)) return 'Informe um e-mail válido.';
      return '';
    },
    telefone: function (v) {
      var digits = v.replace(/\D/g, '');
      if (!digits) return 'Informe o telefone.';
      if (digits.length < 10) return 'Informe o telefone completo com DDD.';
      return '';
    },
    container: function (v) { return v ? '' : 'Selecione o container de interesse.'; },
    quantidade: function (v) {
      var n = Number(v);
      if (!v) return 'Informe a quantidade.';
      if (!Number.isInteger(n) || n < 1) return 'A quantidade mínima é 1.';
      if (n > 99) return 'Para mais de 99 unidades, detalhe na mensagem.';
      return '';
    },
    local: function (v) {
      if (!v) return 'Informe o local de utilização ou entrega.';
      if (v.length < 3) return 'Descreva o local com mais detalhes.';
      return '';
    },
    mensagem: function (v) { return v.length > 1000 ? 'Limite de 1000 caracteres.' : ''; }
  };
  var required = ['nome', 'empresa', 'email', 'telefone', 'container', 'quantidade', 'local'];

  function wrapOf(input) { return input.closest('[data-field]'); }

  function validate(name, show) {
    var input = fields[name];
    var value = input.value.trim();
    var msg = rules[name](value);
    var wrap = wrapOf(input);
    var errorEl = $('[data-error]', wrap);
    if (show) {
      wrap.classList.toggle('is-invalid', !!msg);
      wrap.classList.toggle('is-valid', !msg && value !== '' && name !== 'mensagem');
      errorEl.textContent = msg;
      input.setAttribute('aria-invalid', msg ? 'true' : 'false');
      if (msg) input.setAttribute('aria-describedby', errorEl.id);
      else input.removeAttribute('aria-describedby');
    }
    return !msg;
  }

  /* ---------- Máscara de telefone (BR) ---------- */
  function maskPhone(v) {
    var d = v.replace(/\D/g, '').slice(0, 11);
    if (d.length <= 2) return d.length ? '(' + d : '';
    if (d.length <= 6) return '(' + d.slice(0, 2) + ') ' + d.slice(2);
    if (d.length <= 10) return '(' + d.slice(0, 2) + ') ' + d.slice(2, 6) + '-' + d.slice(6);
    return '(' + d.slice(0, 2) + ') ' + d.slice(2, 7) + '-' + d.slice(7);
  }
  fields.telefone.addEventListener('input', function () {
    var el = fields.telefone;
    var atEnd = el.selectionStart === el.value.length;
    el.value = maskPhone(el.value);
    if (atEnd) el.setSelectionRange(el.value.length, el.value.length);
  });

  /* ---------- Quantidade ---------- */
  form.querySelectorAll('[data-step]').forEach(function (btn) {
    btn.addEventListener('click', function () {
      var n = parseInt(fields.quantidade.value, 10) || 0;
      n = Math.min(99, Math.max(1, n + parseInt(btn.getAttribute('data-step'), 10)));
      fields.quantidade.value = n;
      fields.quantidade.dispatchEvent(new Event('input', { bubbles: true }));
    });
  });

  /* ---------- Contador da mensagem ---------- */
  var counter = $('[data-counter]', form);
  function updateCounter() {
    var len = fields.mensagem.value.length;
    counter.textContent = len + '/1000';
    counter.classList.toggle('is-near', len > 900);
  }

  /* ---------- Progresso de preenchimento ---------- */
  var bar = $('[data-progress-bar]');
  var barLabel = $('[data-progress-label]');
  function updateProgress() {
    var ok = required.filter(function (n) { return validate(n, false); }).length;
    var pct = Math.round((ok / required.length) * 100);
    bar.style.transform = 'scaleX(' + pct / 100 + ')';
    barLabel.textContent = pct + '%';
  }

  /* ---------- Prévia do container ---------- */
  var pick = $('[data-pick]');
  var pickImg = $('[data-pick-img]');
  function updatePick() {
    var opt = fields.container.selectedOptions[0];
    var has = opt && opt.value;
    var img = has ? opt.getAttribute('data-img') : '';
    $('[data-pick-code]').textContent = has ? opt.getAttribute('data-code') : '—';
    $('[data-pick-name]').textContent = has ? opt.textContent : 'Selecione no formulário';
    var qty = parseInt(fields.quantidade.value, 10);
    $('[data-pick-qty]').textContent = has && qty > 0 ? 'Quantidade: ' + qty + (qty > 1 ? ' unidades' : ' unidade') : '';
    pick.classList.toggle('has-image', !!img);
    $('[data-pick-empty]').hidden = !!img;
    if (img) {
      if (pickImg.getAttribute('src') !== img) {
        pickImg.hidden = true;
        pickImg.src = img;
        pickImg.alt = opt.textContent;
        void pickImg.offsetWidth;
        pickImg.hidden = false;
      }
    } else {
      pickImg.hidden = true;
      pickImg.removeAttribute('src');
      $('[data-pick-empty]').textContent = has ? 'Orientação da equipe comercial' : 'Nenhum container selecionado';
    }
  }

  /* ---------- Eventos dos campos ---------- */
  Object.keys(fields).forEach(function (name) {
    var input = fields[name];
    var touched = false;
    input.addEventListener('blur', function () {
      if (input.value.trim() !== '' || touched) { touched = true; validate(name, true); }
    });
    input.addEventListener('input', function () {
      // Após o primeiro erro, a validação acompanha a digitação
      if (touched || wrapOf(input).classList.contains('is-invalid')) validate(name, true);
      if (name === 'mensagem') updateCounter();
      if (name === 'quantidade') { touched = true; validate(name, true); }
      updateProgress();
      updatePick();
    });
    input.addEventListener('change', function () {
      touched = true;
      validate(name, true);
      updateProgress();
      updatePick();
    });
  });

  /* ---------- Pré-seleção via URL (?container=id) ----------
     No Spring Boot o servidor já entrega o container selecionado; isto cobre a
     visualização estática do template. */
  var pre = new URLSearchParams(window.location.search).get('container');
  if (pre && !fields.container.value && fields.container.querySelector('option[value="' + CSS.escape(pre) + '"]')) {
    fields.container.value = pre;
  }
  if (fields.container.value && !wrapOf(fields.container).classList.contains('is-invalid')) validate('container', true);
  updateCounter();
  updateProgress();
  updatePick();

  /* ---------- Envio ---------- */
  var submitBtn = $('[data-submit]', form);
  var submitLabel = $('[data-submit-label]', form);
  var success = $('[data-success]');

  form.addEventListener('submit', function (e) {
    var invalid = Object.keys(fields).filter(function (n) { return !validate(n, true); });
    if (invalid.length) {
      e.preventDefault();
      invalid.forEach(function (n) {
        var w = wrapOf(fields[n]);
        w.classList.remove('shake'); void w.offsetWidth; w.classList.add('shake');
      });
      fields[invalid[0]].focus();
      toast(invalid.length === 1 ? 'Revise 1 campo destacado.' : 'Revise os ' + invalid.length + ' campos destacados.');
      return;
    }

    if (form.getAttribute('data-mode') === 'server') { // envio real (Spring Boot)
      submitBtn.classList.add('is-loading');
      submitLabel.textContent = 'Enviando…';
      return;
    }

    e.preventDefault();
    submitBtn.classList.add('is-loading');
    submitLabel.textContent = 'Enviando…';
    setTimeout(showSuccess, 900);
  });

  function showSuccess() {
    var opt = fields.container.selectedOptions[0];
    var data = [
      ['Empresa', fields.empresa.value.trim()],
      ['E-mail', fields.email.value.trim()],
      ['Telefone', fields.telefone.value.trim()],
      ['Container', opt ? opt.textContent : ''],
      ['Quantidade', fields.quantidade.value],
      ['Local', fields.local.value.trim()]
    ];
    var dl = $('[data-success-summary]');
    dl.innerHTML = '';
    data.forEach(function (row) {
      var div = document.createElement('div');
      var dt = document.createElement('dt'); dt.textContent = row[0];
      var dd = document.createElement('dd'); dd.textContent = row[1];
      div.appendChild(dt); div.appendChild(dd); dl.appendChild(div);
    });
    $('[data-success-name]').textContent = fields.nome.value.trim().split(/\s+/)[0];
    form.hidden = true;
    success.hidden = false;
    success.focus();
    window.scrollTo({ top: 0, behavior: Troya.reduceMotion ? 'auto' : 'smooth' });
  }

  // Confirmação entregue pelo servidor após o envio (redirect com o resumo)
  if (!success.hidden) success.focus();

  $('[data-new]').addEventListener('click', function () {
    form.reset();
    form.querySelectorAll('[data-field]').forEach(function (w) { w.classList.remove('is-valid', 'is-invalid'); });
    submitBtn.classList.remove('is-loading');
    submitLabel.textContent = 'Enviar solicitação';
    success.hidden = true;
    form.hidden = false;
    updateCounter(); updateProgress(); updatePick();
    fields.nome.focus();
  });
})();
