# ATTO transport payment system — REST API

## Umumiy konvensiyalar

- Prefix: `/api/v1`; JSON UTF-8; UI va API bir origin’da.
- Auth: Spring server session cookie. Session cookie `HttpOnly`; production HTTPS’da `Secure` va mos `SameSite`. State-changing method’lar CSRF token talab qiladi (`X-CSRF-TOKEN`).
- Request DTO’lar validation’dan o‘tadi; entity’lar API’da qaytarilmaydi. User ID authenticated principal’dan olinadi, client’dan ishonilmaydi.
- `Idempotency-Key` header UUID/opaque qiymati `POST /wallet/top-ups` va `POST /payments` uchun majburiy.
- Pagination: `page` (0’dan), `size` (standart 20, maksimum 100); sort faqat allowlist qiymatlaridan.
- Sana parametrlari ISO-8601 offset/date; statistikadagi date interval `Asia/Tashkent` local sana bo‘yicha yarim ochiq `[from, to)` talqin qilinadi.
- Test amallari request/response va UI’da `mode: "TEST"` bilan aniq belgilanadi. Test top-up bank pulini olmaydi; transport payment haqiqiy validator bilan aloqa qilmaydi.

## CSRF va auth

| Method | URL | Rol | Vazifa / request | Success | Asosiy xatolar |
|---|---|---|---|---|---|
| `GET` | `/api/v1/csrf` | Ommaviy | CSRF token/session cookie’ni boshlash | `200 { "token": "..." }` | `500` |
| `POST` | `/api/v1/auth/register` | Ommaviy | `{firstName,lastName,phone,password,passwordConfirmation}`; server phone normalize qiladi | `201 UserSummary`; wallet 0 UZS yaratiladi; keyin alohida login qilinadi | `400` validation, `409` phone exists |
| `POST` | `/api/v1/auth/login` | Ommaviy | `{phone,password}` | `200 {user:{id,firstName,lastName,role},csrfToken,mode:"MVP"}`; session ID rotate va yangi CSRF token | `400`, `401` generic invalid credentials |
| `POST` | `/api/v1/auth/logout` | Authenticated | Bo‘sh body; CSRF kerak | `204`; session invalidate | `401`, `403` CSRF |
| `GET` | `/api/v1/users/me` | `PASSENGER`, `ADMIN` | Joriy profil | `200 UserSummary` | `401` |
| `PATCH` | `/api/v1/users/me` | Authenticated | `{firstName?,lastName?}`; telefon/role o‘zgartirish bu endpoint’da yo‘q | Target; hozir implementatsiya qilinmagan | `400`, `401`, `403` |

`UserSummary`: `{id, firstName, lastName, phoneMasked, role}`. Public register hech qachon `ADMIN` rolini qabul qilmaydi.

## Passenger MVP endpointlari

Hozirgi implementatsiya: `/wallet`, `/wallet/top-ups`, `/cards` (list/add/block/unblock/main), `/terminals`, `/payments` va `/transactions` ishlaydi. Admin jadvalidagi endpointlar target hujjatidir.

| Method | URL | Rol | Vazifa / request | Success | Asosiy xatolar |
|---|---|---|---|---|---|
| `GET` | `/api/v1/wallet` | `PASSENGER` | Joriy wallet | `200 {id,balance:"0",currency:"UZS",updatedAt}` | `401`, `404` invariant buzilgan |
| `POST` | `/api/v1/wallet/top-ups` | `PASSENGER` | `{amount:"10000"}`; butun UZS, 1–1 000 000; server tekshiradi; `Idempotency-Key` kerak | `201 TransactionSummary` va yangi balans, `mode:"TEST"`; ayni key/payload replay’i avvalgi yozuvni qaytaradi | `400`, `401`, `403`, `409` key/payload collision, `422` limit/validation |
| `GET` | `/api/v1/cards` | `PASSENGER` | Faqat joriy user kartalari | `200 {items:[CardSummary]}` | `401` |
| `POST` | `/api/v1/cards` | `PASSENGER` | `{cardNumber, type:"MAIN"|"RESERVE"}`; user ID body’da yo‘q; birinchi karta avtomatik `MAIN` | `201 CardSummary` (faqat oxirgi 4 raqam ko‘rinadi; HMAC fingerprint saqlanadi) | `400`, `401`, `409` duplicate/ikkinchi main, `422` invalid card |
| `PATCH` | `/api/v1/cards/{id}/block` | `PASSENGER` | Faqat o‘z kartasini bloklash | `200 CardSummary` | `401`, `404` foreign card, `409` invalid transition |
| `PATCH` | `/api/v1/cards/{id}/unblock` | `PASSENGER` | Faqat o‘z `BLOCKED` kartasini faollashtirish | `200 CardSummary` | `401`, `404` foreign card, `409` |
| `PATCH` | `/api/v1/cards/{id}/main` | `PASSENGER` | O‘zining faol kartasini asosiy qilib belgilaydi; oldingi `MAIN` `RESERVE` bo‘ladi | `200 CardSummary` | `401`, `404`, `409` status/rule conflict |
| `GET` | `/api/v1/terminals` | `PASSENGER` | Test terminal tanlash uchun faqat aktiv, `TEST` rejimidagi va amaldagi tarifi bor variantlar | `200 {items:[{id,name,transportType,mode:"TEST"}]}`; seed bo‘lmasa `items:[]` | `401` |
| `POST` | `/api/v1/payments` | `PASSENGER` | `{cardId,terminalId}`; tarif/summa client’dan olinmaydi; `Idempotency-Key` kerak | `201 {transaction:TransactionSummary,wallet:WalletSummary,terminalName}`; `mode:"TEST"` | `400`, `401`, `403`/generic `404`, `409` idempotency, `422` card/terminal/tariff/balance invalid |
| `GET` | `/api/v1/transactions` | `PASSENGER` | O‘z tarixi; hozir `page,size` pagination, type/date filter keyin | `200 Page<TransactionSummary>` | `401`, `422` invalid pagination |

