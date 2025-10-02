/*
 * Small progressive-enhancement layer: nav drawer, theme toggle, debounced search,
 * confirm-before-delete, and the live-tracking map poll. No framework, no build step.
 */
(function () {
  'use strict';

  /* ---- mobile navigation drawer ---- */
  var sidebar = document.getElementById('sidebar');
  var backdrop = document.getElementById('sidebar-backdrop');

  function setSidebar(open) {
    if (!sidebar) return;
    sidebar.classList.toggle('-translate-x-full', !open);
    if (backdrop) backdrop.hidden = !open;
  }

  document.addEventListener('click', function (e) {
    if (e.target.closest('[data-sidebar-open]')) setSidebar(true);
    if (e.target.closest('[data-sidebar-close]')) setSidebar(false);
    if (backdrop && e.target === backdrop) setSidebar(false);
  });

  document.addEventListener('keydown', function (e) {
    if (e.key === 'Escape') setSidebar(false);
  });

  /* ---- colour theme ---- */
  document.addEventListener('click', function (e) {
    if (!e.target.closest('[data-theme-toggle]')) return;
    var dark = document.documentElement.classList.toggle('dark');
    try {
      localStorage.setItem('fleet-theme', dark ? 'dark' : 'light');
    } catch (err) { /* storage unavailable; the toggle still works for this page */ }
  });

  /* ---- search-as-you-type: submit shortly after the user stops typing ---- */
  document.querySelectorAll('input[type="search"][name="q"]').forEach(function (input) {
    var timer;
    input.addEventListener('input', function () {
      clearTimeout(timer);
      timer = setTimeout(function () { input.form.submit(); }, 450);
    });
  });

  /* ---- destructive actions ask first ---- */
  document.addEventListener('submit', function (e) {
    var form = e.target;
    var message = form.getAttribute('data-confirm');
    if (message && !window.confirm(message)) e.preventDefault();
  });

  /* ---- maintenance form: keep the line total in step with the inputs ---- */
  var totalOut = document.querySelector('[data-line-total]');
  if (totalOut) {
    var qty = document.getElementById('quantity');
    var price = document.getElementById('unitPrice');
    var disc = document.getElementById('discount');
    var recalc = function () {
      var n = function (el) { return el ? parseFloat(el.value) || 0 : 0; };
      var total = Math.max(n(qty) * n(price) - n(disc), 0);
      totalOut.textContent = total.toLocaleString(undefined, {
        minimumFractionDigits: 2, maximumFractionDigits: 2
      });
    };
    [qty, price, disc].forEach(function (el) { if (el) el.addEventListener('input', recalc); });
    recalc();
  }

  /* ---- type-dependent fields on the maintenance form ---- */
  var typeSelect = document.getElementById('type');
  if (typeSelect) {
    var expiryRow = document.querySelector('[data-expiry-row]');
    var accessoryRow = document.querySelector('[data-accessory-row]');
    var sync = function () {
      var v = typeSelect.value;
      if (expiryRow) expiryRow.hidden = !(v === 'INSURANCE' || v === 'LICENCE');
      if (accessoryRow) accessoryRow.hidden = v !== 'ACCESSORY';
    };
    typeSelect.addEventListener('change', sync);
    sync();
  }
})();
