(() => {
  let csrfToken;

  async function getCsrfToken() {
    if (csrfToken) return csrfToken;
    const response = await fetch('/api/v1/csrf', {
      credentials: 'same-origin',
      headers: { Accept: 'application/json' }
    });
    const payload = await response.json();
    if (!response.ok || !payload.token) throw new Error('Xavfsiz ulanishni tayyorlab bo‘lmadi.');
    csrfToken = payload.token;
    return csrfToken;
  }

  async function request(url, options = {}) {
    const method = (options.method || 'GET').toUpperCase();
    const headers = new Headers(options.headers || {});
    headers.set('Accept', 'application/json');
    if (options.body !== undefined) headers.set('Content-Type', 'application/json');
    if (!['GET', 'HEAD', 'OPTIONS'].includes(method)) headers.set('X-CSRF-TOKEN', await getCsrfToken());

    const response = await fetch(url, { ...options, method, headers, credentials: 'same-origin' });
    if (response.status === 204) return null;
    const payload = await response.json().catch(() => ({}));
    if (!response.ok) {
      const error = new Error(payload.message || 'So‘rovni bajarib bo‘lmadi.');
      error.status = response.status;
      throw error;
    }
    if (payload.csrfToken) csrfToken = payload.csrfToken;
    return payload;
  }

  window.AttoApi = { getCsrfToken, request };
})();