# ATTO transport payment system — ma’lumotlar bazasi

## Umumiy qoidalar

- PostgreSQL; ATTO jadvallari alohida `atto` sxemasida yuritiladi (`public` sxemasidagi mavjud jadvallarga tegilmaydi). Dev/test’da Flyway sxemani yaratadi; production’da `atto` sxemasi deploy’dan oldin DB administratori tomonidan yaratiladi. Schema o‘zgarishlari Flyway migration bilan, ORM auto-DDL production’da o‘chirilgan.
- Primary key’lar UUID; vaqt ustunlari `timestamptz` (UTC instant); currency `VARCHAR(3)` va MVP’da `UZS`.
- Pul `NUMERIC(19,2)`; check orqali qiymat butun so‘m ekanligi talab qilinadi. Java `BigDecimal`; fractional so‘m rad etiladi, rounding yo‘q.
- Entity’lar API’da bevosita chiqarilmaydi. Tarixiy moliyaviy yozuvlar hard-delete qilinmaydi.
- Quyidagi model target schema. Constraint nomlari tavsiya; migration’da aynan shu invariantlar saqlansin.

## ER diagramma

```mermaid
erDiagram
  USERS ||--|| WALLETS : owns
  USERS ||--o{ TRANSPORT_CARDS : owns
  USERS ||--o{ TRANSACTIONS : initiates
  WALLETS ||--o{ TRANSACTIONS : records
  TRANSPORT_CARDS ||--o{ TRANSACTIONS : used_for
  TERMINALS ||--o{ TRANSACTIONS : accepts
  TARIFFS ||--o{ TRANSACTIONS : prices
  TRANSACTIONS o|--o{ TRANSACTIONS : reverses
  USERS o|--o{ AUDIT_EVENTS : triggers
```

## Jadvallar

### `users`

| Ustun | Tip | Null | Qoidalar/maqsad |
|---|---|---:|---|
| `id` | `UUID` | Yo‘q | PK; app UUID beradi |
| `first_name` | `VARCHAR(100)` | Yo‘q | Trim qilingan, bo‘sh emas |
| `last_name` | `VARCHAR(100)` | Yo‘q | Trim qilingan, bo‘sh emas |
| `phone_normalized` | `VARCHAR(16)` | Yo‘q | E.164 kanonik ko‘rinish; UNIQUE |
| `password_hash` | `VARCHAR(100)` | Yo‘q | Adaptive hash; plaintext yo‘q |
| `role` | `VARCHAR(20)` | Yo‘q | CHECK: `PASSENGER`, `ADMIN` (kelajak rollari migration bilan) |
| `status` | `VARCHAR(20)` | Yo‘q | CHECK: `ACTIVE`, `DISABLED`; default `ACTIVE` |
| `created_at` | `TIMESTAMPTZ` | Yo‘q | UTC; default `CURRENT_TIMESTAMP` |
| `updated_at` | `TIMESTAMPTZ` | Yo‘q | UTC; service yangilaydi |

Index: UNIQUE `phone_normalized`; `(role, status)` admin/user ro‘yxatlari uchun. Parol hash’i yoki telefon logga chiqarilmaydi.

### `wallets`

| Ustun | Tip | Null | Qoidalar/maqsad |
|---|---|---:|---|
| `id` | `UUID` | Yo‘q | PK |
| `user_id` | `UUID` | Yo‘q | FK → `users.id`, ON DELETE RESTRICT, UNIQUE (user-wallet 1:1) |
| `balance` | `NUMERIC(19,2)` | Yo‘q | Default `0.00`; CHECK `balance >= 0` va `balance = trunc(balance, 0)` |
| `currency` | `VARCHAR(3)` | Yo‘q | Default `UZS`; CHECK `currency = 'UZS'` MVP’da; Java `String` mapping’i bilan mos |
| `version` | `BIGINT` | Yo‘q | Default `0`; optimistic lock/observability |
| `created_at` | `TIMESTAMPTZ` | Yo‘q | Default `CURRENT_TIMESTAMP` |
| `updated_at` | `TIMESTAMPTZ` | Yo‘q | UTC |

Index: UNIQUE `user_id`. Payment/top-up uchun wallet row lock qilinadi; balance manfiy bo‘lishini DB ham cheklaydi.

### `transport_cards`

| Ustun | Tip | Null | Qoidalar/maqsad |
|---|---|---:|---|
| `id` | `UUID` | Yo‘q | PK |
| `user_id` | `UUID` | Yo‘q | FK → `users.id`, ON DELETE RESTRICT |
| `card_number_fingerprint` | `VARCHAR(64)` | Yo‘q | Normallashtirilgan raqamdan secret HMAC; UNIQUE; xom raqamni saqlamaslik afzal; Java `String` mapping’iga mos |
| `card_last4` | `VARCHAR(4)` | Yo‘q | UI’da maskalangan ko‘rsatish uchun; Java `String` mapping’iga mos |
| `status` | `VARCHAR(20)` | Yo‘q | CHECK: `ACTIVE`, `BLOCKED`, `EXPIRED`; default `ACTIVE` |
| `type` | `VARCHAR(20)` | Yo‘q | CHECK: `MAIN`, `RESERVE` |
| `created_at` | `TIMESTAMPTZ` | Yo‘q | Default `CURRENT_TIMESTAMP` |
| `updated_at` | `TIMESTAMPTZ` | Yo‘q | UTC |

