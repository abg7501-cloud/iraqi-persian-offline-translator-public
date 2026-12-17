# گزارش آزمون و شواهد قابل ردیابی

آخرین بازبینی: 2026-12-17

## انتشار امضاشده روی main

[GitHub Actions Run 50046340292](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/actions/runs/50046340292) روی commit `f1539e20021d2c0f6fe4dd28decadae90645ff75` موفق شد.

- مدل Whisper و manifest مدل NLLB بررسی شدند.
- سیاست آفلاین و دادهٔ محلی بررسی شد.
- Unit Tests و `assembleRelease bundleRelease` موفق شدند.
- کلید امضا در runner آماده شد و وجود alias پیکربندی‌شده تأیید شد؛ مقدار حساس در گزارش منتشر نشد.
- `apksigner verify` برای APK و `jarsigner -verify` برای AAB موفق شدند.
- بررسی مجوز APK نهایی: `RECORD_AUDIO` موجود؛ `INTERNET` غایب.
- بررسی ABI APK نهایی: فقط `arm64-v8a`.
- APK: 120,915,755 بایت؛ SHA-256: `9fd7eee1e630a524517698695963248ded3f615b9c72830a31744db2c06d97cc`.

## Android Instrumentation روی PR #20

[Run 50044721538](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/actions/runs/50044721538) روی Emulator API 35:

- تعداد تست‌ها: **۱۲**؛ شکست: **۰**؛ خطا: **۰**؛ skipped: **۰**.
- بارگذاری مدل Whisper از JNI.
- رونویسی نمونهٔ صوتی مصنوعی فارسی و عربی با Whisper؛ خروجی غیرخالی در هر دو زبان بررسی شد.
- چرخهٔ ضبط محلی میکروفون با AudioRecord.
- بارگذاری NLLB پین‌شده و اجرای inference در هر دو جهت.
- Phrasebook، ترجمهٔ دوطرفه و رفتار Activity بررسی شد.

نمونه‌های صوتی با eSpeak تولید شده‌اند؛ این تست، رونویسی گفتار واقعی انسان، صحت کلمه‌به‌کلمه یا کیفیت لهجهٔ عراقی را تأیید نمی‌کند.

## آفلاین و حریم خصوصی

- بررسی سیاست منبع: مجوز اینترنت حذف شده، مجوز میکروفون صریح است و Whisper محلی اجرا می‌شود.
- بررسی APK نهایی با aapt تأیید کرد `INTERNET` در بسته وجود ندارد و `RECORD_AUDIO` وجود دارد.
- صدای خام برای سرور ارسال نمی‌شود؛ فایل ضبط پایدار ذخیره نمی‌شود.

## مواردی که فقط روی گوشی واقعی قابل تأییدند

1. رونویسی گفتار واقعی فارسی و عربی عراقی.
2. پخش واقعی TTS با voice آفلاین مقصد.
3. رفتار کامل در حالت پرواز.
4. نصب و استفاده روی چند گوشی و اندازه‌گیری RAM، سرعت و باتری.
5. ارزیابی انسانی دقت لهجه و کیفیت ترجمه.

## دارایی‌های انتشار

- [دانلود APK امضاشدهٔ 0.3.0](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/download/android-f1539e20021d2c0f6fe4dd28decadae90645ff75/app-release.apk)
- [صفحهٔ Release](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/tag/android-f1539e20021d2c0f6fe4dd28decadae90645ff75)
- [SHA256SUMS](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/download/android-f1539e20021d2c0f6fe4dd28decadae90645ff75/SHA256SUMS)
- وضعیت: **Prerelease / Release Candidate**.