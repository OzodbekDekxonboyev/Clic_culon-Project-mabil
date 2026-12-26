# ATTO transport payment system — talablar

## Maqsad

ATTO yo‘lovchi oqimining kengaytiriladigan texnik loyihasini hujjatlashtirish va test muhitida ishlaydigan MVP yaratish. MVP transport to‘lovini va balans to‘ldirishni faqat simulyatsiya qiladi; haqiqiy bank, SMS yoki transport terminaliga ulanmaydi.

## Hozirgi holat va cheklovlar

- Repository hozircha IntelliJ starteri: Maven konfiguratsiyasi va `demo.uz.Main` mavjud. Mavjud `pom.xml` compiler source/target qiymatlari 27 qilib belgilangan; Spring Boot ilovasiga o‘tishda rejalashtirilgan mos LTS — Java 21.
- `atto_kirish.html`, `atto_asosiy.html` va `atto_admin_panel.html` repository’da yo‘q. Shu sababli bu hujjat HTML fayllarining ranglari, shriftlari, responsive xatti-harakati, joylashuvi yoki aniq modal/formalarini tahlil qilgan deb da’vo qilmaydi.
- Quyidagi UI funksiyalari foydalanuvchi bergan loyiha tavsifidan olingan. Asl HTML’lar taqdim etilgach, har bir sahifa va interaktiv element alohida inventarizatsiya qilinib, moslik tafsilotlari to‘ldiriladi.

## Qamrov

### MVP — passenger oqimi

- Yo‘lovchini telefon va parol bilan ro‘yxatdan o‘tkazish va tizimga kiritish.
- Ro‘yxatdan o‘tgan yo‘lovchi uchun `UZS 0` boshlang‘ich balansli wallet yaratish.
- O‘z wallet’i va transport kartalarini ko‘rish; transport kartasini qo‘shish, vaqtincha bloklash va qayta faollashtirish.
- Faqat test rejimida balans to‘ldirish; javob va UI’da bu haqiqiy bank amali emasligini aniq ko‘rsatish.
- Development/test ma’lumotlar bazasidagi faol test terminali va tarif asosida simulyatsiya qilingan transport to‘lovi.
- Balans va tranzaksiyalar tarixini ko‘rish.
- Mobil/desktop’da ishlash, yuklanish, muvaffaqiyat, xato, bo‘sh ro‘yxat va server mavjud emas holatlarini ko‘rsatish.

### MVP’dan tashqari

- Admin panelning ishlaydigan CRUD/statistika oqimlari; ular maqsadli API va arxitekturada hujjatlashtiriladi.
- Haqiqiy bank/top-up provayderi, SMS, jismoniy validator/terminal, push xabarnoma va tashqi identifikatsiya.
- Production deploy, sertifikatsiya, real pul bilan ishlash, refund operatsiyasining to‘liq operator jarayoni.
- HTML’lar taqdim etilmaguncha ularning dizaynini saqlashga oid aniq audit va frontend moslashtirish.

## Rollar

| Rol | MVP ruxsatlari | Keyingi bosqich |
|---|---|---|
| `PASSENGER` | Ro‘yxatdan o‘tish/kirish, o‘z profili, wallet’i, kartalari va tranzaksiyalarini boshqarish/ko‘rish | Faqat o‘z resurslari; boshqa user ID yuborib ma’lumot olish taqiqlanadi |
| `ADMIN` | Ochiq ro‘yxatdan o‘tish orqali yaratilmaydi; MVP’da admin UI/API majburiy emas | Yo‘lovchi, karta, terminal, tarif, audit va statistika boshqaruvi; server tomonda role tekshiruvi |
| `SUPPORT`, `OPERATOR` | MVP’da yo‘q | Keyin minimal vakolat tamoyili bilan alohida qo‘shilishi mumkin |

## Funksional talablar

### Ro‘yxatdan o‘tish va kirish

