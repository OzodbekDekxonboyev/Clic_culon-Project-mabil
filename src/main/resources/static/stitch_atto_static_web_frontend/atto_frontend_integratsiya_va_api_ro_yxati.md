# ATTO Frontend — Joylashuv va API Integratsiya Qo‘llanmasi

## 1. Fayllar qayerga joylashadi?

Spring Boot loyihasidagi `src/main/resources/static/` papkasiga quyidagi tuzilmada joylashtiring:

```text
src/main/resources/static/
├── atto_kirish.html
├── atto_asosiy.html
├── atto_admin_panel.html
├── css/
│   └── atto.css
└── js/
    ├── api.js
    ├── auth.js
    ├── passenger.js
    └── admin.js
```

## 2. Qaysi tugmalar hozirgi backend bilan ishlaydi?

| Sahifa | Tugma / Amal | Backend Endpoint | Holati |
| :--- | :--- | :--- | :--- |
| `atto_kirish.html` | Sahifa ochilganda CSRF olish | `GET /api/v1/csrf` | **Ishlaydi** |
| `atto_kirish.html` | **Tizimga kirish** | `POST /api/v1/auth/login` | **Ishlaydi** (`role` ga qarab yo‘naltiradi, `csrfToken` yangilanadi) |
| `atto_kirish.html` | **Hisob yaratish** | `POST /api/v1/auth/register` | **Ishlaydi** (201 da login tabiga o‘tkazadi) |
| `atto_asosiy.html` | Profil yuklash / **Yangilash** | `GET /api/v1/users/me` | **Ishlaydi** (`textContent` orqali ko‘rsatiladi) |
| `atto_asosiy.html` | **Chiqish** | `POST /api/v1/auth/logout` | **Ishlaydi** (`X-CSRF-TOKEN` bilan, 204 da `atto_kirish.html` ga qaytaradi) |
| `atto_admin_panel.html` | Operator sessiyasini tekshirish | `GET /api/v1/users/me` | **Ishlaydi** |
| `atto_admin_panel.html` | **Chiqish** | `POST /api/v1/auth/logout` | **Ishlaydi** |

## 3. Qaysi tugmalar keyingi bosqichda (endpointlar qo‘shilgach) ulanadi?

Quyidagi amallar hozircha **`API ulanmagan`** holatida va `disabled` qilib belgilangan (soxta balans yoki soxta muvaffaqiyat xabari chiqarmaydi):

- **Balansni yangilash** (`GET /api/v1/wallet`)
- **Test to‘ldirish** (`POST /api/v1/wallet/top-ups` — ulangach `TEST / SIMULYATSIYA` sifatida ishlaydi)
- **Transport kartalari ro‘yxati, qo‘shish, bloklash/blokdan chiqarish** (`GET/POST /api/v1/cards`, `PATCH /api/v1/cards/{id}/block`, `/unblock`)
- **Terminallar va test transport to‘lovi** (`GET /api/v1/terminals`, `POST /api/v1/payments` — `TEST / SIMULYATSIYA`)
- **Tranzaksiyalar tarixi** (`GET /api/v1/transactions`)
- **Admin paneli statistika va boshqaruv jadvallari** (`atto_admin_panel.html` — admin API’lari implementatsiya qilingach ulanadi)
