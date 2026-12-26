(() => {
  document.addEventListener('atto:screen-ready', async (event) => {
    if (event.detail.name !== 'admin') return;
    const doc = event.detail.document;
    try {
      const user = await AttoApi.request('/api/v1/users/me');
      if (user.role !== 'ADMIN') return window.location.replace('/atto_asosiy.html');
    } catch (error) {
      return window.location.replace('/atto_kirish.html');
    }
    doc.querySelector('#admin-logout-btn, button[aria-label="Chiqish"]')?.addEventListener('click', async () => {
      try { await AttoApi.request('/api/v1/auth/logout', { method: 'POST', body: '{}' }); }
      finally { window.location.assign('/atto_kirish.html'); }
    });
  });
})();