# گزارش آزمون و شواهد قابل ردیابی

آخرین بازبینی: 2026-12-16

## انتشار امضاشده

[GitHub Actions Run 49795419501](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/actions/runs/49795419501) روی commit `8f43e0c40511f1605228603cee9c65c9943a6dff` موفق شد.

- مدل Whisper دانلود و SHA-256 آن بررسی شد.
- بررسی manifest و سیاست آفلاین موفق شد.
- تست‌های واحد و ساخت Release موفق شدند.
- APK با `apksigner verify --verbose --print-certs` تأیید شد.
- AAB با `jarsigner -verify` تأیید شد.
- SHA256SUMS تولید شد.
- APK و SHA256SUMS در GitHub Release منتشر شدند.
- در اجرای push، jobهای Android instrumentation و NLLB smoke به‌دلیل شرط‌های workflow skipped بودند؛ آن‌ها را نباید در این اجرا تست موفق شمرد.

## Android Instrumentation

[Run 49794298645](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/actions/runs/49794298645)، مربوط به PR #11 و همان کد نهایی میکروفون:

- Emulator: API 35.
- تعداد تست‌ها: **۱۱**.
- شکست: **۰**.
- خطا: **۰**.
- skipped: **۰**.

پوشش مرتبط با گفتار:
- بارگذاری مدل Whisper از طریق JNI.
- شروع AudioRecord واقعی روی Emulator.
- توقف ضبط و بازگشت کنترلر به حالت idle.
- تست ضبط عمداً پیش از حداقل زمان لازم برای inference متوقف می‌شود؛ بنابراین خروجی transcript صدای انسان را نمی‌سنجد.

سایر تست‌ها رفتارهای برنامه، Phrasebook و ترجمهٔ آفلاین موجود را پوشش می‌دهند. Emulator جایگزین گوشی واقعی نیست.

## آنچه هنوز آزمایش نشده

1. گفتار واقعی فارسی به متن.
2. گفتار واقعی عربی محاوره‌ای عراقی به متن.
3. دقت تشخیص، نرخ خطا و کیفیت خروجی در محیط‌های پر سروصدا.
4. نصب و کارکرد روی گوشی فیزیکی.
5. پخش واقعی TTS روی گوشی.
6. حالت پرواز و عملکرد کامل بدون اتصال شبکه.
7. ارزیابی انسانی کیفیت ترجمهٔ آزاد.

## نتیجه

ساخت، امضا، بررسی سیاست آفلاین، تست‌های واحد و ۱۱ تست Android Instrumentation موفق‌اند. این شواهد، ساخت APK امضاشده و آزمون چرخهٔ ضبط را تأیید می‌کنند؛ اما صحت رونویسی گفتار واقعی یا کیفیت لهجهٔ عراقی را ثابت نمی‌کنند.

## دارایی‌های Release

- [دانلود APK](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/download/android-8f43e0c40511f1605228603cee9c65c9943a6dff/app-release.apk)
- [صفحهٔ Release](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/tag/android-8f43e0c40511f1605228603cee9c65c9943a6dff)
- [SHA256SUMS](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/download/android-8f43e0c40511f1605228603cee9c65c9943a6dff/SHA256SUMS)
- وضعیت انتشار: **Prerelease**.
