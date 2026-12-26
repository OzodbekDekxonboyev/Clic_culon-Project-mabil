# ATTO transport payment system — xavfsizlik checklist’i

Ushbu ro‘yxat MVP uchun minimal talab va production’dan oldingi review nuqtalaridir; bajarilganini test/evidence bo‘lmasa belgilangan deb hisoblamang.

## Authentication va session

- [ ] Parollar adaptive hash (BCrypt yoki Argon2id) bilan saqlanadi; plaintext, reversible encryption yoki log yo‘q.
- [ ] Registration paroli kamida 12 belgidan iborat va BCrypt’ning UTF-8 72-byte chegarasidan oshmaydi; undan uzun input jim kesilmaydi.
- [ ] Login xabarlari telefon mavjudligini oshkor qilmaydi; login/register uchun rate limit va abuse monitoring mavjud.
- [ ] Session fixation’dan himoya: muvaffaqiyatli login’da session ID rotate; logout’da server sessiya bekor qilinadi.
- [ ] Session cookie `HttpOnly`; production HTTPS’da `Secure`, mos `SameSite`, minimal path/domain va oqilona idle/absolute timeout.
- [ ] Password reset SMS/identity provider bo‘lmasa ishlab turgandek ko‘rsatilmaydi; test stub production’da yoqilmaydi.

## CSRF, browser va transport

- [ ] Cookie-session bilan barcha state-changing endpoint’larda CSRF token tekshiriladi; GET mutatsiya qilmaydi.
- [ ] Static UI va API bir origin’da; keraksiz CORS yo‘q. Zarur bo‘lsa origin allowlist aniq.
- [ ] Production TLS majburiy; HSTS va tegishli security headers tekshirilgan.
- [ ] HTML output escape qilinadi; `innerHTML`/user input xavfsiz ishlatiladi; CSP siyosati XSS riskiga qarshi ko‘rib chiqiladi.

## Authorization va ma’lumot egaligi

- [ ] Backend har request’da authenticated user/role tekshiradi; UI’dagi yashirish authorization emas.
- [ ] Passenger wallet/card/transaction query’lari joriy user ID bilan scoped; IDOR/ownership testlari mavjud.
- [ ] Public registration faqat `PASSENGER` yaratadi; admin roli faqat vakolatli provisioning’da beriladi.
- [ ] Admin API’lar role-guard bilan; audit’ga muhim o‘zgarishlar yoziladi.
- [ ] User/client yuborgan balance, tariff, owner ID yoki role authoritative sifatida qabul qilinmaydi.

## Moliyaviy yaxlitlik

- [ ] Pul `BigDecimal` va DB numeric; float/double ishlatilmaydi, fractional so‘m aniqlangan siyosat bo‘yicha rad etiladi.
- [ ] Top-up/payment’da server tekshiruvlari, wallet lock, balans va ledger yozuvi yagona DB transaction’da.
- [ ] Wallet balans manfiy bo‘lishiga DB check bor; parallel debit testlari mavjud.
- [ ] Idempotency kalitlari DB unique constraint bilan himoyalangan; qayta yuborish ikkinchi debit qilmaydi; key/payload collision rad etiladi.
- [ ] Muvaffaqiyatsiz/rollback qilingan amal balansni o‘zgartirmaydi; ledger yozuvlarini hard-delete qilmaydi.
- [ ] Tariff/terminal/card status va ownership serverda to‘lovdan oldin tekshiriladi.
- [ ] MVP top-up/payment har doim test mode sifatida ko‘rsatiladi; tashqi moliyaviy operatsiyaga o‘xshatib ko‘rsatilmaydi.

## Maxfiylik va saqlanadigan ma’lumot

- [ ] Bank kartasining full PAN/CVV umuman saqlanmaydi.
- [ ] Transport card raqami kerak bo‘lmasa xom ko‘rinishda saqlanmaydi; fingerprint/HMAC key DB’dan tashqarida; UI maskalaydi.
- [ ] Telefon normalizatsiyalangan va zarur joyda maskalangan; log/error/analytics’da raw PII yo‘q.
- [ ] API response faqat zarur maydonlarni beradi; entity’ni JSON serialize qilmaydi.
- [ ] Retention, user ma’lumotini o‘chirish/deactivate qilish va audit retention siyosati production oldidan tasdiqlanadi.

## Input, error, logging va audit

- [ ] Jakarta Validation va server-side allowlist; uzunlik, format, musbat summa, pagination maksimumlari cheklangan.
- [ ] Xato JSON’da stack trace, SQL, DB schema, secret yoki ichki server tafsiloti chiqmaydi.
- [ ] Loglarda parol, session ID, CSRF token, access credential, raw phone/card raqami va secret yo‘q.
- [ ] Request/correlation ID mavjud; loglar sanitizatsiya qilingan va kirish nazorati bilan himoyalangan.
- [ ] Admin muhim amallari append-only audit event’da actor/action/entity/time/request ID bilan qayd etiladi; PII minimal.

## Configuration va supply chain

- [ ] DB paroli, cookie signing/config secret, HMAC key va boshqa secret Git’ga kirmaydi; secret manager/env’da.
- [ ] Dev/test seed profile bilan cheklangan; production startup demo data qo‘shmaydi.
- [ ] Dependency versiyalari pinlangan va vulnerability scanning qilinadi; eskirgan/keraksiz dependency olib tashlanadi.
- [ ] DB user eng kam privilege; migration user/runtime user imkon qadar ajratiladi.
- [ ] Production backup shifrlangan; restore amalda tekshirilgan; migration/rollback va incident response rejasi mavjud.

## Mustaqil production review shartlari

- [ ] Mutaxassis Spring Security session/CSRF/cookie konfiguratsiyasini kod va browser test bilan ko‘rib chiqdi.
- [ ] Threat model, authorization/IDOR, injection, XSS, CSRF, brute force, rate limit va secret handling tekshirildi.
- [ ] Parallel payment, idempotency replay, transaction rollback va DB isolation/locking mustaqil review qilindi.
- [ ] Dependency/container/image scan va konfiguratsiya auditida kritikal/high finding’lar bartaraf etildi yoki yozma risk qabul qilindi.
- [ ] Real bank, SMS yoki transport terminali ulanadigan bo‘lsa, rasmiy provayder, shartnoma/ruxsat, credential lifecycle, callback signature/replay himoyasi va alohida integration test tasdiqlangan.
- [ ] Production monitoring, alerting, backup/restore, incident response, data retention va operator vakolatlari tayyor.