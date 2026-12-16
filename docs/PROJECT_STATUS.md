# وضعیت پروژه و دروازهٔ انتشار

آخرین بازبینی: 2026-12-16  
مخزن: `abg7501-cloud/iraqi-persian-offline-translator-public`

## وضعیت فعلی

**نسخهٔ فعلی یک Release Candidate امضاشده است؛ هنوز انتشار پایدارِ تأییدشده برای استفادهٔ عمومی نیست.** آخرین Commit با موفقیت ساخته شده، سیاست آفلاین را گذرانده و ۹ تست Instrumentation روی Emulator API 35 را با موفقیت اجرا کرده است. Release در GitHub منتشر شده، اما برچسب آن هنوز Prerelease است.

- PR شمارهٔ ۶ (انتخاب صدای آفلاین TTS) با Commit `e8ed3c9bf92daa3311b77732183348b783d093b6` در main ادغام شد.
- PR شمارهٔ ۷ (فعال‌سازی اعتبارسنجی Pull Request) قبلاً ادغام شده است.
- مخزن عمومی همچنان Public است.
- شناسهٔ بسته: `com.iraqipersian.translator.standalone`.
- نسخه: `0.1.0`، `versionCode=1`، `minSdk=24`.

## شواهد آخرین CI

[Run 49715151103](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/actions/runs/49715151103):

| بررسی | نتیجه |
|---|---|
| اعتبارسنجی manifest مدل | موفق |
| بررسی سیاست آفلاین | موفق |
| اعتبارسنجی مجموعهٔ دادهٔ ارزیابی | موفق |
| Unit Tests و ساخت Release/AAB | موفق |
| بررسی امضای APK با apksigner | موفق |
| بررسی امضای AAB با jarsigner | موفق |
| Android Instrumentation روی Emulator API 35 | ۹ موفق، صفر شکست/خطا/skipped |
| انتشار APK و SHA256SUMS | موفق |

Jobهای مستقل `nllb-android-smoke`, `nllb-model-smoke`, `model-smoke` و `tokenizer-vectors` در این اجرا skipped بودند.

## APK

- [دانلود APK](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/download/android-e8ed3c9bf92daa3311b77732183348b783d093b6/app-release.apk)
- [صفحهٔ Release](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/tag/android-e8ed3c9bf92daa3311b77732183348b783d093b6)
- [SHA256SUMS](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/download/android-e8ed3c9bf92daa3311b77732183348b783d093b6/SHA256SUMS)
- اندازه: 190,034,406 بایت.
- SHA-256 APK: `9e56e4d9fcb00f3b9f71df645f8096079cf814e30ba25ce63451685696d8dca2`.

## TTS آفلاین

تابع selector صدای دقیق locale را در میان صداهای آفلاین ترجیح می‌دهد؛ در نبود آن فقط صدای آفلاین همان زبان را انتخاب می‌کند. صدای نیازمند شبکه و صدای زبان دیگر رد می‌شود. چهار تست واحد جدید این رفتارها را پوشش می‌دهند و در Run 49715151103 موفق شدند. خود Android TextToSpeech در کد صدای انتخاب‌شده را تنظیم و پخش را درخواست می‌کند؛ پخش واقعی و کیفیت تلفظ روی گوشی فیزیکی هنوز آزمایش نشده است.

## سیاست آفلاین

- Manifest مجوزهای `INTERNET` و `RECORD_AUDIO` را حذف می‌کند.
- Speech Recognition در برنامه استفاده نمی‌شود.
- برنامه مدل یا بستهٔ صدا را خودکار دانلود نمی‌کند.
- CI سیاست آفلاین و Instrumentation مربوط به نبود مجوز اینترنت/میکروفون را تأیید کردند.

## مدل و کیفیت

مدل NLLB-200 distilled 600M از revision پین‌شده استفاده می‌کند و شش فایل آن 658,182,611 بایت هستند. مجوز اعلام‌شده `CC-BY-NC-4.0` است؛ استفادهٔ تجاری مجاز نیست و انتساب منبع لازم است. اجرای مدل در Emulator در هر دو جهت، کیفیت ترجمه را اثبات نمی‌کند؛ کیفیت آزاد فارسی ↔ عراقی هنوز ارزیابی انسانی مستقل ندارد.

## موارد باز پیش از انتشار پایدار

1. نصب و اجرای APK روی گوشی فیزیکی.
2. آزمایش واقعی TTS با صدای آفلاین روی گوشی.
3. آزمون حالت پرواز با Phrasebook و مدل واردشده.
4. ارزیابی انسانی مستقل ترجمه در هر دو جهت و گونه‌های مختلف عراقی.
5. سنجش حافظه، سرعت، باتری و پایداری روی چند دستگاه.

**نتیجه:** از نظر ساخت، امضا، Unit Tests، سیاست آفلاین و شبیه‌ساز، Commit موفق است و APK برای نصب آزمایشی آماده است. به‌دلیل آزمون‌های واقعی و ارزیابی انسانی انجام‌نشده، آن را محصول پایدارِ کیفیت‌تأییدشده نمی‌نامیم.