`CardSummary`: `{id, maskedNumber:"•••• 1234", status, type, createdAt}`. `TransactionSummary`: `{id,type,status,amount,currency,balanceBefore?,balanceAfter?,cardId?,terminalId?,tariffId?,occurredAt,mode,failureCode?}`. `GET /transactions` `TransactionPageResponse` (`items,page,size,totalElements,totalPages`) qaytaradi. Pul JSON’da string; float/double emas.

## Target admin/statistics API — MVP’da implementatsiya qilinmaydi

Barcha quyidagi endpointlar `ADMIN` authorization talab qiladi; passenger uchun server `403` qaytaradi. Pagination/search/filters serverda cheklanadi. Ular kelajak bosqich hujjati, ishlayotgan MVP funksiyasi sifatida ko‘rsatilmasin.

| Method | URL | Request/query | Success response (qisqa) |
|---|---|---|---|
| `GET` | `/api/v1/admin/dashboard` | `from?`, `to?` | `companyWalletBalance` MVP’da mavjud emas (`null`/field omitted); passenger wallet’lari kompaniya aktivi emas. `SUCCESS` `TRANSPORT_PAYMENT` sum/count, active/total terminal va passenger count; hisoblash qoidalari requirements’da |
| `GET` | `/api/v1/admin/users` | `page,size,search?` | `Page<AdminUserSummary>`; telefon masked |
| `GET` | `/api/v1/admin/cards` | `page,size,status?,userId?` | `Page<AdminCardSummary>`; raqam masked |
| `GET` | `/api/v1/admin/terminals` | `page,size,status?,transportType?` | `Page<TerminalSummary>` |
| `POST` | `/api/v1/admin/terminals` | `{terminalCode,name,transportType,status}` | `201 TerminalSummary`; audit event |
| `PATCH` | `/api/v1/admin/terminals/{id}` | O‘zgaradigan allowlisted maydonlar | `200 TerminalSummary`; audit event |
| `GET` | `/api/v1/admin/tariffs` | `page,size,transportType?,status?` | `Page<TariffSummary>` |
| `POST` | `/api/v1/admin/tariffs` | `{code,name,transportType,amount,effectiveFrom,effectiveTo?}` | `201 TariffSummary`; overlap tekshiruvi va audit |
| `GET` | `/api/v1/admin/transactions` | `page,size,status?,type?,from?,to?` | `Page<AdminTransactionSummary>` |
| `GET` | `/api/v1/admin/statistics` | `from,to,groupBy=day,transportType?` | Count/sum va kun/transport kesimidagi aggregatlar |

Admin account’lari public registration orqali yaratilmaydi. Role assignment vakolatli provisioning orqali, audit bilan bajariladi. Karta bloklash endpointi admin scope’ida keyin alohida belgilanadi.

## Xatolik formati

Barcha API xatolari quyidagi yagona JSON shaklida; `details` maydoni faqat xavfsiz validation field xabarlarini o‘z ichiga oladi.

```json
{
  "timestamp": "2026-01-01T10:00:00Z",
  "status": 422,
  "code": "BUSINESS_RULE_VIOLATION",
  "message": "Hamyon balansida mablag‘ yetarli emas.",
  "path": "/api/v1/payments",
  "requestId": "opaque-correlation-id",
  "details": []
}
```

Hozirgi HTTP mapping: `400` malformed/validation, `401` authentication talab etiladi yoki generic login failure, `403` CSRF/role, `404` resurs yo‘q (foreign ownership uchun ma’lumot oshkor qilinmaydi), `409` duplicate/idempotency conflict, `422` biznes qoidasi (blocked card, inactive terminal, insufficient balance, active tariff yo‘q), `500` sanitized internal error. Rate limiting va `503` dependency handling production hardening ishlaridir. Error response’da stack trace, SQL, password/phone/card raw value, token yoki secret bo‘lmaydi.

## Top-up response misoli

```json
{
  "id": "8d5f09ec-6c90-4c50-93f5-b2b9ee247d4d",
  "type": "TOP_UP",
  "status": "SUCCESS",
  "amount": "10000.00",
  "currency": "UZS",
  "balanceAfter": "10000.00",
  "occurredAt": "2026-01-01T10:00:00Z",
  "mode": "TEST"
}
```

## Payment request/response misoli

```http
POST /api/v1/payments
Idempotency-Key: 3ccae9de-b5d5-4e8d-a3ed-834f85504167
X-CSRF-TOKEN: <session-bound-token>
Content-Type: application/json
```

```json
{"cardId":"a987ac36-35ef-4efb-9503-18fd341a441b","terminalId":"3a6aeb66-25a0-4bfc-a0b8-3f0b8363e828"}
```

Javobdagi amount DB’dagi amaldagi tarifdan olinadi; client request’ida summa yoki balance bo‘lmaydi. Javob yangi balansni va `mode:"TEST"`ni qaytaradi.