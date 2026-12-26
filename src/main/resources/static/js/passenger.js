(() => {
  async function loadProfile(doc) {
    try {
      const user = await AttoApi.request('/api/v1/users/me');
      const name = `${user.firstName} ${user.lastName}`;
      const nameElement = doc.getElementById('profile-fullname');
      if (nameElement) {
        nameElement.textContent = name;
        doc.getElementById('profile-phone').textContent = user.phoneMasked;
        doc.getElementById('profile-role').textContent = `${user.role} · ${user.id}`;
      } else {
        const profile = Array.from(doc.querySelectorAll('article')).find((item) => item.textContent.includes('Yo‘lovchi profili'));
        const waiting = Array.from(profile?.querySelectorAll('span') || []).find((item) => item.textContent.includes('Sessiya kutilmoqda'));
        if (waiting) {
          waiting.textContent = name;
          if (waiting.nextElementSibling) waiting.nextElementSibling.textContent = `Telefon: ${user.phoneMasked} · Rol: ${user.role}`;
        }
      }
    } catch (error) {
      if (error.status === 401) return window.location.replace('/atto_kirish.html');
      const nameElement = doc.getElementById('profile-fullname');
      if (nameElement) nameElement.textContent = 'Profilni yuklab bo‘lmadi. Yangilab ko‘ring.';
    }
  }

  document.addEventListener('atto:screen-ready', (event) => {
    if (event.detail.name !== 'passenger') return;
    const doc = event.detail.document;
    loadProfile(doc);
    doc.querySelector('#refresh-profile-btn, button[aria-label="Profilni yangilash"]')?.addEventListener('click', () => loadProfile(doc));
    doc.querySelector('#logout-btn, button[aria-label="Chiqish"]')?.addEventListener('click', async () => {
      try { await AttoApi.request('/api/v1/auth/logout', { method: 'POST', body: '{}' }); }
      finally { window.location.assign('/atto_kirish.html'); }
    });
  });
})();