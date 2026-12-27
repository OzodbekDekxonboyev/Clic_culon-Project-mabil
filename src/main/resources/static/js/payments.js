(() => {
  let pendingPayment;

  function notice(doc, message, success = false) {
    let box = doc.getElementById('api-status');
    if (!box) {
      box = doc.createElement('div');
      box.id = 'api-status';
      box.setAttribute('role', 'status');
      box.setAttribute('aria-live', 'polite');
      box.className = 'rounded-md p-gutter-md font-body text-body-md';
      doc.querySelector('main')?.prepend(box);
    }
    box.textContent = message;
    box.classList.toggle('bg-success-container', success);
    box.classList.toggle('text-on-success-container', success);
    box.classList.toggle('bg-light-error-container', !success);
    box.classList.toggle('text-light-on-error-container', !success);
  }

  function addSelect(doc, form, labelText, name) {
    const label = doc.createElement('label');
    label.className = 'flex flex-col gap-gutter-xs';
    const caption = doc.createElement('span');
    caption.className = 'font-label text-label-lg text-light-on-surface';
    caption.textContent = labelText;
    const select = doc.createElement('select');
    select.name = name;
    select.required = true;
    select.className = 'w-full rounded-md border border-light-outline-variant bg-light-surface-container-lowest px-gutter-md py-gutter-sm font-body text-body-md text-light-on-surface';
    const placeholder = doc.createElement('option');
    placeholder.value = '';
    placeholder.textContent = 'Tanlang';
    placeholder.disabled = true;
    placeholder.selected = true;
    select.append(placeholder);
    label.append(caption, select);
    form.append(label);
    return select;
  }

  function createKey() {
    if (crypto.randomUUID) return crypto.randomUUID();
    const bytes = crypto.getRandomValues(new Uint8Array(16));
    bytes[6] = (bytes[6] & 15) | 64;
    bytes[8] = (bytes[8] & 63) | 128;
    const hex = Array.from(bytes, (byte) => byte.toString(16).padStart(2, '0')).join('');
    return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`;
  }

  function setupPayment(doc) {
    const panel = doc.getElementById('panel-payment') || doc.getElementById('m-panel-payment');
    const article = panel?.querySelector('article');
    if (!panel || !article) return;

    const apiBadge = Array.from(article.querySelectorAll('span'))
      .find((badge) => badge.textContent.trim() === 'API ulanmagan');
    if (apiBadge) {
      apiBadge.textContent = 'TEST API ulangan';
      apiBadge.classList.remove('bg-warning-container', 'text-on-warning-container');
      apiBadge.classList.add('bg-success-container', 'text-on-success-container');
    }
    article.querySelector('svg[aria-label="ATTO QR-kod namunasi"]')?.closest('div')?.setAttribute('hidden', '');
    Array.from(article.querySelectorAll('p')).forEach((paragraph) => {
      if (paragraph.textContent.includes('Terminal tanlash') || paragraph.textContent.includes('Test transport to‘lov')) {
        const placeholder = paragraph.closest('.rounded-md');
        if (placeholder && placeholder !== article) placeholder.hidden = true;
        else paragraph.hidden = true;
      }
    });
    Array.from(article.querySelectorAll('button')).forEach((button) => {
      if (button.textContent.includes('API ulanmagan')) button.hidden = true;
    });

    const form = doc.createElement('form');
    form.className = 'flex flex-col gap-gutter-md';
    form.setAttribute('aria-label', 'Test transport to‘lovi');
    const cardSelect = addSelect(doc, form, 'Transport kartasi', 'cardId');
    const terminalSelect = addSelect(doc, form, 'Test terminal', 'terminalId');
    const note = doc.createElement('p');
    note.className = 'rounded-md bg-light-surface-container-low p-gutter-md font-body text-body-md text-light-on-surface-variant';
    note.textContent = 'Bu faqat TEST/SIMULYATSIYA: haqiqiy terminal yoki bank bilan aloqa qilinmaydi. Tarif backenddagi bazadan olinadi.';
    const submit = doc.createElement('button');
    submit.type = 'submit';
    submit.disabled = true;
    submit.className = 'rounded-full bg-light-primary text-light-on-primary px-gutter-lg py-gutter-sm font-label text-label-lg disabled:opacity-50';
    submit.textContent = 'Test to‘lovni bajarish';
    const empty = doc.createElement('p');
    empty.className = 'font-body text-body-md text-light-on-surface-variant';
    empty.setAttribute('role', 'status');
    form.append(note, submit, empty);
    const header = article.querySelector('header') || article.querySelector('div.flex.items-center.justify-between');
    if (header) header.after(form);
    else article.prepend(form);
    const quickPayment = doc.getElementById('quick-qr-btn');
    if (quickPayment) {
      const label = quickPayment.querySelector('span:last-child');
      if (label) label.textContent = 'Test to‘lov';
      quickPayment.setAttribute('aria-label', 'Test transport to‘loviga o‘tish');
    }

    function updateAvailability(cards, terminals) {
      const activeCards = cards.filter((card) => card.status === 'ACTIVE');
      const testTerminals = terminals.filter((terminal) => terminal.mode === 'TEST');
      cardSelect.replaceChildren();
      terminalSelect.replaceChildren();
      const cardPlaceholder = doc.createElement('option');
      cardPlaceholder.value = '';
      cardPlaceholder.textContent = activeCards.length ? 'Kartani tanlang' : 'Faol karta mavjud emas';
      cardPlaceholder.disabled = true;
      cardPlaceholder.selected = true;
      cardSelect.append(cardPlaceholder);
      activeCards.forEach((card) => {
        const option = doc.createElement('option');
        option.value = card.id;
        option.textContent = `${card.maskedNumber} · ${card.type === 'MAIN' ? 'Asosiy' : 'Zaxira'}`;
        cardSelect.append(option);
      });
      const terminalPlaceholder = doc.createElement('option');
      terminalPlaceholder.value = '';
      terminalPlaceholder.textContent = testTerminals.length ? 'Terminalni tanlang' : 'Test terminal mavjud emas';
      terminalPlaceholder.disabled = true;
      terminalPlaceholder.selected = true;
      terminalSelect.append(terminalPlaceholder);
      testTerminals.forEach((terminal) => {
        const option = doc.createElement('option');
        option.value = terminal.id;
        option.textContent = `${terminal.name} · ${terminal.transportType}`;
        terminalSelect.append(option);
      });
      empty.textContent = activeCards.length && testTerminals.length ? '' : 'To‘lov uchun faol karta va TEST terminali kerak.';
      submit.disabled = activeCards.length === 0 || testTerminals.length === 0;
    }

    async function loadOptions() {
      submit.disabled = true;
      empty.textContent = 'Karta va test terminallar yuklanmoqda...';
      try {
        const [cards, terminals] = await Promise.all([
          AttoApi.request('/api/v1/cards'),
          AttoApi.request('/api/v1/terminals')
        ]);
        updateAvailability(cards.items || [], terminals.items || []);
      } catch (error) {
        if (error.status === 401) return window.location.replace('/atto_kirish.html');
        empty.textContent = error.status ? 'Test to‘lov ma’lumotlarini yuklab bo‘lmadi.' : 'Serverga ulanib bo‘lmadi. Test to‘lov mavjud emas.';
        notice(doc, empty.textContent, false);
      }
    }

    form.addEventListener('submit', async (event) => {
      event.preventDefault();
      if (!cardSelect.value || !terminalSelect.value) {
        notice(doc, 'Transport kartasi va TEST terminalini tanlang.', false);
        return;
      }
      const keyInput = `${cardSelect.value}|${terminalSelect.value}`;
      if (!pendingPayment || pendingPayment.input !== keyInput) pendingPayment = { input: keyInput, key: createKey() };
      submit.disabled = true;
      submit.textContent = 'To‘lov tekshirilmoqda...';
      try {
        const result = await AttoApi.request('/api/v1/payments', {
          method: 'POST',
          headers: { 'Idempotency-Key': pendingPayment.key },
          body: JSON.stringify({ cardId: cardSelect.value, terminalId: terminalSelect.value })
        });
        pendingPayment = null;
        notice(doc, `TEST to‘lov bajarildi: ${result.transaction.amount} UZS. Bu haqiqiy transport terminali to‘lovi emas.`, true);
        doc.dispatchEvent(new CustomEvent('atto:wallet-refresh'));
        doc.dispatchEvent(new CustomEvent('atto:transactions-refresh'));
        await loadOptions();
      } catch (error) {
        if (error.status === 401) return window.location.replace('/atto_kirish.html');
        notice(doc, error.status ? (error.message || 'Test to‘lov bajarilmadi.') : 'Serverga ulanib bo‘lmadi. Qayta urinishda shu so‘rov takroran yechilmaydi.', false);
      } finally {
        submit.textContent = 'Test to‘lovni bajarish';
        submit.disabled = cardSelect.options.length <= 1 || terminalSelect.options.length <= 1;
      }
    });

    loadOptions();
  }

  document.addEventListener('atto:screen-ready', (event) => {
    if (event.detail.name === 'passenger') setupPayment(event.detail.document);
  });
})();