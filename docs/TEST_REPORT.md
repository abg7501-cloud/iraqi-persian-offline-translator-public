# گزارش آزمون و شواهد قابل ردیابی

آخرین بازبینی: 2026-12-13

این گزارش نتایج تاریخی را از وضعیت فعلی جدا می‌کند. نتیجهٔ موفق یک commit قدیمی، موفقیت commit جاری را ثابت نمی‌کند.

## وضعیت فعلی در یک نگاه

| بخش | وضعیت | شاهد/توضیح |
|---|---|---|
| Unit tests | موفق روی commit آزمایش‌شده | Run 49139047452 |
| Android Instrumentation | 4 تست موفق روی Emulator API 35 | Run 49139047452، commit 3361bde... |
| NLLB Android inference | اجرای فنی در هر دو جهت ثبت شده | Run 49098601056؛ معیار کیفیت نیست |
| کیفیت ترجمهٔ عراقی | تأیید نشده | نمونه‌های خام خطای معنا/گویش نشان داده‌اند |
| تست UI end-to-end | چهار تست به مخزن اضافه شد؛ اجرا نشده | `MainActivityTranslationFlowTest.kt`؛ منتظر CI روی commit جاری |
| گوشی فیزیکی و حالت پرواز | انجام‌نشده | شواهدی در مخزن ثبت نشده |
| CI روی آخرین commit | شکست پیش از stepها | Run 49150051651؛ علت نامشخص |

## Run موفق build و instrumentation