Index: UNIQUE `card_number_fingerprint`; `(user_id, status)`; partial UNIQUE `(user_id) WHERE type='MAIN'` — bitta userda ko‘pi bilan bitta main karta. Fingerprint key DB’da emas, secret store’da. Transport karta identifikatori bank kartasi emas; bank PAN/CVV alohida saqlanmaydi.

### `terminals`

| Ustun | Tip | Null | Qoidalar/maqsad |
|---|---|---:|---|
| `id` | `UUID` | Yo‘q | PK |
| `terminal_code` | `VARCHAR(50)` | Yo‘q | UNIQUE, operator/test terminal identifikatori |
| `name` | `VARCHAR(120)` | Yo‘q | Bo‘sh emas |
| `transport_type` | `VARCHAR(20)` | Yo‘q | CHECK: `BUS`, `METRO` |
| `status` | `VARCHAR(20)` | Yo‘q | CHECK: `ACTIVE`, `INACTIVE`, `MAINTENANCE` |
| `test_mode` | `BOOLEAN` | Yo‘q | Dev/test demo terminali `TRUE`; production demo seed yo‘q |
| `created_at` | `TIMESTAMPTZ` | Yo‘q | Default `CURRENT_TIMESTAMP` |
| `updated_at` | `TIMESTAMPTZ` | Yo‘q | UTC |

Index: UNIQUE `terminal_code`; `(status, transport_type)`.

### `tariffs`

| Ustun | Tip | Null | Qoidalar/maqsad |
|---|---|---:|---|
| `id` | `UUID` | Yo‘q | PK |
| `code` | `VARCHAR(50)` | Yo‘q | UNIQUE, tarif kodi |
| `name` | `VARCHAR(120)` | Yo‘q | Bo‘sh emas |
| `transport_type` | `VARCHAR(20)` | Yo‘q | CHECK: `BUS`, `METRO` |
| `amount` | `NUMERIC(19,2)` | Yo‘q | CHECK `amount > 0` va `amount = trunc(amount, 0)` |
| `currency` | `VARCHAR(3)` | Yo‘q | Default/check `UZS` |
| `effective_from` | `TIMESTAMPTZ` | Yo‘q | Amal boshlanishi, inclusive |
| `effective_to` | `TIMESTAMPTZ` | Ha | Amal tugashi, exclusive; null — chegarasiz |
| `status` | `VARCHAR(20)` | Yo‘q | CHECK: `ACTIVE`, `INACTIVE`; default `ACTIVE` |
| `created_at` | `TIMESTAMPTZ` | Yo‘q | Default `CURRENT_TIMESTAMP` |
| `updated_at` | `TIMESTAMPTZ` | Yo‘q | UTC |

CHECK: `effective_to IS NULL OR effective_to > effective_from`. Index `(transport_type, status, effective_from DESC)` va `(status, effective_to)`. Bir transport turi uchun faol amal oralig‘lari ustma-ust kelmasin: PostgreSQL `btree_gist` bilan conditional exclusion constraint yoki ekvivalent transaction-safe DB qoidasi. Payment paytida tarif `effective_from <= now < effective_to` bo‘yicha olinadi; qiymat transaction’da snapshot sifatida yoziladi.

### `transactions`

