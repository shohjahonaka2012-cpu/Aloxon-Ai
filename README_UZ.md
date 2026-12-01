# ALOXON ALWAYS AWAKE — Android boshlang'ich prototip

## Tanlangan ishlash tartibi
1. Ilovani telefon ochiq paytda ishga tushirasiz.
2. `START LISTENING` tugmasini bosib, mikrofon va bildirishnoma ruxsatini berasiz.
3. Ekranni qulflashingiz mumkin; xizmat doimiy bildirishnoma bilan faol turadi.
4. Ikki chapak aniqlansa, ilova inglizcha nutqni qisqa muddat tinglaydi.
5. `Hello, Aloxon` / `Hi, Aloxon` / `Hey, Aloxon` aniqlansa, inglizcha TTS: “Yes, sir. Aloxon is listening.” deydi.

## Muhim cheklovlar
- Bu birinchi prototip: ikki chapak + wake phrase tekshiruvi. Hozircha to'liq suhbat/AI javoblari yoki doimiy “always-on” nutq modeli yo'q.
- Nutqni tanish Android qurilmadagi Speech Recognition provayderiga bog'liq; internet talab qilishi mumkin va hamma qurilmada bir xil ishlamaydi.
- Android versiyasi, Redmi/Xiaomi batareya optimizatsiyasi va ishlab chiqaruvchi cheklovlari fon xizmatini to'xtatishi mumkin. 100% uzluksiz ishlashga kafolat yo'q.
- Ilova mikrofonni ishlatayotganda Android doimiy bildirishnoma ko'rsatadi. Bu maxfiylik uchun ataylab shunday.
- Android lock screen xavfsizligini chetlab o'tmaydi. Xabarlar, hisoblar yoki shaxsiy ma'lumotlar uchun telefonni ochish kerak.
- Chapak detektori oddiy amplituda threshold prototipi; xona shovqini yoki boshqa keskin tovushlarda noto'g'ri ishga tushishi mumkin. Keyingi bosqichda kalibrlash va shovqin filtri qo'shiladi.

## Build qilish
Android Studio'da loyiha papkasini oching, Gradle sync qiling va telefon yoki emulatorga o'rnating.
APK: Build > Build Bundle(s) / APK(s) > Build APK(s).

## Telefon orqali build
GitHub'ga loyiha fayllarini yuklab, GitHub Actions orqali APK build workflow qo'shish mumkin. Bu ZIP hozir Android Studio loyihasining manba kodidir, tayyor APK emas.
