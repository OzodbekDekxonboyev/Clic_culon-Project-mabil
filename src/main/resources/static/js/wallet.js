(() => {
  let pendingTopUp;

  function formatUzs(value) {
    return String(value).split('.')[0].replace(/\B(?=(\d{3})+(?!\d))/g, ' ');
  }

  function notice(doc, message, kind = 'info') {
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
    box.classList.toggle('bg-success-container', kind === 'success');
    box.classList.toggle('text-on-success-container', kind === 'success');
    box.classList.toggle('bg-light-error-container', kind === 'error');
    box.classList.toggle('text-light-on-error-container', kind === 'error');
    box.classList.toggle('bg-light-surface-container-low', kind === 'info');
    box.hidden = !message;
  }

  function walletBalanceElement(doc) {
    const desktop = doc.querySelector('#panel-wallet article .rounded-md span');
    if (desktop) return desktop;
    return Array.from(doc.querySelectorAll('main section:first-of-type span'))
      .find((element) => element.textContent.trim().endsWith('UZS'));
  }

  function showWallet(doc, wallet) {
    const balance = walletBalanceElement(doc);
    if (balance) balance.textContent = `${formatUzs(wallet.balance)} ${wallet.currency}`;
    const walletPanel = doc.getElementById('panel-wallet') || doc.getElementById('m-panel-wallet');
    Array.from(walletPanel?.querySelectorAll('span') || []).forEach((badge) => {
      if (badge.textContent.trim() === 'API ulanmagan') {
        badge.textContent = 'API ulangan';
        badge.classList.remove('bg-warning-container', 'text-on-warning-container');
        badge.classList.add('bg-success-container', 'text-on-success-container');
      }
    });
    const mobileHero = doc.querySelector('main > section:first-of-type');
    Array.from(mobileHero?.querySelectorAll('span') || []).forEach((badge) => {
      if (badge.textContent.trim() === 'API ulanmagan') {
        badge.textContent = 'API ulangan';
        badge.classList.remove('bg-warning-container', 'text-on-warning-container');
        badge.classList.add('bg-success-container', 'text-on-success-container');
      }
    });
    const desktopCard = doc.querySelector('#panel-wallet article');
    const detail = desktopCard?.querySelector('.rounded-md p');
    if (detail) detail.textContent = `Oxirgi yangilanish: ${new Date(wallet.updatedAt).toLocaleString('uz-UZ')}`;
    const refresh = Array.from(doc.querySelectorAll('#panel-wallet button'))
      .find((button) => button.textContent.includes('Balansni yangilash'));
    if (refresh) {
      refresh.disabled = false;
      refresh.textContent = 'Balansni yangilash';
      refresh.classList.remove('opacity-50', 'cursor-not-allowed');
      refresh.onclick = () => loadWallet(doc);
    }
  }

  async function loadWallet(doc) {
    try {
      const wallet = await AttoApi.request('/api/v1/wallet');
      showWallet(doc, wallet);
      return wallet;
    } catch (error) {
      if (error.status === 401) return window.location.replace('/atto_kirish.html');
      notice(doc, error.status ? 'Hamyon ma’lumotini yuklab bo‘lmadi.' : 'Serverga ulanib bo‘lmadi. Internet va serverni tekshiring.', 'error');
      throw error;
    }
  }

  function randomKey() {
    if (crypto.randomUUID) return crypto.randomUUID();
    const bytes = crypto.getRandomValues(new Uint8Array(16));
    bytes[6] = (bytes[6] & 0x0f) | 0x40;
    bytes[8] = (bytes[8] & 0x3f) | 0x80;
    const hex = Array.from(bytes, (byte) => byte.toString(16).padStart(2, '0')).join('');
    return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`;
  }

  function setupTopUp(doc) {
    const walletPanel = doc.getElementById('panel-wallet') || doc.getElementById('m-panel-wallet');
    if (!walletPanel) return;
    const articles = walletPanel.querySelectorAll('article');
    const formArticle = articles.length > 1 ? articles[1] : articles[0];
    const button = formArticle?.querySelector('button');
    if (!button) return;
    let amountInput = formArticle.querySelector('input[type="number"]');
    if (!amountInput) {
      amountInput = doc.createElement('input');
      amountInput.type = 'number';
      amountInput.min = '1';
      amountInput.max = '1000000';
      amountInput.step = '1';
      amountInput.inputMode = 'numeric';
      amountInput.setAttribute('aria-label', 'Test to‘ldirish summasi, UZS');
      amountInput.placeholder = 'Masalan, 10000';
      amountInput.className = 'w-full rounded-md border border-light-outline-variant bg-light-surface-container-low px-gutter-md py-gutter-sm font-body text-body-md text-light-on-surface';
      button.before(amountInput);
    }
    amountInput.disabled = false;
    const mobileDescription = Array.from(formArticle.querySelectorAll('p'))
      .find((paragraph) => paragraph.textContent.includes('/api/v1/wallet/top-ups'));
    if (mobileDescription) mobileDescription.textContent = 'Faqat TEST/SIMULYATSIYA: haqiqiy bank orqali pul yechilmaydi.';
    button.disabled = false;
    button.classList.remove('opacity-50', 'cursor-not-allowed');
    const text = button.querySelector('[data-design-text-token]');
    if (text) text.textContent = 'Test balansni to‘ldirish';
    else button.textContent = 'Test balansni to‘ldirish';

    button.addEventListener('click', async () => {
      const amount = amountInput.value.trim();
      if (!/^[1-9][0-9]{0,6}$/.test(amount)) {
        notice(doc, 'Summani 1 dan 1 000 000 UZS gacha butun son qilib kiriting.', 'error');
        amountInput.focus();
        return;
      }
      if (!pendingTopUp || pendingTopUp.amount !== amount) pendingTopUp = { amount, key: randomKey() };
      button.disabled = true;
      const originalLabel = text ? text.textContent : button.textContent;
      if (text) text.textContent = 'Bajarilmoqda...';
      try {
        await AttoApi.request('/api/v1/wallet/top-ups', {
          method: 'POST',
          headers: { 'Idempotency-Key': pendingTopUp.key },
          body: JSON.stringify({ amount: pendingTopUp.amount })
        });
        notice(doc, 'Test balans muvaffaqiyatli to‘ldirildi. Bu bank to‘lovi emas.', 'success');
        await loadWallet(doc);
        pendingTopUp = null;
        doc.dispatchEvent(new CustomEvent('atto:transactions-refresh'));
      } catch (error) {
        const message = error.status === 409
          ? error.message
          : error.status ? (error.message || 'Test to‘ldirish bajarilmadi.') : 'Serverga ulanib bo‘lmadi. Qayta urinishda shu so‘rov takroriy yechilmaydi.';
        notice(doc, message, 'error');
      } finally {
        button.disabled = false;
        if (text) text.textContent = originalLabel;
      }
    });
  }

  document.addEventListener('atto:screen-ready', (event) => {
    if (event.detail.name !== 'passenger') return;
    const doc = event.detail.document;
    loadWallet(doc).catch(() => {});
    setupTopUp(doc);
  });

  document.addEventListener('atto:screen-ready', (event) => {
    if (event.detail.name !== 'passenger') return;
    event.detail.document.addEventListener('atto:wallet-refresh', () => loadWallet(event.detail.document));
  });
})();