| Ustun | Tip | Null | Qoidalar/maqsad |
|---|---|---:|---|
| `id` | `UUID` | Yo‘q | PK |
| `user_id` | `UUID` | Yo‘q | FK → `users.id`, ON DELETE RESTRICT |
| `wallet_id` | `UUID` | Yo‘q | FK → `wallets.id`, ON DELETE RESTRICT |
| `card_id` | `UUID` | Ha | FK → `transport_cards.id`; top-up’da null |
| `terminal_id` | `UUID` | Ha | FK → `terminals.id`; top-up’da null |
| `tariff_id` | `UUID` | Ha | FK → `tariffs.id`; top-up’da null |
| `original_transaction_id` | `UUID` | Ha | FK → `transactions.id`; refund/reversal bog‘lanishi |
| `idempotency_key` | `VARCHAR(100)` | Yo‘q | Request replay’ini to‘sish; UNIQUE (`user_id`, `idempotency_key`) |
| `request_fingerprint` | `VARCHAR(64)` | Yo‘q | Canonical payload HMAC/hash; kalit boshqa payload bilan ishlatilmasin; Java `String` mapping’iga mos |
| `type` | `VARCHAR(30)` | Yo‘q | CHECK: `TOP_UP`, `TRANSPORT_PAYMENT`, `REFUND` |
| `status` | `VARCHAR(20)` | Yo‘q | CHECK: `PENDING`, `SUCCESS`, `FAILED`, `REVERSED` |
| `amount` | `NUMERIC(19,2)` | Yo‘q | Musbat, butun UZS; CHECK `amount > 0` va trunc check |
| `currency` | `VARCHAR(3)` | Yo‘q | CHECK `UZS` MVP’da |
| `balance_before` | `NUMERIC(19,2)` | Ha | Muvaffaqiyatli yozuv uchun non-null, >= 0 |
| `balance_after` | `NUMERIC(19,2)` | Ha | Muvaffaqiyatli yozuv uchun non-null, >= 0 |
| `mode` | `VARCHAR(20)` | Yo‘q | CHECK: MVP’da faqat `TEST` |
| `failure_code` | `VARCHAR(50)` | Ha | Ichki stack/PII emas, sanitizatsiya qilingan kod |
| `occurred_at` | `TIMESTAMPTZ` | Yo‘q | Default `CURRENT_TIMESTAMP`, UTC |
| `created_at` | `TIMESTAMPTZ` | Yo‘q | Default `CURRENT_TIMESTAMP` |

CHECK’lar: muvaffaqiyatli statusda `balance_before`/`balance_after` to‘ldirilgan; `TOP_UP` uchun card/terminal/tariff null; `TRANSPORT_PAYMENT` uchun karta, terminal va tarif bor; `SUCCESS` transport to‘lovida `balance_after = balance_before - amount`, top-up’da `balance_after = balance_before + amount`. `FAILED` urinish yozilsa, u balansni o‘zgartirmaydi va balans snapshot’lari null bo‘lishi mumkin. DB failure yuz berib transaction rollback bo‘lsa, muvaffaqiyatsiz row majburiy emas; API xato qaytaradi.

Index: UNIQUE `(user_id, idempotency_key)`; `(user_id, occurred_at DESC, id DESC)` tarix uchun; `(status, occurred_at)` operatsion monitoring; `(terminal_id, occurred_at)` terminal statistikasi; `(tariff_id, occurred_at)` tarif auditi. Moliyaviy row hard-delete/update taqiqlanadi; statusni o‘zgartirish o‘rniga reversal row va audit qo‘llanadi.

### `audit_events`

| Ustun | Tip | Null | Qoidalar/maqsad |
|---|---|---:|---|
| `id` | `UUID` | Yo‘q | PK |
| `actor_user_id` | `UUID` | Ha | FK → `users.id`, ON DELETE SET NULL; system event’da null |
| `action` | `VARCHAR(80)` | Yo‘q | Masalan `TERMINAL_STATUS_CHANGED` |
| `entity_type` | `VARCHAR(80)` | Yo‘q | O‘zgargan domain turi |
| `entity_id` | `UUID` | Ha | O‘zgargan entity ID; FK polymorphic emas |
| `request_id` | `VARCHAR(100)` | Ha | Correlation ID; secret emas |
| `details` | `JSONB` | Yo‘q | Faqat allowlisted, PII/credential’siz metadata; default `{}` |
| `occurred_at` | `TIMESTAMPTZ` | Yo‘q | Default `CURRENT_TIMESTAMP`, UTC |

Index: `(actor_user_id, occurred_at DESC)`; `(entity_type, entity_id, occurred_at DESC)`; `(action, occurred_at DESC)`. Audit yozuvi append-only va ruxsat bilan himoyalangan.

## Bog‘lanishlar va delete siyosati

- `users` 1:1 `wallets`; user o‘chirilishi wallet/tranzaksiya tarixini cascade bilan o‘chirmasligi kerak (`RESTRICT`/soft-disable).
- `users` 1:N `transport_cards`, `transactions`, `audit_events`.
- `wallets` 1:N `transactions`; transport payment’da `card`, `terminal`, `tariff` bilan N:1 bog‘lanish.
- `transactions` self-reference orqali alohida refund/reversal’ni asl yozuvga bog‘laydi.
- Karta, terminal, tarif va user moliyaviy yozuvlarga bog‘langanida hard delete emas, status o‘zgartirish/soft disable ishlatiladi.

## Seed va migration

- Flyway migration’lar ketma-ket versiyalanadi; ishlab chiqarilgan migration tahrirlanmaydi, tuzatish yangi migration orqali.
- Dev/test’da terminal va tarif seed’i mavjud bo‘lishi mumkin. Seed `dev`/`test` profili bilan cheklansin; production’da demo user, wallet, terminal yoki tarif yaratilmasin.
- Migration’dan oldin backup, production’da rollout/rollback rejasi va restore mashqi talab qilinadi.