1. Ro‘yxatdan o‘tish ism, familiya, telefon, parol va parol tasdig‘ini qabul qiladi.
2. Telefon raqami O‘zbekiston formati bo‘yicha normalizatsiya qilinadi va yagona bo‘ladi. Format yoki raqamning haqiqiy egasiga tegishliligi aniqlanmasa, ro‘yxatdan o‘tish rad etiladi; SMS orqali tekshiruv hozircha yo‘q.
3. Parol serverda adaptive password hash (masalan, BCrypt) ko‘rinishida saqlanadi. Tasdiqlash maydoni doimiy saqlanmaydi.
4. Muvaffaqiyatli ro‘yxatdan o‘tish `PASSENGER` user va `UZS 0` wallet’ni bitta DB transaction’da yaratadi.
5. Login telefon va parolni tekshiradi, server sessiyasini yangilaydi; logout sessiyani bekor qiladi. Xato javobi login ma’lumoti to‘g‘riligini oshkor qilmaydi.
6. Parolni tiklash SMS/rasmiy tekshiruv provayderisiz haqiqiy xizmat sifatida berilmaydi. MVP’da mavjud bo‘lmasa, tugma yashiriladi yoki test cheklovi ochiq ko‘rsatiladi.

### Wallet, kartalar va tranzaksiyalar

1. Yo‘lovchi faqat o‘z wallet’i, kartalari va tranzaksiyalarini ko‘ra oladi.
2. Transport karta raqami takrorlanmasligi kerak. Bank kartasi boshqa domen obyektidir; bank kartasining PAN/CVV saqlanmaydi.
3. Har bir yo‘lovchida ko‘pi bilan bitta `MAIN` karta bo‘ladi; yangi karta asosiy bo‘lmasa `RESERVE`. Asosiy kartani almashtirish bir transaction’da bajariladi. `BLOCKED` yoki `EXPIRED` karta to‘lov uchun yaroqsiz.
4. Test top-up summasi serverda validatsiya qilinadi; client balansni yoki valyutani belgilay olmaydi. Har bir moliyaviy so‘rov idempotency kalitiga ega.
5. To‘lovda server karta egasini va holatini, terminal holatini, tegishli faol tarifni, UZS valyutasini va yetarli balansni tekshiradi.
6. Muvaffaqiyatli debit, balans yangilanishi va tranzaksiya yozuvi bitta DB transaction’da bajariladi. Wallet qatori pessimistic lock yoki ekvivalent serializatsiya bilan himoyalanadi.
7. Qayta yuborilgan bir xil idempotency key yangi debit qilmaydi; xuddi shu natija qaytariladi. Kalit boshqa payload bilan qayta ishlatilsa, `409 Conflict` qaytariladi.
8. Moliyaviy yozuvlar o‘chirilmaydi. Refund, agar keyinchalik yoqilsa, asl tranzaksiyaga ishorali alohida yozuv bo‘ladi.

## Asosiy biznes oqimlari

### Ro‘yxatdan o‘tish

`POST /api/v1/auth/register` → telefonni normalizatsiya qilish va unique tekshirish → parolni hash qilish → `users` va nol balansli `wallets` yozuvlarini atomar saqlash → sessiya ochish yoki aniq belgilangan login talabini qaytarish.

### Test balansini to‘ldirish

`POST /api/v1/wallet/top-ups` → autentifikatsiya/CSRF → summa va idempotency validatsiyasi → test kanal ekanini belgilash → wallet lock → balansni oshirish va `TOP_UP/SUCCESS` tranzaksiyasini atomar yozish. Tashqi bank hisobidan pul olinmaydi.

### Test transport to‘lovi

`POST /api/v1/payments` → autentifikatsiya/CSRF → karta ownership/status → faol test terminali/tarifi → wallet lock → yetarli balans → debit va `TRANSPORT_PAYMENT/SUCCESS` tranzaksiyasini atomar saqlash. Validatsiya yoki DB xatosida debit commit qilinmaydi.

## UI va ko‘rinish holatlari

| Holat | Talab |
|---|---|
| Loading | So‘rov davomida tegishli tugma takror bosilmasin, yuklanish holati ko‘rinsin |
| Success | API qaytargan balans/tranzaksiya ko‘rsatilsin; success matni test amali ekanini yashirmasin |
| Error | Foydalanuvchiga sanitizatsiya qilingan, amaliy xabar ko‘rsatilsin; ichki stack trace chiqmasin |
| Empty | Karta yoki tarix bo‘lmasa bo‘sh holat va ruxsat etilgan keyingi amal ko‘rsatilsin |
| Server unavailable | API javob bermasa backend ma’lumoti demo qiymat bilan almashtirilmasin; qayta urinish taklif qilinsin |

