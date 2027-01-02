(() => {
  'use strict';
  const fmt = new Intl.NumberFormat('vi-VN');
  const build = document.getElementById('build-options');
  if (build) {
    build.addEventListener('change', () => {
      let total = 0;
      build.querySelectorAll('[data-build-part]').forEach(select => {
        total += Number(select.selectedOptions[0]?.dataset.price || 0);
      });
      const label = document.querySelector('[data-build-total]');
      if (label) label.textContent = fmt.format(total) + ' ₫ (tạm tính)';
      document.querySelector('[data-build-dirty]')?.classList.remove('d-none');
      const cart = document.querySelector('[data-build-cart]');
      if (cart) cart.disabled = true;
    });
  }
  const compare = document.querySelector('[data-compare-form]');
  if (compare) {
    const checks = Array.from(compare.querySelectorAll('[data-compare-check]'));
    const count = compare.querySelector('[data-compare-count]');
    const refresh = () => {
      const selected = checks.filter(c => c.checked).length;
      checks.forEach(c => c.disabled = !c.checked && selected >= 4);
      if (count) count.textContent = selected + '/4 sản phẩm';
    };
    checks.forEach(c => c.addEventListener('change', refresh));
    refresh();
    const normalize = s => s.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/đ/g,'d');
    compare.querySelector('[data-compare-search]')?.addEventListener('input', e => {
      const q = normalize(e.target.value);
      compare.querySelectorAll('[data-search]').forEach(row => row.hidden = !normalize(row.dataset.search).includes(q));
    });
  }
  // Native DOM bars: no external CDN or inline script, compatible with the existing CSP.
  document.querySelectorAll('[data-chart]').forEach(chart => {
    const rows = Array.from(chart.querySelectorAll('[data-chart-value]'));
    const max = Math.max(1, ...rows.map(r => Number(r.dataset.chartValue) || 0));
    rows.forEach(r => {
      const value = Math.max(0, Number(r.dataset.chartValue) || 0);
      const bar = r.querySelector('[data-chart-bar]');
      if (bar) bar.style.width = Math.min(100, value * 100 / max) + '%';
    });
  });
})();
