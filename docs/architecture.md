# ATTO transport payment system — arxitektura

## Maqsad va chegaralar

MVP bitta Java/Spring Boot deployable modulli monolit va PostgreSQL’dan foydalanadi. HTML/CSS/JavaScript resurslari Spring Boot’dan shu origin’da tarqatiladi. Bu MVP’da CORS’ni talab qilmaydi va server sessiyasi uchun qulay. Bank, SMS va fizik terminal integratsiyasi yo‘q; top-up hamda transport to‘lovi faqat test/simulyatsiya.

## Komponent oqimi

```mermaid
graph LR
  B[Browser UI: HTML CSS JS] -->|Same-origin HTTPS, session cookie, CSRF| S[Spring Security]
  S --> C[REST Controllers /api/v1]
  C --> A[Application Services]
  A --> D[Domain modules]
  D --> R[Spring Data repositories]
  R --> P[(PostgreSQL)]
  S -->|Static resources| B
```

Controller faqat HTTP/DTO chegarasini bajaradi; biznes qoidasi service/domain’da. JPA entity API’dan qaytarilmaydi. Request va response DTO’lari alohida, constructor injection qo‘llanadi.

## Modullar va mas’uliyatlar

| Modul | Mas’uliyat | MVP holati |
|---|---|---|
| `auth` | Register/login/logout, server session, authentication DTO | MVP |
| `user` | Passenger profili, telefon normalizatsiyasi, role/status | MVP |
| `wallet` | UZS balans, test top-up, wallet lock va pul qoidalari | MVP implementatsiya qilindi |
| `card` | Transport kartasi, ownership, main/reserve va status | MVP implementatsiya qilindi |
| `payment` | Test terminal/tarif bilan atomar, idempotent debit | 4-bosqich |
| `transaction` | Moliyaviy append-only tarix va query | Top-up tarixi implementatsiya qilindi; transport payment keyingi bosqich |
| `terminal`, `tariff` | Terminal holati, tarifning amal oralig‘i | Seed/query darajasida MVP; admin CRUD keyin |
| `admin`, `statistics` | Ruxsatli boshqaruv, dashboard va aggregatlar | Hujjatlangan target; implementatsiya keyin |
| `audit` | Muhim admin/security harakatlari uchun audit trail | Target; MVP’da maxfiy qiymatlarni loglamaslik shart |
| `common` | Xato javobi, validation, vaqt/pul konvensiyasi | MVP |

Paket ko‘rinishi:

```text
src/main/java/uz/atto/
  AttoApplication.java
  auth/{controller,service,dto}
  user/{entity,repository,service,dto}
  wallet/{entity,repository,service,controller,dto}
  card/{entity,repository,service,controller,dto}
  payment/{service,controller,dto}
  transaction/{entity,repository,service,controller,dto}
  terminal/{entity,repository,service}
  tariff/{entity,repository,service}
  admin/{controller,service,dto}
  statistics/{controller,service,dto}
  audit/{entity,repository,service}
  common/{config,error,validation}
```

Modul ichidagi ichki paketlar faqat o‘sha modul kerak bo‘lganida yaratiladi; keraksiz boilerplate va bo‘sh package’lar majburiy emas.

## Web va autentifikatsiya

- UI `src/main/resources/static/` ichida; berilgan HTML’lar mavjud bo‘lgach shu yerga ko‘chiriladi. JS vazifaga ko‘ra `static/js/`da ajratiladi.
- Spring Security server-side session va `HttpOnly` session cookie ishlatadi. Production’da faqat HTTPS, `Secure`, mos `SameSite` siyosati; local development alohida konfiguratsiya.
- State-changing so‘rovlarda CSRF token talab qilinadi (`X-CSRF-TOKEN` header). CSRF token auth credential emas; session cookie `HttpOnly` bo‘lib qoladi.
- `/api/v1/**` DTO-based JSON API. Xatolar yagona formatda, stack trace va DB tafsilotlarisiz qaytariladi.
- Authorization serverda bajariladi. Passenger’ning user ID’si request body/path’dan ishonilmaydi; authenticated principal’dan olinadi.

## Muhim domain oqimlari

### Register

Controller request validatsiya qiladi; auth service telefonni normalizatsiya qiladi, parolni hash qiladi; user va 0 balansli wallet bir `@Transactional` operatsiyada saqlanadi. DB unique constraint parallel duplicate phone register’ni ham to‘sadi.

### Top-up va transport payment

Service idempotency key’ni foydalanuvchi scope’ida tekshiradi. Wallet qatori `SELECT ... FOR UPDATE`/JPA pessimistic write lock bilan olinadi. Validatsiya, balans o‘zgarishi va transaction ledger insert bitta `@Transactional` doirasida bajariladi. DB unique constraint idempotency’ning oxirgi himoyasi bo‘ladi. Xatoda rollback; client bergan balans/tarifga ishonilmaydi.

### Idempotency

`Idempotency-Key` header top-up va payment uchun majburiy UUID/opaque qiymat. Uning user scope, operation va canonical request fingerprint’i saqlanadi yoki transaction row bilan bog‘lanadi. Aynan bir key va aynan bir payload avvalgi natijani qaytaradi; boshqa payload `409`.

## Ma’lumotlar bazasi

PostgreSQL — yagona haqiqat manbai. Flyway schema migration’larni boshqaradi; Hibernate schema yaratmaydi (`validate` yoki ekvivalent). `users`, `wallets`, `transport_cards`, `terminals`, `tariffs`, `transactions` MVP/target model; `audit_events` admin bosqichiga tayyorlanadi. Batafsil column/constraint/index va ER `docs/database.md`da.

Test seed faqat `dev`/`test` profilida. Production’da demo user, terminal, tarif yoki balans avtomatik seed qilinmaydi. DB credential va kriptografik kalitlar environment/secret manager’dan olinadi, repoga yozilmaydi.

## Pul, vaqt va operatsion tamoyillar

- Pul: Java `BigDecimal`, UZS, fractional so‘m rad qilinadi; DB `NUMERIC(19,2)` va butunlik check. Float/double yo‘q.
- Vaqt: DB UTC instant (`timestamptz`), user/statistika ko‘rinishi `Asia/Tashkent`.
- Moliyaviy tranzaksiyalar append-only; tuzatishlar alohida refund/reversal yozuvi.
- Loglar request ID, error code va zarur texnik kontekstni oladi; parol, session ID, CSRF, to‘liq telefon/karta raqami yoki maxfiy kalit yozilmaydi.
- API pagination, maksimal page size va input uzunliklari cheklanadi.

## Target deployment va muhitlar

`dev`, `test`, `prod` profillari configuration orqali ajratiladi. MVP’da Docker Compose lokal PostgreSQL va ilovani ko‘tarish uchun mo‘ljallangan; production topologiyasi, TLS termination, secret manager, backup/restore, monitoring va alerting alohida operatsion ishlar sifatida ko‘riladi. CI’da unit/integration testlar; PostgreSQL’ga bog‘liq tekshiruvlar Testcontainers yoki ajratilgan test DB’dan foydalanadi.

## Xavfsizlik va production oldi

Checklist `docs/security-checklist.md`da. Production oldidan mustaqil security review, CSRF/session cookie sozlamalari, rate limit, dependency scanning, migratsiya rollback strategiyasi, backup restore mashqi, observability va moliyaviy invariantlar review qilinishi shart. Haqiqiy bank/terminal integratsiyasi uchun rasmiy provayder, shartnoma/ruxsat va alohida threat-model talab qilinadi.