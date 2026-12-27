(() => {
  function formatUzs(value) {
    return String(value).split('.')[0].replace(/\B(?=(\d{3})+(?!\d))/g, ' ');
  }

  function setupHistory(doc) {
    const panel = doc.getElementById('panel-history') || doc.getElementById('m-panel-history');
    const article = panel?.querySelector('article');
    if (!panel || !article) return;
    const list = doc.createElement('div');
    list.className = 'flex flex-col gap-gutter-sm';
    list.setAttribute('aria-live', 'polite');
    const message = article.querySelector('p');
    if (message) message.hidden = true;
    if (message?.previousElementSibling?.matches('span.material-symbols-outlined')) {
      message.previousElementSibling.hidden = true;
    }
    const emptyContainer = message?.closest('.rounded-md');
    if (emptyContainer) emptyContainer.hidden = true;
    const header = article.querySelector('header');
    const apiBadge = Array.from(header?.querySelectorAll('span') || [])
      .find((badge) => badge.textContent.trim() === 'API ulanmagan');
    if (apiBadge) {
      apiBadge.textContent = 'API ulangan';
      apiBadge.classList.remove('bg-warning-container', 'text-on-warning-container');
      apiBadge.classList.add('bg-success-container', 'text-on-success-container');
    }
    if (header) header.after(list);
    else article.append(list);

    async function refresh() {
      try {
        const page = await AttoApi.request('/api/v1/transactions?page=0&size=20');
        list.replaceChildren();
        if (!page.items?.length) {
          const empty = doc.createElement('p');
          empty.className = 'rounded-md bg-light-surface-container-low p-gutter-md text-center font-body text-body-md text-light-on-surface-variant';
          empty.textContent = 'Hozircha tranzaksiyalar yo‘q.';
          list.append(empty);
          return;
        }
        page.items.forEach((transaction) => {
          const row = doc.createElement('article');
          row.className = 'flex flex-wrap items-center justify-between gap-gutter-sm rounded-md bg-light-surface-container-low p-gutter-md';
          const title = doc.createElement('div');
          title.className = 'flex flex-col gap-gutter-xs';
          const kind = doc.createElement('strong');
          kind.className = 'font-label text-label-lg text-light-on-surface';
          kind.textContent = transaction.type === 'TOP_UP' ? 'Test balans to‘ldirish' : 'Transport to‘lovi';
          const date = doc.createElement('span');
          date.className = 'font-label text-label-sm text-light-on-surface-variant';
          date.textContent = `${new Date(transaction.occurredAt).toLocaleString('uz-UZ')} · ${transaction.mode}`;
          title.append(kind, date);
          const amount = doc.createElement('strong');
          amount.className = 'font-mono text-mono-sm text-light-on-surface';
          amount.textContent = `${transaction.type === 'TOP_UP' ? '+' : '−'}${formatUzs(transaction.amount)} ${transaction.currency}`;
          row.append(title, amount);
          list.append(row);
        });
      } catch (error) {
        if (error.status === 401) return window.location.replace('/atto_kirish.html');
        const empty = doc.createElement('p');
        empty.className = 'rounded-md bg-light-error-container p-gutter-md text-light-on-error-container font-body text-body-md';
        empty.textContent = error.status ? 'Tranzaksiyalarni yuklab bo‘lmadi.' : 'Server bilan bog‘lanib bo‘lmadi. Tarixni ko‘rsatib bo‘lmadi.';
        list.replaceChildren(empty);
      }
    }

    doc.addEventListener('atto:transactions-refresh', refresh);
    refresh();
  }

  document.addEventListener('atto:screen-ready', (event) => {
    if (event.detail.name === 'passenger') setupHistory(event.detail.document);
  });
})();