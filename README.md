# ATTO transport payment MVP

ATTO yo‘lovchi MVP’si: Spring Boot modulli monolit, PostgreSQL, Flyway va foydalanuvchi taqdim etgan Stitch dizaynidagi responsive HTML/CSS/JavaScript. Bank, SMS yoki jismoniy validator integratsiyasi yo‘q; balans to‘ldirish hamda transport to‘lovi faqat TEST/SIMULYATSIYA.

## Hozir ishlaydigan oqim

- Ro‘yxatdan o‘tish/kirish, server sessiyasi, CSRF va `users/me`.
- PostgreSQL’da user bilan birga 0 UZS hamyonini yaratish.
- Hamyonni ko‘rish, test top-up, transport kartalarini qo‘shish/ko‘rish/bloklash/faollashtirish/asosiy qilish.
- Dev/test’da seeded TEST terminali va DB tarifidan foydalangan idempotent test transport to‘lovi.
- Balans va tranzaksiyalar tarixini ko‘rish.
- Desktop va mobil dizaynlar asl Stitch HTML fayllaridan yuklanadi; original ZIP va dizayn fayllarini o‘zgartirmang.

Admin CRUD/statistika, haqiqiy provayder/terminal integratsiyasi va production deploy bu MVP doirasiga kirmaydi.

## Talablar

- Java 21 (source/bytecode target 21).
- Maven 3.9+ yoki IntelliJ IDEA Maven importi.
- Lokal ishga tushirish uchun PostgreSQL 15+; Docker Compose varianti uchun Docker Engine/Desktop.
- PostgreSQL foydalanuvchisi `atto` schema yaratish huquqiga ega bo‘lishi kerak.

## Lokal ishga tushirish (IntelliJ yoki Maven)

`application.yml` default holatda `jdbc:postgresql://localhost:5432/db_attoproject_spring` va `db_spring_atto` user’idan foydalanadi. `DB_PASSWORD`ni faqat IntelliJ Run Configuration/Maven configuration environment variable’iga yoki lokal shell environment’iga kiriting; parolni source/config faylga commit qilmang.

PowerShell joriy oynasida:

```powershell
$env:DB_PASSWORD = '<PostgreSQL parolingiz>'
$env:CARD_FINGERPRINT_SECRET = '<kamida 32 byte random lokal kalit>'
mvn spring-boot:run
```

IntelliJ’da `AttoApplication`ni ishga tushirsangiz, ayni environment variable’larni uning Run Configuration’iga qo‘shing. Ilova PostgreSQL’ga ulanganda Flyway `atto` schema va V1–V4 migration’larini avtomatik qo‘llaydi; mavjud `public` schema o‘zgartirilmaydi. Default `dev` profili test terminal/tarif seed qiladi, demo user yoki balans yaratmaydi.

Brauzer: `http://localhost:8080/atto_kirish.html` (yoki `/`).

## Testlar

```powershell
mvn test
```

`mvn test` Docker talab qilmaydigan unit testlarni ishga tushiradi. PostgreSQL integration testlar Testcontainers ishlatadi va default test set’iga kiritilmagan; Docker Engine ishlayotgan paytda ularni alohida `mvn -Pintegration verify` bilan ishga tushiring. Docker bo‘lmasa integration natijasi tasdiqlanmagan hisoblanadi.

## Docker Compose

1. `.env.example` faylini `.env` qilib nusxalab, `DB_PASSWORD` va `CARD_FINGERPRINT_SECRET`ni o‘zingizning lokal secret’laringizga almashtiring. `.env` git’ga kirmaydi.
2. Build/test va jar yaratish:

```powershell
mvn clean package
```

3. Compose ishga tushirish:

```powershell
docker compose up --build
```

Ilova `http://localhost:8080/atto_kirish.html`da, PostgreSQL host porti `5433`da bo‘ladi. Ma’lumotlar `atto-postgres-data` volume’da saqlanadi. Ma’lumot yo‘qotishi mumkin bo‘lgan `down -v` buyrug‘ini backup qilmasdan ishlatmang.

## API va muhitlar

- API contract: [`docs/api.md`](docs/api.md)
- Arxitektura: [`docs/architecture.md`](docs/architecture.md)
- DB/ER va migration qoidalari: [`docs/database.md`](docs/database.md)
- Xavfsizlik checklist: [`docs/security-checklist.md`](docs/security-checklist.md)
- Dev/test profillari test terminal/tarif yaratadi; `prod` profili demo seed qilmaydi, `atto` schema oldindan DB administrator tomonidan yaratiladi.
- Sessiya cookie `HttpOnly`, state-changing endpointlar CSRF talab qiladi; prod HTTPS’da `SESSION_COOKIE_SECURE=true` bo‘lishi kerak.
- Production’da `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` va kamida 32 byte `CARD_FINGERPRINT_SECRET` secret manager/environment orqali ta’minlanadi.

## Demo va moliyaviy cheklovlar

`TEST` top-up bankdan pul olmaydi. `TEST` payment dev/test DB’dagi tarifdan debit qiladi va passenger wallet’i/tranzaksiyasini o‘zgartiradi, lekin haqiqiy transport terminali bilan aloqa qilmaydi. Haqiqiy pul yoki validator’ga ulash uchun rasmiy provayder/terminal, ruxsatlar, threat-model va mustaqil xavfsizlik hamda moliyaviy audit zarur.