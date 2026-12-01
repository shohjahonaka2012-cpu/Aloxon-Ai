# ALOXON AI — Android

Bu loyiha Android uchun boshlang‘ich Aloxon ilovasi.

## Imkoniyatlar
- O‘zbekcha matnli chat (server endpoint bilan)
- Ovoz orqali xabar yuborish
- Fonda mikrofon xizmatini yoqish/o‘chirish
- “Aloxon” so‘zi eshitilganda ovozli tasdiq

## Muhim eslatma
1. Ilova chat javoblarini `https://jarvis-ultra1.onrender.com/api/chat` manziliga yuboradi.
2. Agar sizning backend manzilingiz boshqa bo‘lsa, `MainActivity.kt` ichidagi `apiUrl` qiymatini o‘zgartiring.
3. Backend javobi JSON ichida `reply`, `response` yoki `message` maydonlaridan birini qaytarishi kerak.
4. Fon rejimida ovoz tanish Android/Google nutqni aniqlash xizmatiga bog‘liq, internet talab qilishi va batareyani tezroq sarflashi mumkin. Telefon sozlamalarida ilova uchun mikrofon ruxsati va batareya cheklovlarini tekshiring.
5. Android xavfsizlik qoidalari sababli mikrofon xizmatini ilova ochiq turgan paytda tugma orqali boshlang. Ekran qulflangan paytda har doim uzluksiz ishlashi barcha qurilmalarda kafolatlanmaydi.

## GitHub Actions orqali APK
Repositoryga fayllarni joylang. Actions avtomatik ishga tushadi. `Actions` → `Build Aloxon APK` → eng oxirgi run → `Artifacts` bo‘limidan `Aloxon-debug-APK` ni yuklab oling.

Bu debug APK. Play Store uchun alohida release signing kerak.
