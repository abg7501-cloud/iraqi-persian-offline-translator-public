# گزارش آزمون و شواهد قابل ردیابی

آخرین بازبینی: 2026-12-16

## آخرین اجرای کامل

[GitHub Actions Run 49715151103](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/actions/runs/49715151103)  
Commit: `e8ed3c9bf92daa3311b77732183348b783d093b6`  
نتیجهٔ کلی: **success**

## نتایج Job ساخت

- بررسی manifest مدل: موفق؛ شش فایل با مجموع 658,182,611 بایت.
- بررسی سیاست آفلاین: موفق؛ بدون مجوز INTERNET و RECORD_AUDIO، بدون Speech Recognition و TTS محدود به صدای آفلاین.
- اعتبارسنجی مجموعهٔ دادهٔ ارزیابی: موفق؛ این تست‌ها کیفیت ترجمه را نمی‌سنجند.
- `gradle testDebugUnitTest assembleRelease bundleRelease`: موفق.
- چهار تست جدید `SpeechLocaleSupportTest` در Unit Tests اجرا شدند: اولویت locale دقیق، fallback همان زبان آفلاین، رد صدای آنلاین و رد زبان دیگر.
- بررسی APK با `apksigner verify --verbose --print-certs`: موفق.
- بررسی AAB با `jarsigner -verify`: موفق؛ شرط `jar verified.` برقرار شد.
- SHA256SUMS تولید و همراه APK منتشر شد.

## Android Instrumentation

Emulator API 35:

- تعداد تست‌ها: **۹**
- شکست: **۰**
- خطا: **۰**
- skipped: **۰**

این مجموعه رفتار Activity، Phrasebook، ترجمهٔ دوطرفه، تغییر جهت، نبود مجوز اینترنت/میکروفون و اجرای فنی مدل پین‌شده در هر دو جهت را پوشش می‌دهد. نتیجهٔ Emulator معادل آزمون گوشی فیزیکی نیست.

## انتخاب صدای TTS

چهار تست جدید selector موارد زیر را بررسی می‌کنند:

1. صدای آفلاین با locale منطقه‌ای دقیق، حتی اگر در فهرست بعد از صدای fallback آمده باشد، انتخاب شود.
2. در نبود صدای دقیق، فقط صدای آفلاین همان زبان انتخاب شود.
3. صدای دقیقِ نیازمند شبکه همراه صداهای آفلاین زبان‌های نامرتبط، باعث انتخاب هیچ صدایی نشود.
4. صدای fallback آفلاین همان زبان بر صدای دقیق اما آنلاین اولویت داشته باشد.

این تست‌ها منطق انتخاب را تأیید می‌کنند، نه شنیدن واقعی صدا. پخش واقعی Android TTS روی گوشی فیزیکی آزمایش نشده است.

## APK و SHA-256

- [دانلود APK](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/download/android-e8ed3c9bf92daa3311b77732183348b783d093b6/app-release.apk)
- [صفحهٔ Release](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/tag/android-e8ed3c9bf92daa3311b77732183348b783d093b6)
- [فایل SHA256SUMS](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/download/android-e8ed3c9bf92daa3311b77732183348b783d093b6/SHA256SUMS)
- اندازه: 190,034,406 بایت.
- SHA-256 APK (GitHub asset digest): `9e56e4d9fcb00f3b9f71df645f8096079cf814e30ba25ce63451685696d8dca2`.
- شناسهٔ بسته: `com.iraqipersian.translator.standalone`.
- Release با وضعیت Prerelease منتشر شده است.

## Jobهای skipped

در Run 49715151103، jobهای مستقل زیر skipped شدند:

- `nllb-android-smoke`
- `nllb-model-smoke`
- `model-smoke`
- `tokenizer-vectors`

این موارد را نباید تست موفق شمرد. اجرای فنی مدل در هر دو جهت در مجموعهٔ Android Instrumentation پوشش داده شده است.

## آزمون‌های خارج از CI که انجام نشده‌اند

1. نصب و اجرای APK روی گوشی فیزیکی.
2. پخش واقعی TTS و بررسی شنیداری صدای آفلاین.
3. آزمون حالت پرواز.
4. ارزیابی انسانی مستقل کیفیت معنا و طبیعی‌بودن عربی عراقی در هر دو جهت.
5. سنجش RAM، latency، cold start، باتری و پایداری روی چند دستگاه.

**نتیجه:** ساخت، امضا، Unit Tests، سیاست آفلاین و Instrumentation روی Emulator برای Commit فوق موفق بوده‌اند. این شواهد APK آزمایشی امضاشده را آمادهٔ نصب می‌کنند، اما به‌تنهایی کیفیت ترجمه یا آمادگی محصول برای انتشار پایدار عمومی را تأیید نمی‌کنند.
