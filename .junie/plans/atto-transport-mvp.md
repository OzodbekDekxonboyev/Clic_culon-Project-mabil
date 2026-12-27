---
sessionId: session-261226-214330-6cks
---

# Requirements

### Maqsad
Uchta beriladigan HTML prototipining dizaynini saqlagan holda ATTO’ning kengaytiriladigan texnik loyihasini hujjatlashtirish va yo‘lovchining ishlaydigan MVP oqimini yaratish.

### Qamrov
- **Birinchi deliverable:** `atto_kirish.html`, `atto_asosiy.html`, `atto_admin_panel.html` tahlili; funksional talablar va biznes qoidalari; maqsadli arxitektura, ma’lumotlar bazasi/ER diagrammasi, API va xavfsizlik talablari; MVP chegarasi va bosqichlar.
- **MVP implementatsiyasi:** ro‘yxatdan o‘tish va kirish, user bilan 0 so‘mlik wallet yaratish, transport kartasini qo‘shish/ko‘rish/bloklash, test balansini to‘ldirish, DB’dagi tarif asosida test transport to‘lovi, yangi balans va tranzaksiyalar tarixini ko‘rish.
- Stitch ZIP’dagi desktop/mobile HTML prototiplari `src/main/resources/static/stitch_atto_static_web_frontend/` ichida; wrapper va integratsiya JS’lari ularning dizaynini saqlaydi.
- Admin panel, terminal/tarif CRUD, to‘liq statistika, production deploy va tashqi provayderlar bilan integratsiya MVP implementatsiyasidan tashqarida; ular maqsadli tizim hujjatlarida keyingi bosqich sifatida ko‘rsatiladi.

### Qabul mezonlari
- Test rejimidagi amallar haqiqiy bank yoki terminal operatsiyasi sifatida ko‘rsatilmaydi.
- Muvaffaqiyatli ro‘yxatdan o‘tish user va 0 balansli wallet’ni yaratadi; telefon yagona va normalizatsiyalangan bo‘ladi.
- Karta faqat egasiga ko‘rinadi; bloklangan karta bilan to‘lov rad etiladi.
- Top-up va transport payment backend tomonidan tekshiriladi; muvaffaqiyatsiz to‘lov balansni o‘zgartirmaydi.
- Takror yuborilgan payment ikkinchi marta yechilmaydi; balans va tranzaksiya bitta yaxlit DB operatsiyasi bo‘ladi.
- UI loading, success, error, empty/server-unavailable holatlarini ko‘rsatadi va demo ma’lumotni backend ma’lumotiga aralashtirmaydi.

# Technical Design

### Hozirgi holat
Repo Spring Boot 4.2.1 va Java 21 target’li modulli monolitga aylantirilgan; `uz.atto.AttoApplication` asosiy entrypoint, testlar, PostgreSQL/Flyway migration’lari, passenger static UI va `docs/` mavjud. `demo.uz.Main` faqat IntelliJ starteridan qolgan, Spring Boot Maven plugin esa `AttoApplication`ni asosiy klass deb belgilaydi.

### Asosiy qarorlar
- **Arxitektura:** Spring Boot modulli monolit, paketlar biznes domeni bo‘yicha (`auth`, `user`, `wallet`, `card`, `payment`, `transaction`, `terminal`, `tariff`, `admin`, `statistics`, `audit`, `common`); har bir modul ichida controller/service/repository/entity/DTO chegaralari saqlanadi.
- **UI joylashuvi va auth:** berilgan HTML/CSS/JS Spring Boot static resources’dan bir origin’da xizmat qiladi. Spring Security server sessiyasi `HttpOnly` cookie bilan ishlaydi; state-changing so‘rovlarga CSRF himoyasi qo‘llanadi.
- **Pul va to‘lovlar:** `BigDecimal`, aniq so‘m aniqligi/yaxlitlash qoidasi; payment va wallet yangilanishi `@Transactional` operatsiyada, wallet qatorini lock qilish bilan sinxronlanadi. Idempotency kaliti va unique constraint takroriy yechimni to‘sadi; moliyaviy yozuvlar o‘chirilmaydi, refund alohida yozuv bo‘ladi.
- **Tashqi xizmatlar:** bank, SMS va jismoniy terminal ulanishi yo‘q; top-up, terminal va payment faqat aniq belgilangan test/simulyatsiya rejimida. Demo seed faqat development/test muhitida.