HTML prototiplari kelgach, har bir haqiqiy form/tugma/modal uchun ushbu holatlar va tegishli endpoint mosligi sahifalar kesimida qayd etiladi.

## Target admin dashboard metrikalari

Admin dashboard keyingi bosqichga tegishli; ko‘rsatkichlar ma’nosi oldindan ajratiladi:

- **Kompaniya balansi:** MVP schema’da kompaniya wallet’i yoki kompaniya ledger’i yo‘q. Shu sabab bu qiymat hozir mavjud emas; passenger wallet’lari yig‘indisini kompaniya aktivi sifatida ko‘rsatish taqiqlanadi. Kerak bo‘lsa keyingi bosqichda alohida legal-entity wallet/ledger modeli va accounting talablari tasdiqlanadi.
- **Muvaffaqiyatli to‘lov summasi:** tanlangan davrdagi `SUCCESS` va `TRANSPORT_PAYMENT` tranzaksiyalarining `amount` yig‘indisi; top-up/refund kiritilmaydi.
- **To‘lovlar soni:** shu davrdagi `SUCCESS` va `TRANSPORT_PAYMENT` qatorlari soni; idempotent replay ikkinchi qator hisoblanmaydi.
- **Faol terminallar:** `ACTIVE` statusdagi terminal qatorlari; **jami terminallar:** `ACTIVE`, `INACTIVE`, `MAINTENANCE` qatorlarining barchasi.
- **Yo‘lovchilar soni:** `PASSENGER` rolidagi ro‘yxatdan o‘tgan account’lar; o‘chirilgan/disabled account’larni alohida ajratib ko‘rsatish kerak.
- Sana oralig‘i `Asia/Tashkent` bo‘yicha yarim ochiq `[from, to)` bo‘lib, DB query UTC instant’lariga aylantiriladi. Dashboard passenger wallet balansini kompaniya mablag‘i yoki to‘lov summasi deb atamaydi.

## Ma’lumot, vaqt va pul qoidalari

- Valyuta MVP’da faqat `UZS`; server narx va balansni hisoblaydi. JSON’da pul decimal satr sifatida qaytariladi.
- So‘m integer aniqlikda yuritiladi: fractional so‘m qabul qilinmaydi, yaxlitlash orqali jim o‘zgartirilmaydi. DB’da `NUMERIC(19,2)` va butun son qiymatini talab qiluvchi check ishlatiladi; Java’da `BigDecimal`.
- DB timestamp’lari `timestamptz` bo‘lib UTC instant saqlaydi. UI/statistika `Asia/Tashkent` bo‘yicha ko‘rsatadi; sana oralig‘i mahalliy yarim ochiq `[from, to)` chegarasini UTC’ga aylantirib hisoblanadi.
- Telefon/karta ma’lumotlari va maxfiy konfiguratsiya logga chiqarilmaydi. UI’da sezgir raqamlar maskalanadi.

## Qabul mezonlari

- Register user + 0 UZS wallet yaratadi; normallashtirilgan telefon unique, parol esa hash qilingan bo‘ladi.
- Yo‘lovchi o‘ziga tegishli bo‘lmagan wallet/card/transaction’ni ko‘ra olmaydi.
- Bloklangan karta bilan to‘lov rad etiladi; muvaffaqiyatsiz to‘lov balansni o‘zgartirmaydi.
- Top-up va transport payment server tasdiqlaydi, test rejimi aniq ko‘rsatiladi.
- Bir xil idempotency key ikkinchi debitga olib kelmaydi; balans va tranzaksiya bir atomar operatsiyada saqlanadi.
- UI API loading/success/error/empty/server-unavailable holatlarini ko‘rsatadi va soxta/demo balansni backend javobidek ko‘rsatmaydi.

## Bosqichlar

1. Talablar, arxitektura, DB/ER, API va xavfsizlik hujjatlari; HTML vizual auditi asl fayllar kelgach yakunlanadi.
2. Spring Boot, PostgreSQL/Flyway, auth, user, wallet bootstrap va sessiya xavfsizligi.
3. Wallet, transport card va test top-up oqimi hamda asosiy passenger UI.
4. Test terminal/tarif, idempotent test payment, tranzaksiya tarixi, demo ishga tushirish hujjatlari va yakuniy testlar.

Admin, haqiqiy integratsiya va production release keyingi alohida bosqichlar.