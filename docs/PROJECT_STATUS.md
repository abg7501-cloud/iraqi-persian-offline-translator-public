# وضعیت پروژه و دروازهٔ انتشار

آخرین بازبینی: 2026-12-17
مخزن: `abg7501-cloud/iraqi-persian-offline-translator-public`

## وضعیت فعلی

**نسخهٔ 0.3.0 در main ادغام شده، CI آن موفق شده و APK کامل Release امضاشده منتشر شده است.** وضعیت GitHub Release همچنان Prerelease / Release Candidate است، زیرا آزمون گفتار واقعی و TTS روی گوشی فیزیکی انجام نشده است.

- PR #14 بهینه‌سازی ARM64 را وارد کرد؛ ایراد بسته‌بندی x86_64 در PRهای #15 و #16 رفع شد.
- PR #17 تجربهٔ ضبط میکروفون را شفاف‌تر کرد.
- PR #18 تست رونویسی آفلاین Whisper با نمونهٔ صوتی مصنوعی فارسی و عربی را افزود.
- PR #20 جریان گفتار به متن، ترجمهٔ خودکار و درخواست پخش خودکار TTS آفلاین را اضافه کرد و ادغام شد.
- PR #19 قدیمی به‌عنوان شاخهٔ تکراری بسته شد؛ PR #20 شاخهٔ مرجع است.
- مخزن عمومی Public باقی مانده است؛ مخزن خصوصی و کلیدهای امضا تغییر داده نشده‌اند.

## نسخه و فایل انتشار

- نسخه: `0.3.0`، `versionCode=3`، `minSdk=24`.
- شناسهٔ بسته: `com.iraqipersian.translator.standalone`.
- معماری انتشار: فقط `arm64-v8a`؛ اندازهٔ APK: 120,915,755 بایت.
- SHA-256 APK: `9fd7eee1e630a524517698695963248ded3f615b9c72830a31744db2c06d97cc`.
- [دانلود APK](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/download/android-f1539e20021d2c0f6fe4dd28decadae90645ff75/app-release.apk)
- [صفحهٔ Release](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/tag/android-f1539e20021d2c0f6fe4dd28decadae90645ff75)
- [SHA256SUMS](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/download/android-f1539e20021d2c0f6fe4dd28decadae90645ff75/SHA256SUMS)

## شواهد ساخت و امنیت

[Run 50046340292](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/actions/runs/50046340292) روی commit `f1539e20021d2c0f6fe4dd28decadae90645ff75` موفق شد:

- SHA-256 مدل Whisper و سازگاری manifest مدل NLLB بررسی شدند.
- سیاست آفلاین و دادهٔ محلی بررسی شد.
- Unit Tests و `assembleRelease bundleRelease` موفق شدند.
- CI کلید امضا را بدون افشای مقادیر حساس آماده کرد و وجود alias پیکربندی‌شده را تأیید کرد.
- `apksigner verify` برای APK و `jarsigner -verify` برای AAB موفق شدند.
- بررسی APK نهایی: `RECORD_AUDIO` موجود و `INTERNET` غایب.
- بررسی ABI: فقط `arm64-v8a` در APK انتشار.
- SHA-256 فایل APK در metadata انتشار نیز ثبت شده است.

## تست‌های Android

[Run 50044721538 — PR #20](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/actions/runs/50044721538):

- ۱۲ تست Android Instrumentation روی Emulator API 35؛ شکست ۰، خطا ۰، skipped ۰.
- بارگذاری Whisper از JNI و رونویسی نمونهٔ صوتی مصنوعی فارسی و عربی با بررسی خروجی غیرخالی.
- شروع و توقف محلی AudioRecord.
- بارگذاری بستهٔ NLLB پین‌شده و اجرای inference در هر دو جهت.
- Phrasebook، ترجمهٔ دوطرفه و رفتار Activity.

این تست‌ها کیفیت گفتار انسان یا لهجهٔ عراقی را نمی‌سنجند. تست‌های Emulator متعلق به اجرای PR هستند؛ اجرای push روی main ساخت و امضا را تأیید کرد و jobهای instrumentation در آن skipped بودند.

## جریان گفتار و ترجمه

- کاربر ضبط را با میکروفون آغاز و با لمس دوبارهٔ همان میکروفون متوقف می‌کند؛ سقف ضبط ۲۰ ثانیه است.
- Whisper گفتار را به‌صورت محلی به متن تبدیل می‌کند.
- پس از transcript موفق، ترجمه به‌صورت خودکار اجرا می‌شود.
- پس از ترجمهٔ معتبر، برنامه پخش متن مقصد را با voice آفلاین سازگار Android درخواست می‌کند.
- در نبود voice آفلاین، برنامه به voice آنلاین fallback نمی‌کند.
- این جریان در کد ادغام شده است؛ پخش واقعی TTS و دقت صدای انسان روی گوشی فیزیکی هنوز تأیید نشده‌اند.

## مدل‌ها و مجوزها

- Whisper tiny چندزبانه داخل APK است؛ SHA-256: `be07e048e1e599ad46341c8d2a135645097a538221678b7acdd1b1919c6e1b21`؛ مجوز MIT.
- NLLB شش فایل مجموعاً 658,182,611 بایت دارد و داخل APK نیست؛ باید دستی وارد شود.
- مجوز NLLB برابر `CC-BY-NC-4.0` است؛ استفادهٔ تجاری مجاز نیست و انتساب منبع لازم است.

## موارد تأییدنشده

1. رونویسی صدای واقعی انسان روی گوشی فیزیکی.
2. دقت لهجهٔ عراقی و نرخ خطای کلمات.
3. پخش واقعی TTS روی گوشی و موجودبودن voiceهای `ar-IQ` و `fa-IR`.
4. آزمون حالت پرواز روی گوشی فیزیکی.
5. ارزیابی انسانی کیفیت NLLB و طبیعی‌بودن ترجمه.
6. سنجش RAM، سرعت، باتری و پایداری روی چند مدل گوشی.

**نتیجه:** APK کامل Release ساخته، امضا و منتشر شده و تست‌های CI ثبت‌شده موفق‌اند. به‌علت نبود ارزیابی انسانی و آزمون گوشی فیزیکی، وضعیت Release را Prerelease نگه می‌داریم.