### Maqsadli DB va ER
Boshlang‘ich migration’lar MVP uchun `users`, `wallets`, `transport_cards`, `terminals`, `tariffs`, `transactions` jadvallarini, keyingi admin amallari uchun `audit_events` jadvalini loyihalaydi. Barcha jadvallarda PK/FK, nullability, unique/check constraint, pul va vaqt turlari hamda qidiruv/filtr index’lari `docs/database.md`da belgilanadi. User-wallet `1:1`; user-card va user-transaction `1:N`; terminal/tariff bilan transaction bog‘lanishi ko‘rsatiladi.

```mermaid
erDiagram
  USERS ||--|| WALLETS : owns
  USERS ||--o{ TRANSPORT_CARDS : owns
  USERS ||--o{ TRANSACTIONS : initiates
  TERMINALS ||--o{ TRANSACTIONS : accepts
  TARIFFS ||--o{ TRANSACTIONS : prices
  USERS ||--o{ AUDIT_EVENTS : triggers
```

### API va komponent oqimi
`/api/v1` prefiksidagi DTO-based REST API login/register, `users/me`, wallet/top-up, cards, payments/transactions va maqsadli admin/statistics endpointlarini hujjatlashtiradi; yagona error response ishlatiladi. MVP implementatsiyasi passenger oqimini beradi, admin endpoint’lari keyingi bosqich uchun hujjatlashtiriladi.

```mermaid
graph LR
  B[Browser UI] -->|Cookie + CSRF| S[Spring Security]
  S --> C[REST Controllers]
  C --> M[Domain Services]
  M --> R[Repositories]
  R --> P[(PostgreSQL)]
  S -->|Static HTML CSS JS| B
```

### Hujjat va fayl tuzilmasi
- `pom.xml` va `src/main/java/uz/atto/AttoApplication.java`; domen paketlari `src/main/java/uz/atto/` ostida.
- `src/main/resources/application.yml`, `src/main/resources/db/migration/`, hamda berilgan HTML’lar `src/main/resources/static/` ichida; JS vazifasiga qarab `static/js/`ga ajratiladi.
- Testlar `src/test/java/uz/atto/`; PostgreSQL/ilova uchun `docker-compose.yml`, `.env.example`, `Dockerfile` va `README.md`.
- `docs/architecture.md`, `docs/database.md`, `docs/api.md`, `docs/requirements.md`, `docs/security-checklist.md` maqsadli tizimni, cheklovlarni va production’dan oldingi tekshiruvlarni qayd etadi.

### Xavfsizlik va xavflar
Backend ownership va role authorization’ni majburiy tekshiradi; parollar hash qilinadi, maxfiy qiymatlar config/environment’da saqlanadi, loglarda telefon/karta sirlarini chiqarish taqiqlanadi. Full PAN/CVV saqlanmaydi. Audit, xatolarni sanitizatsiya qilish, timezone (`Asia/Tashkent`) va DB’dagi UTC saqlash qoidalari hujjatlashtiriladi. Real ishga tushirishdan oldin mustaqil xavfsizlik tekshiruvi, CSRF/cookie sozlamalari va moliyaviy operatsiyalar bo‘yicha review talab qilinadi.

# Testing

### Tekshirish yondashuvi
JUnit 5 va Mockito bilan service qoidalarini, Spring integration testlari bilan HTTP/security/DB oqimini tekshirish; PostgreSQL xulqiga bog‘liq testlarda Testcontainers ishlatish. Bajarmagan test natijasi muvaffaqiyatli deb ko‘rsatilmaydi.

### Asosiy ssenariylar
- Ro‘yxatdan o‘tish, takroriy telefon rad etilishi, parol hash’i va wallet yaratish.
- Passenger faqat o‘z user/wallet/card/transaction ma’lumotini ko‘rishi; admin resurslariga passenger kira olmasligi.
- Karta qo‘shish, duplicate raqam rad etilishi va bloklangan karta bilan payment’ning rad qilinishi.
- Yetarli balansda DB tarifidan payment bajarilishi, balans/tranzaksiya birga saqlanishi; yetarli bo‘lmagan balansda ikkalasi ham o‘zgarmasligi.
- Idempotency key bilan takroriy so‘rov va parallel payment’larda balansning to‘g‘ri qolishi.
- UI API muvaffaqiyatsizligi, loading, bo‘sh tarix va server mavjud emas holatlarida to‘g‘ri xabar berishi.

### Chegaralar
Real bank/SMS/transport terminal integratsiyasi, ishlab chiqarish xavfsizligi sertifikatsiyasi va admin statistikasining to‘liq implementatsiyasi MVP testlarining qamroviga kirmaydi; ular keyingi ishlar sifatida qayd etiladi.

# Delivery Steps

