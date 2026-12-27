(() => {
  function setText(element, text) {
    element.textContent = text;
  }

  function setupCards(doc) {
    const panel = doc.getElementById('panel-cards') || doc.getElementById('m-panel-cards');
    const article = panel?.querySelector('article');
    if (!panel || !article) return;
    const header = article.querySelector('header');
    const apiBadge = Array.from(header?.querySelectorAll('span') || [])
      .find((badge) => badge.textContent.trim() === 'API ulanmagan');
    if (apiBadge) {
      apiBadge.textContent = 'API ulangan';
      apiBadge.classList.remove('bg-warning-container', 'text-on-warning-container');
      apiBadge.classList.add('bg-success-container', 'text-on-success-container');
    }
    const form = doc.createElement('form');
    form.className = 'flex flex-col gap-gutter-sm';
    form.setAttribute('aria-label', 'Transport kartasini qo‘shish');

    const numberLabel = doc.createElement('label');
    numberLabel.className = 'flex flex-col gap-gutter-xs';
    const numberCaption = doc.createElement('span');
    numberCaption.className = 'font-label text-label-lg text-light-on-surface';
    setText(numberCaption, 'Transport karta raqami');
    const numberInput = doc.createElement('input');
    numberInput.type = 'text';
    numberInput.inputMode = 'numeric';
    numberInput.autocomplete = 'off';
    numberInput.required = true;
    numberInput.maxLength = 32;
    numberInput.placeholder = 'Karta raqamini kiriting';
    numberInput.className = 'w-full rounded-md border border-light-outline-variant bg-light-surface-container-lowest px-gutter-md py-gutter-sm font-body text-body-md text-light-on-surface';
    numberLabel.append(numberCaption, numberInput);

    const typeLabel = doc.createElement('label');
    typeLabel.className = 'flex flex-col gap-gutter-xs';
    const typeCaption = doc.createElement('span');
    typeCaption.className = 'font-label text-label-lg text-light-on-surface';
    setText(typeCaption, 'Karta turi');
    const typeSelect = doc.createElement('select');
    typeSelect.className = 'w-full rounded-md border border-light-outline-variant bg-light-surface-container-lowest px-gutter-md py-gutter-sm font-body text-body-md text-light-on-surface';
    [['MAIN', 'Asosiy'], ['RESERVE', 'Zaxira']].forEach(([value, label]) => {
      const option = doc.createElement('option');
      option.value = value;
      setText(option, label);
      typeSelect.append(option);
    });
    typeLabel.append(typeCaption, typeSelect);

    const submit = doc.createElement('button');
    submit.type = 'submit';
    submit.className = 'rounded-full bg-light-primary text-light-on-primary px-gutter-lg py-gutter-sm font-label text-label-lg';
    setText(submit, 'Kartani qo‘shish');
    form.append(numberLabel, typeLabel, submit);

    const list = doc.createElement('div');
    list.className = 'flex flex-col gap-gutter-sm';
    list.setAttribute('aria-live', 'polite');
    const emptyMessage = Array.from(article.querySelectorAll('p')).find((p) => {
      const text = p.textContent.toLocaleLowerCase();
      return text.includes('kartalar ro‘yxati') || text.includes('kartalari ro‘yxati');
    });
    if (emptyMessage) emptyMessage.hidden = true;
    if (emptyMessage?.previousElementSibling?.matches('span.material-symbols-outlined')) {
      emptyMessage.previousElementSibling.hidden = true;
    }
    const emptyContainer = emptyMessage?.closest('.rounded-md');
    if (emptyContainer) emptyContainer.hidden = true;
    if (header) header.after(form, list);
    else article.prepend(form, list);

    function render(cards) {
      list.replaceChildren();
      if (!cards.length) {
        const empty = doc.createElement('p');
        empty.className = 'rounded-md bg-light-surface-container-low p-gutter-md font-body text-body-md text-light-on-surface-variant';
        setText(empty, 'Sizda hali transport kartasi yo‘q. Birinchi karta asosiy qilib saqlanadi.');
        list.append(empty);
        return;
      }
      cards.forEach((card) => {
        const row = doc.createElement('article');
        row.className = 'flex flex-wrap items-center justify-between gap-gutter-sm rounded-md bg-light-surface-container-low p-gutter-md';
        const summary = doc.createElement('div');
        summary.className = 'flex flex-col gap-gutter-xs';
        const number = doc.createElement('strong');
        number.className = 'font-mono text-mono-sm text-light-on-surface';
        setText(number, card.maskedNumber);
        const details = doc.createElement('span');
        details.className = 'font-label text-label-sm text-light-on-surface-variant';
        setText(details, `${card.type === 'MAIN' ? 'Asosiy' : 'Zaxira'} · ${card.status === 'ACTIVE' ? 'Faol' : card.status === 'BLOCKED' ? 'Bloklangan' : 'Muddati tugagan'}`);
        summary.append(number, details);
        row.append(summary);
        if (card.type !== 'MAIN' && card.status === 'ACTIVE') {
          const makeMain = doc.createElement('button');
          makeMain.type = 'button';
          makeMain.className = 'rounded-full bg-light-surface-container-low text-light-primary px-gutter-md py-gutter-sm font-label text-label-sm';
          setText(makeMain, 'Asosiy qilish');
          makeMain.addEventListener('click', async () => {
            makeMain.disabled = true;
            try {
              await AttoApi.request(`/api/v1/cards/${encodeURIComponent(card.id)}/main`, { method: 'PATCH' });
              await refresh();
            } catch (error) {
              showError(error);
              makeMain.disabled = false;
            }
          });
          row.append(makeMain);
        }
        const action = doc.createElement('button');
        action.type = 'button';
        action.className = 'rounded-full bg-light-primary text-light-on-primary px-gutter-md py-gutter-sm font-label text-label-sm';
        action.disabled = card.status === 'EXPIRED';
        setText(action, card.status === 'BLOCKED' ? 'Blokdan chiqarish' : 'Bloklash');
        action.addEventListener('click', async () => {
          action.disabled = true;
          try {
            await AttoApi.request(`/api/v1/cards/${encodeURIComponent(card.id)}/${card.status === 'BLOCKED' ? 'unblock' : 'block'}`, { method: 'PATCH' });
            await refresh();
          } catch (error) {
            showError(error);
            action.disabled = false;
          }
        });
        row.append(action);
        list.append(row);
      });
    }

    async function refresh() {
      try {
        const response = await AttoApi.request('/api/v1/cards');
        render(response.items || []);
        return response.items || [];
      } catch (error) {
        showError(error);
        throw error;
      }
    }

    function showError(error) {
      if (error.status === 401) return window.location.replace('/atto_kirish.html');
      const message = doc.getElementById('api-status') || doc.createElement('div');
      message.id = 'api-status';
      message.setAttribute('role', 'alert');
      message.className = 'rounded-md bg-light-error-container p-gutter-md text-light-on-error-container font-body text-body-md';
      message.textContent = error.status ? (error.message || 'Karta amalini bajarib bo‘lmadi.') : 'Server bilan bog‘lanib bo‘lmadi. Karta ma’lumotlari yangilanmadi.';
      if (!message.isConnected) doc.querySelector('main')?.prepend(message);
    }

    form.addEventListener('submit', async (event) => {
      event.preventDefault();
      if (!/^[0-9\s-]{8,32}$/.test(numberInput.value)) {
        numberInput.setCustomValidity('Karta raqami 8 dan 24 tagacha raqamdan iborat bo‘lishi kerak.');
        numberInput.reportValidity();
        return;
      }
      numberInput.setCustomValidity('');
      submit.disabled = true;
      setText(submit, 'Qo‘shilmoqda...');
      try {
        await AttoApi.request('/api/v1/cards', {
          method: 'POST',
          body: JSON.stringify({ cardNumber: numberInput.value, type: typeSelect.value })
        });
        numberInput.value = '';
        await refresh();
        const status = doc.getElementById('api-status');
        if (status) status.remove();
      } catch (error) {
        showError(error);
      } finally {
        submit.disabled = false;
        setText(submit, 'Kartani qo‘shish');
      }
    });

    refresh().catch(() => {});
  }

  document.addEventListener('atto:screen-ready', (event) => {
    if (event.detail.name === 'passenger') setupCards(event.detail.document);
  });
})();