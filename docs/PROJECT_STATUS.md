# وضعیت پروژه و دروازهٔ انتشار

آخرین بازبینی: 2026-12-16  
مخزن: `abg7501-cloud/iraqi-persian-offline-translator-public`

## وضعیت فعلی

**نسخهٔ موجود یک Release Candidate امضاشده و قابل نصب آزمایشی است؛ انتشار پایدارِ کیفیت‌تأییدشده نیست.** قابلیت تشخیص گفتار آفلاین با Whisper در main ادغام شده است. انتشار نهایی فعلی در GitHub به‌صورت Prerelease ثبت شده است.

- PR #9: افزودن Whisper و ورود گفتار آفلاین؛ ادغام‌شده.
- PR #11: آزمون چرخهٔ ضبط میکروفون روی Emulator؛ ادغام‌شده.
- PR #10: تغییرات اولیهٔ چرخهٔ ضبط با PR #11 و تغییرات بعدی جایگزین شد؛ PR قدیمی بسته شد.
- مخزن عمومی همچنان Public است؛ مخزن خصوصی دست‌نخورده باقی مانده است.
- شناسهٔ بسته: `com.iraqipersian.translator.standalone`.
- نسخه: `0.2.0`، `versionCode=1`، `minSdk=24`.

## آخرین انتشار امضاشده

[Run 49828436031](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/actions/runs/49828436031)، روی commit ادغام‌شدهٔ `4df21ff30720c719ac528b41456005e4682f0d57` موفق شد.

- مدل Whisper از نظر SHA-256 بررسی شد.
- بررسی manifest و سیاست آفلاین موفق شد.
- Unit Tests و ساخت APK/AAB امضاشده موفق شدند.
- امضای APK با apksigner و امضای AAB با jarsigner تأیید شد.
- فایل SHA256SUMS تولید و همراه APK منتشر شد.
- انتشار GitHub با وضعیت **Prerelease** منتشر شد.

لینک‌ها:
- [دانلود APK](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/download/android-4df21ff30720c719ac528b41456005e4682f0d57/app-release.apk)
- [صفحهٔ Release](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/tag/android-4df21ff30720c719ac528b41456005e4682f0d57)
- [SHA256SUMS](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/download/android-4df21ff30720c719ac528b41456005e4682f0d57/SHA256SUMS)

## تشخیص گفتار آفلاین

- موتور: whisper.cpp با مدل چندزبانهٔ tiny بسته‌بندی‌شده در APK.
- ورودی فارسی با کد زبان `fa` و ورودی عربی با کد عمومی `ar` پردازش می‌شود.
- ضبط mono با نرخ 16 kHz و سقف ۲۰ ثانیه انجام می‌شود.
- صدای خام در حافظه می‌ماند و برای سرور ارسال یا به‌صورت فایل ضبط پایدار ذخیره نمی‌شود.
- مجوز `RECORD_AUDIO` برای قابلیت میکروفون درخواست می‌شود؛ مجوز `INTERNET` در Manifest حذف شده است.
- تست Emulator بارگذاری مدل از طریق JNI و چرخهٔ شروع/توقف AudioRecord را بررسی کرده است.
- **تبدیل صدای واقعی انسان به متن در فارسی و عربی عراقی هنوز در آزمون سرتاسری تأیید نشده است.**
- مدل، مدل اختصاصی عراقی نیست؛ دقت گفتار محاوره‌ای عراقی تضمین نشده است.

## شواهد تست

[Run 49828395153](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/actions/runs/49828395153) برای PR #12:
- ۱۱ تست Android Instrumentation روی Emulator API 35.
- صفر شکست، صفر خطا و صفر تست ردشده.
- تست چرخهٔ میکروفون، شروع واقعی AudioRecord، توقف و بازگشت به حالت idle را پوشش می‌دهد.
- تست جداگانه بارگذاری مدل Whisper از طریق JNI را پوشش می‌دهد.
- این مجموعه، رونویسی گفتار انسان یا کیفیت تشخیص لهجه را تأیید نمی‌کند.

[Run 49828436031](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/actions/runs/49828436031) انتشار main را ساخت و امضا کرد؛ در اجرای push، jobهای instrumentation و smoke به‌صورت شرطی skipped شدند. بنابراین تست ۱۱تایی بالا متعلق به اجرای PR است، نه اجرای push.

## موارد تأییدنشده و دروازهٔ انتشار پایدار

1. رونویسی نمونهٔ صدای واقعی فارسی و عربی عراقی.
2. نصب و استفاده روی گوشی فیزیکی.
3. پخش واقعی TTS آفلاین روی گوشی.
4. آزمون حالت پرواز روی دستگاه.
5. ارزیابی انسانی کیفیت ترجمهٔ NLLB و طبیعی‌بودن لهجهٔ عراقی.
6. سنجش حافظه، سرعت، باتری و پایداری روی چند دستگاه.

**نتیجه:** APK کامل Release ساخته، امضا و منتشر شده و تست‌های CI ثبت‌شده موفق‌اند. به‌علت نبود آزمون گفتار واقعی و آزمون گوشی فیزیکی، این انتشار را Release Candidate می‌نامیم، نه محصول پایدارِ کیفیت‌تأییدشده.


## بهینه‌سازی عملکرد و اندازه

- Release با ABI محدود به `arm64-v8a` ساخته می‌شود؛ Debug برای Emulator، `x86_64` را نگه می‌دارد.
- کتابخانهٔ C++ runtime فقط برای ABIهای استفاده‌شده کپی می‌شود.
- Whisper تعداد thread را بر اساس تعداد هسته‌های CPU و با سقف ۴ انتخاب می‌کند.
- CI محتوای ABI APK انتشار را بررسی می‌کند؛ اندازهٔ نهایی فقط پس از build جدید قابل گزارش است.
- دستگاه‌های ۳۲بیتی با APK انتشار 0.2.0 سازگار نیستند.
