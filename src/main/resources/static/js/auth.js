(() => {
  function showMessage(doc, message, success = false) {
    const box = doc.getElementById('auth-alert') || doc.getElementById('m-auth-alert');
    const text = doc.getElementById('auth-alert-text') || doc.getElementById('m-auth-alert-text');
    if (!box || !text) return;
    text.textContent = message;
    box.hidden = false;
    box.classList.toggle('bg-light-error-container', !success);
    box.classList.toggle('text-light-on-error-container', !success);
    box.classList.toggle('bg-success-container', success);
    box.classList.toggle('text-on-success-container', success);
  }

  function errorMessage(error) {
    if (!error.status) return 'Server bilan bog‘lanib bo‘lmadi. Keyinroq qayta urinib ko‘ring.';
    if (error.status === 401) return 'Telefon raqami yoki parol noto‘g‘ri.';
    if (error.status === 403) return 'Xavfsizlik tokeni eskirgan. Sahifani yangilab qayta urinib ko‘ring.';
    if (error.status === 409) return 'Bu telefon raqami avval ro‘yxatdan o‘tgan.';
    if (error.status === 400) return error.message || 'Kiritilgan ma’lumotlarni tekshiring.';
    return 'Serverda vaqtinchalik xatolik. Keyinroq qayta urinib ko‘ring.';
  }

  function loading(button, value, label) {
    if (!button) return;
    const text = button.querySelector('[data-design-text-token]') || button;
    if (value) {
      button.dataset.originalLabel = text.textContent;
      text.textContent = label;
    } else if (button.dataset.originalLabel) {
      text.textContent = button.dataset.originalLabel;
      delete button.dataset.originalLabel;
    }
    button.disabled = value;
  }

  async function login(form, doc) {
    const phone = form.querySelector('input[type="tel"]')?.value.trim();
    const password = form.querySelector('input[type="password"]')?.value;
    if (!phone || !password) return showMessage(doc, 'Telefon raqami va parolni kiriting.');
    const button = form.querySelector('button[type="submit"]');
    loading(button, true, 'Kirilmoqda...');
    try {
      const result = await AttoApi.request('/api/v1/auth/login', {
        method: 'POST', body: JSON.stringify({ phone, password })
      });
      window.location.assign(result.user?.role === 'ADMIN' ? '/atto_admin_panel.html' : '/atto_asosiy.html');
    } catch (error) {
      showMessage(doc, errorMessage(error));
      loading(button, false);
    }
  }

  async function register(form, doc) {
    const textInputs = form.querySelectorAll('input[type="text"]');
    const passwords = form.querySelectorAll('input[type="password"]');
    const firstName = form.elements.namedItem('firstName')?.value.trim() || textInputs[0]?.value.trim();
    const lastName = form.elements.namedItem('lastName')?.value.trim() || textInputs[1]?.value.trim();
    const phone = form.querySelector('input[type="tel"]')?.value.trim();
    const password = form.elements.namedItem('password')?.value || passwords[0]?.value;
    const confirmation = form.elements.namedItem('passwordConfirmation')?.value || passwords[1]?.value;
    if (!firstName || !lastName || !phone || !password || !confirmation) return showMessage(doc, 'Barcha maydonlarni to‘ldiring.');
    if (password.length < 12 || password.length > 72) return showMessage(doc, 'Parol 12 dan 72 belgigacha bo‘lishi kerak.');
    if (password !== confirmation) return showMessage(doc, 'Parol va tasdiqlash paroli mos kelmadi.');

    const button = form.querySelector('button[type="submit"]');
    loading(button, true, 'Hisob yaratilmoqda...');
    try {
      await AttoApi.request('/api/v1/auth/register', {
        method: 'POST',
        body: JSON.stringify({ firstName, lastName, phone, password, passwordConfirmation: confirmation })
      });
      (doc.getElementById('tab-login') || doc.getElementById('m-tab-login'))?.click();
      const loginPhone = doc.querySelector('#login-phone, #m-login-form input[type="tel"]');
      if (loginPhone) loginPhone.value = phone;
      showMessage(doc, 'Hisob yaratildi. Endi tizimga kiring.', true);
      form.reset();
      if (loginPhone) loginPhone.value = phone;
    } catch (error) {
      showMessage(doc, errorMessage(error));
    } finally {
      loading(button, false);
    }
  }

  document.addEventListener('atto:screen-ready', async (event) => {
    if (event.detail.name !== 'auth') return;
    const doc = event.detail.document;
    doc.getElementById('login-form')?.addEventListener('submit', (e) => { e.preventDefault(); login(e.currentTarget, doc); });
    doc.getElementById('m-login-form')?.addEventListener('submit', (e) => { e.preventDefault(); login(e.currentTarget, doc); });
    doc.getElementById('register-form')?.addEventListener('submit', (e) => { e.preventDefault(); register(e.currentTarget, doc); });
    doc.getElementById('m-register-form')?.addEventListener('submit', (e) => { e.preventDefault(); register(e.currentTarget, doc); });
    try {
      await AttoApi.getCsrfToken();
    } catch (error) {
      showMessage(doc, errorMessage(error));
    }
  });
})();