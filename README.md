# مترجم آفلاین فارسی ↔ عربی عراقی

> **آخرین وضعیت — 2026-12-16:** Commit `e8ed3c9bf92daa3311b77732183348b783d093b6` در [Run 49715151103](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/actions/runs/49715151103) با موفقیت ساخته و آزمایش شد. Unit Tests، بررسی سیاست آفلاین، ساخت Release امضاشده و ۹ تست Android Instrumentation روی Emulator API 35 موفق شدند. APK جدید منتشر شده، اما Release هنوز **Prerelease** است؛ آزمون گوشی واقعی، پخش واقعی TTS و ارزیابی انسانی کیفیت ترجمه هنوز انجام نشده‌اند.

## دانلود APK امضاشده

- [دانلود مستقیم APK](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/download/android-e8ed3c9bf92daa3311b77732183348b783d093b6/app-release.apk)
- [صفحهٔ Release](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/tag/android-e8ed3c9bf92daa3311b77732183348b783d093b6)
- [SHA256SUMS](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/download/android-e8ed3c9bf92daa3311b77732183348b783d093b6/SHA256SUMS)
- حجم: 190,034,406 بایت
- SHA-256 APK: `9e56e4d9fcb00f3b9f71df645f8096079cf814e30ba25ce63451685696d8dca2`
- شناسهٔ بسته: `com.iraqipersian.translator.standalone`
- نسخه: `0.1.0`، `versionCode=1`، حداقل Android API 24

امضای APK با `apksigner verify --verbose --print-certs` و امضای AAB با `jarsigner -verify` در CI بررسی و تأیید شده‌اند. SHA-256 بالا digest ثبت‌شده برای فایل APK در GitHub Release است.

## قابلیت‌ها

- ترجمهٔ دوطرفهٔ فارسی و عربی عراقی با جابه‌جایی جهت.
- واژه‌نامهٔ محلی برای عبارت‌های از پیش ثبت‌شده.
- مسیر آزمایشی NLLB-200 distilled 600M برای متن ناشناخته، پس از واردکردن دستی بسته.
- نگهداری تاریخچه و علاقه‌مندی‌ها روی دستگاه.
- پخش متن با Android Text-to-Speech فقط با صدای نصب‌شده و بدون نیاز به شبکه.
- انتخاب TTS: صدای دقیق منطقه‌ای در اولویت است؛ در نبود آن فقط صدای آفلاین همان زبان انتخاب می‌شود. صدای آنلاین و صدای زبان نامرتبط رد می‌شوند.

## حریم خصوصی و آفلاین بودن

- مجوزهای `INTERNET` و `RECORD_AUDIO` از Manifest حذف شده‌اند.
- Speech Recognition / گفتار به متن در برنامه وجود ندارد.
- برنامه سرویس ترجمهٔ ابری، دانلود خودکار مدل یا دانلود خودکار بستهٔ صوتی ندارد.
- بررسی سیاست آفلاین CI و تست Instrumentation مربوط به نبود مجوز اینترنت/میکروفون موفق شدند.
- TTS به موتور و voiceهای نصب‌شده در Android وابسته است؛ پخش واقعی روی گوشی فیزیکی هنوز آزمایش نشده است.

## مدل NLLB

- منبع: [boat1603/nllb-200-distilled-600M-mobile](https://huggingface.co/boat1603/nllb-200-distilled-600M-mobile)
- Revision: `194ce94e41ac1403a2ad4e45c1cf6463e44af69c`
- زبان‌ها: `acm_Arab` و `pes_Arab`
- شش فایل لازم، مجموعاً 658,182,611 بایت؛ مدل داخل APK نیست و باید دستی وارد شود.
- مجوز اعلام‌شده: `CC-BY-NC-4.0`؛ استفادهٔ تجاری مجاز نیست و انتساب منبع لازم است.

اجرای فنی مدل در Emulator در هر دو جهت ثبت شده، اما کیفیت معنا و طبیعی‌بودن لهجهٔ عراقی با ارزیابی انسانی مستقل تأیید نشده است.

## نتایج Run 49715151103

- Unit Tests و `testDebugUnitTest assembleRelease bundleRelease`: موفق.
- چهار تست جدید انتخاب صدای TTS: موفق؛ اولویت locale دقیق، fallback آفلاین همان زبان، رد صدای آنلاین و رد زبان نامرتبط.
- بررسی manifest مدل و سیاست آفلاین: موفق.
- Android Instrumentation روی Emulator API 35: ۹ تست، صفر شکست، صفر خطا و صفر skipped.
- امضای APK/AAB و انتشار GitHub: موفق.
- jobهای مستقل `nllb-android-smoke`, `nllb-model-smoke`, `model-smoke` و `tokenizer-vectors` در این اجرا skipped شدند.

## نصب

1. APK را از لینک بالا دریافت و نصب کنید؛ شناسهٔ بسته مستقل است و می‌تواند کنار نسخهٔ قدیمی نصب شود.
2. Phrasebook بدون مدل قابل استفاده است.
3. برای متن ناشناخته، بستهٔ NLLB را جداگانه تهیه و دستی وارد کنید.
4. برای پخش گفتار، صدای آفلاین سازگار باید از قبل در Android نصب باشد.

## محدودیت‌ها

- کیفیت ترجمهٔ آزاد NLLB و طبیعی‌بودن گویش عراقی هنوز تأیید انسانی نشده است.
- نصب APK روی گوشی فیزیکی، پخش واقعی TTS و آزمون حالت پرواز انجام نشده‌اند.
- اندازه‌گیری کارایی روی چند گوشی انجام نشده است.
- وجود صدای آفلاین `ar-IQ` یا `fa-IR` روی همهٔ دستگاه‌ها تضمین نمی‌شود.

گزارش‌های دقیق: [وضعیت پروژه](docs/PROJECT_STATUS.md)، [گزارش آزمون](docs/TEST_REPORT.md)، [محدودیت‌ها](docs/KNOWN_LIMITATIONS.md).