### ✓ Step 1: HTML va tizim talablari tahlilini hujjatlashtirish
MVP chegarasi va maqsadli ATTO tizimi dizayn, ma’lumotlar modeli hamda API hujjatlarida aniq belgilanadi.
- Biriktiriladigan `atto_kirish.html`, `atto_asosiy.html`, `atto_admin_panel.html` fayllaridagi layout, rang, responsive holat, formalar, tugmalar va modal oqimlarini inventarizatsiya qilish.
- Hozirgi repository holatini va dizayndan keladigan backend ehtiyojlarini `docs/requirements.md` hamda `docs/architecture.md`da yozish.
- To‘liq maqsadli schema/constraint/index, ER diagramma va API request/response/error shakllarini `docs/database.md` va `docs/api.md`da belgilash.
- Biznes qoidalari, role/ownership, timezone, test-only integratsiyalar, security checklist va ishlab chiqarish oldi ishlarini hujjatlashtirish.
- Ishlaydigan MVP’ni passenger oqimi bilan chegaralab, admin/real integrations ishlarini keyingi bosqichga qoldirish.

### ✓ Step 2: Spring Boot, PostgreSQL va ro‘yxatdan o‘tish/kirish asosini yaratish
Loyiha Spring Boot modulli monolit sifatida ishga tushadi va ro‘yxatdan o‘tgan passenger uchun DB’da wallet yaratiladi.
- `pom.xml`ni Java 21 mos Spring Boot, Web, Data JPA, Security, Validation va Flyway dependency’lariga moslashtirish; `Main.java` starterini `AttoApplication` bilan almashtirish.
- `uz.atto` domen paketlari, umumiy DTO/error handling va constructor injection qatlamlarini tashkil etish.
- PostgreSQL konfiguratsiya, Flyway boshlang‘ich migration, `users`/`wallets` modeli, constraints/indexes va dev/test profile seed’i нэмэх.
- Session-cookie auth, CSRF, password hashing, telefon normalizatsiyasi va `/api/v1/auth/register`, `login`, `logout`, `users/me` oqimlarini amalga oshirish.
- Login/ro‘yxatdan o‘tish HTML shakllarini berilgan dizaynga mos API bilan ulash; register, duplicate phone, unauthorized/ownership va DB integration testlarini qo‘shish.

### ✓ Step 3: Wallet va transport kartasi oqimini frontend bilan ulash
Passenger wallet va transport kartalarini ko‘radi, karta boshqaradi hamda faqat test rejimida balansini to‘ldiradi.
- `wallet`, `card`, `transaction` modullarida entity/repository/service/controller/DTO’larni ajratish; `BigDecimal` va pul formatini belgilash.
- `transport_cards` va `transactions` Flyway migration’larini, karta ownership/status, main/reserve qoidalari va zarur unique constraint’larni qo‘shish.
- Wallet ko‘rish, test top-up, karta qo‘shish/list/block/unblock endpointlarini `/api/v1` ostida yaratish; test top-up’ni real bank operatsiyasi emasligi sifatida ajratish.
- `atto_asosiy.html`ga wallet/card/transaction ko‘rinishlarini ulab, loading/success/error/empty/server-unavailable holatlarini qo‘shish; kerakli JS’ni `api.js`, `wallet.js`, `cards.js` kabi vazifaviy fayllarga ajratish.
- Yangi karta, duplicate, egaga tegishlilik, bloklash va test top-up uchun unit/integration testlar qo‘shish.

### * Step 4: Test transport to‘lovi va yakuniy passenger MVP’ni tayyorlash
Passenger DB tarifidan foydalanib idempotent test payment qiladi va yangilangan balans hamda tranzaksiyani ko‘radi.
- MVP uchun `terminals` va `tariffs` migration/model’larini hamda development/test muhitidagi aniq test terminal/tarif seed’ini qo‘shish; production’da demo seed bermaslik.
- Payment service’da karta/terminal/tarif/balans tekshiruvini, wallet qatorini lock qilishni, `@Transactional` balans debit + tranzaksiya yozuvini va idempotency unique kalitini amalga oshirish.
- `POST /api/v1/payments`, `GET /api/v1/transactions`ni va yagona error formatidagi muvaffaqiyatsizliklarni frontendga ulash; payment tugmasi simulyatsiya ekanini ochiq ko‘rsatish.
- Yetarli mablag‘, bloklangan karta, inactive terminal, duplicate so‘rov, parallel payment va rollback holatlari uchun testlar yozish/ishga tushirish.
- `docker-compose.yml`, `.env.example`, `Dockerfile`, README ishga tushirish ko‘rsatmalari va demo cheklovlarini MVP’ga mos yakunlash.