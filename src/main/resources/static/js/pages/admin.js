/* =========================================================================
   TROYA — pages/admin.js
   Confirmação antes de excluir um container (o envio é um POST real para
   /admin/containers/excluir/{id}; quem decide se pode excluir é o servidor).
   ========================================================================= */
(function () {
  'use strict';

  var Troya = window.Troya || {};
  var modalEl = document.querySelector('[data-modal-confirm]');
  var modal = modalEl && Troya.modal ? Troya.modal(modalEl) : null;
  var pending = null;

  document.querySelectorAll('form[data-confirm-delete]').forEach(function (form) {
    form.addEventListener('submit', function (e) {
      if (form.dataset.confirmed === 'true') return;
      e.preventDefault();
      var nome = form.getAttribute('data-confirm-delete');
      if (!modal) {
        if (window.confirm('Excluir o container ' + nome + '? Esta ação não pode ser desfeita.')) {
          form.dataset.confirmed = 'true';
          form.submit();
        }
        return;
      }
      pending = form;
      modalEl.querySelector('[data-confirm-name]').textContent = nome;
      modal.open();
    });
  });

  if (modalEl) {
    modalEl.querySelector('[data-confirm-ok]').addEventListener('click', function () {
      if (!pending) return;
      pending.dataset.confirmed = 'true';
      pending.submit();
    });
  }

  // Destaca a linha recém-salva
  var highlight = document.querySelector('.admin-table tr.is-highlight');
  if (highlight) highlight.scrollIntoView({ block: 'center', behavior: Troya.reduceMotion ? 'auto' : 'smooth' });
})();