[Run 49139047452](https://github.com/abg7501-cloud/iraqi-persian-offline-translator/actions/runs/49139047452) برای commit `3361bdeafae0ba02b0a6126341c6ca2dc3b5cae8`:
- `testDebugUnitTest` موفق شد.
- چهار تست Instrumentation روی Emulator API 35 اجرا شدند؛ چهار تست تکمیل‌شده، صفر skipped، صفر failed و صفر errors.
- APK و AAB ساخته شدند.
- امضای APK با apksigner و AAB با jarsigner بررسی شد.
- APK آزمایشی و SHA256SUMS در Release قرار گرفتند.

## اجرای واقعی NLLB

[Run 49098601056](https://github.com/abg7501-cloud/iraqi-persian-offline-translator/actions/runs/49098601056) اجرای ONNX را روی Android Emulator در هر دو جهت نشان داد. این تست، اجرای فنی گراف را ثابت می‌کند، نه کیفیت خروجی.

نمونه‌های ثبت‌شده:
- عراقی `شلونك؟` → فارسی `چطوره ؟`
- عراقی `وين رايح؟` → فارسی `کجا میرم ؟`
- فارسی `حالت چطوره؟` → عربی `كيف حالك؟`

این خروجی‌ها برای مترجم طبیعی عراقی کافی نیستند؛ دو نمونهٔ اول از نظر معنا/طبیعی‌بودن مشکل دارند و نمونهٔ سوم عربی معیار است. وضعیت کیفیت بنابراین **NOT CERTIFIED** باقی می‌ماند.

## آخرین اجرای ناموفق

[Run 49151639198](https://github.com/abg7501-cloud/iraqi-persian-offline-translator/actions/runs/49151639198) برای commit `6d572b3e1e42c5c64ba9fe82c1b82b7dc0e9166e`:
- job `build` در اجرای اولیه و تلاش مجدد (attempt 2) پیش از تخصیص runner شکست خورد.
- هیچ step یا runner برای job ساخت ثبت نشده و log با `BlobNotFound` قابل دریافت نیست.
- job `android-instrumentation` در این run زمان‌بندی نشد؛ شرط Workflow نیازمند وجود `[run-android-instrumentation]` در پیام commit است و این نشانگر در پیام commit جاری وجود ندارد.
- علت ریشه‌ای شکست build از شواهد موجود قابل تعیین نیست؛ آن را نمی‌توان به‌طور مستند به کد برنامه یا سهمیه نسبت داد.

## APK قابل دریافت

APK آزمایشی متصل به commit موفق:
- [دانلود مستقیم](https://github.com/abg7501-cloud/iraqi-persian-offline-translator/releases/download/android-3361bdeafae0ba02b0a6126341c6ca2dc3b5cae8/app-release.apk)
- حجم: 190,034,394 بایت.
- SHA-256: `9ebdbc49ab7eef6db36eb8eae1d6c57cc939648d889fbd9d301451f50adb35aa`.
- مدل NLLB در APK وجود ندارد.
- Release آزمایشی است، نه انتشار نهایی.

## تست‌های UI تازه‌اضافه‌شده

چهار تست Instrumentation به فایل `app/src/androidTest/java/com/iraqipersian/translator/MainActivityTranslationFlowTest.kt` اضافه شده‌اند. آن‌ها مسیر Activity واقعی را برای ترجمهٔ دوطرفه، تغییر جهت، نمایش نتیجه و رفتار ورودی ناشناخته بررسی می‌کنند. این تست‌ها هنوز اجرا نشده‌اند و نباید به‌عنوان تست سبز شمرده شوند.

## آزمون‌های باقی‌مانده

1. تست UI end-to-end شامل متن ورودی، تغییر جهت، لمس ترجمه و assert نتیجه.
2. نصب و اجرای Release APK روی گوشی فیزیکی.
3. آزمون حالت پرواز با مدل واردشده و Phrasebook.
4. ارزیابی انسانی مستقل برای هر دو جهت و گونه‌های شهری عراقی.
5. اندازه‌گیری RAM، latency، cold start، باتری و پایداری روی چند دستگاه.
6. اجرای همهٔ jobهای CI روی commit جاری و ثبت لاگ‌های قابل بررسی.

**پروژه هنوز کامل نیست.**


## نتایج تازه — 2026-12-16

[Run 49704165583](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/actions/runs/49704165583)، commit `f538ef33c8f6d014011db75a2d221d306048bfc2`:

### Job ساخت
- `gradle testDebugUnitTest assembleRelease bundleRelease`: موفق.
- بررسی manifest مدل: ۶ فایل، 658,182,611 بایت؛ موفق.
- `scripts/verify_offline_policy.py`: موفق؛ نبود مجوز INTERNET/RECORD_AUDIO، نبود Speech Recognition و محدودیت TTS به صدای آفلاین تأیید شد.
- تست validator مجموعهٔ ارزیابی: ۷ تست موفق؛ این‌ها تست کیفیت ترجمه نیستند.
- `apksigner verify` برای APK و `jarsigner -verify` برای AAB موفق؛ SHA-256 تولید شد.
- Release امضاشده منتشر شد: [صفحهٔ Release](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/tag/android-f538ef33c8f6d014011db75a2d221d306048bfc2).
- APK: 190,034,406 بایت؛ SHA-256: `3281e627a37e8b0424c4fb6df6dadc472d64fc975eb10ed0043babab983b513a`.

### Android Instrumentation
- Emulator API 35؛ ۹ تست شروع و تکمیل شدند.
- نتیجه: صفر skipped، صفر failed، صفر errors.
- پوشش: بازسازی Activity، نمایش هشدار آزمایشی NLLB، نبود مجوز اینترنت/میکروفون، رفتار ورودی ناشناخته، Phrasebook، ترجمهٔ دوطرفه، تغییر جهت و بارگذاری مدل پین‌شده و اجرای ترجمه در هر دو جهت به‌صورت آفلاین.

### مواردی که این اجرا ثابت نکرد
- چهار job مجزای tokenizer-vectors، nllb-android-smoke، model-smoke و nllb-model-smoke skipped شدند.
- تست‌های واحد TTS فقط منطق انتخاب locale و رد صدای نیازمند شبکه را پوشش می‌دهند؛ پخش واقعی TextToSpeech روی گوشی فیزیکی در این اجرا آزمایش نشده است.
- ترجمهٔ NLLB از نظر فنی اجرا شده، اما کیفیت معنا و طبیعی‌بودن لهجهٔ عراقی تأیید انسانی نشده است.
- نصب روی گوشی واقعی و آزمون حالت پرواز هنوز شواهد ندارند.
