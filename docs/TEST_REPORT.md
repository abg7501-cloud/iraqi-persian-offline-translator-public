# گزارش آزمون و شواهد قابل ردیابی

آخرین بازبینی: 2026-12-16

## انتشار امضاشده روی main

[GitHub Actions Run 49828436031](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/actions/runs/49828436031) روی commit `4df21ff30720c719ac528b41456005e4682f0d57` موفق شد.

- چهار Secret امضای Release در CI موجود بودند؛ مقدار هیچ Secretی در log نمایش داده نشد.
- مدل Whisper دانلود و SHA-256 آن بررسی شد.
- بررسی manifest مدل، سیاست آفلاین و اعتبارسنجی dataset موفق شد.
- Unit Tests و `assembleRelease bundleRelease` موفق شدند.
- امضای APK با `apksigner` و AAB با `jarsigner` تأیید شد.
- `SHA256SUMS` تولید و همراه APK منتشر شد.
- jobهای Android Instrumentation و NLLB smoke در اجرای push به‌دلیل شرط workflow skipped بودند؛ آن‌ها را نباید تست موفق همان اجرای push شمرد.

## Android Instrumentation روی PR #13

[Run 49828395153](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/actions/runs/49828395153) روی Emulator API 35:

- تعداد تست‌ها: **۱۱**.
- شکست: **۰**؛ خطا: **۰**؛ skipped: **۰**.
- مسیر واقعی Activity، Phrasebook و ترجمهٔ دوطرفهٔ بازبینی‌شده بررسی شد.
- بستهٔ پین‌شدهٔ NLLB روی Emulator بارگذاری شد و inference در هر دو جهت اجرا شد؛ تست فقط خروجی غیرخالی را بررسی می‌کند و کیفیت ترجمه را نمی‌سنجد.
- مدل Whisper از طریق JNI بارگذاری شد.
- AudioRecord روی Emulator شروع و متوقف شد و کنترلر به حالت idle برگشت.
- تست میکروفون پیش از حداقل زمان لازم برای inference متوقف می‌شود؛ بنابراین خروجی transcript صدای انسان را بررسی نمی‌کند.

## گفتار واقعی و کیفیت

هنوز آزمون سرتاسری با نمونهٔ صدای واقعی فارسی و عربی محاوره‌ای عراقی، نرخ خطای کلمات یا ارزیابی انسانی انجام نشده است. Whisper از کد عمومی عربی `ar` استفاده می‌کند و مدل اختصاصی لهجهٔ عراقی نیست.

## مواردی که فقط روی گوشی واقعی قابل تأییدند

1. نصب و استفاده روی گوشی فیزیکی.
2. رونویسی گفتار واقعی فارسی و عربی عراقی.
3. پخش واقعی TTS با voice آفلاین دستگاه.
4. عملکرد کامل در حالت پرواز.
5. سنجش RAM، سرعت، باتری و پایداری روی چند دستگاه.

## دارایی‌های انتشار

- [دانلود APK امضاشده](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/download/android-4df21ff30720c719ac528b41456005e4682f0d57/app-release.apk)
- [صفحهٔ Release](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/tag/android-4df21ff30720c719ac528b41456005e4682f0d57)
- [SHA256SUMS](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/download/android-4df21ff30720c719ac528b41456005e4682f0d57/SHA256SUMS)
- وضعیت: **Prerelease / Release Candidate**.
