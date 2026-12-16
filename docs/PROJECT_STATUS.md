# وضعیت واقعی پروژه و دروازهٔ تحویل

آخرین بازبینی: 2026-12-15

> **به‌روزرسانی مهم:** در مخزن عمومی، Run شمارهٔ 70 ساخت Release امضاشده و بررسی امضاها را با موفقیت انجام داد: [گزارش Run 70](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/actions/runs/49597357715). APK امضاشده در [صفحهٔ انتشار](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/tag/android-a139590303f2b93caa24bb9217c1d62673fb7100) موجود است. قابلیت تازهٔ پخش گفتار با Android TTS فقط صدای آفلاین دقیق `ar-IQ` یا `fa-IR` را می‌پذیرد؛ تشخیص گفتار همچنان غیرفعال است و مجوز میکروفون اضافه نشده. نخستین CI پس از این تغییر به‌درستی به‌خاطر قانون قدیمیِ منع هرگونه TTS متوقف شد؛ قانون حریم خصوصی اکنون اصلاح شده تا TTS فقط با صدای منطقه‌ای دقیق و بدون نیاز به شبکه مجاز باشد. **به‌روزرسانی 2026-12-15:** پس از اصلاح قانون CI، Run شمارهٔ 73 با موفقیت APK نسخهٔ Release را ساخت، امضا و منتشر کرد. [دانلود APK](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/download/android-f621ed2c1983e45cf6cf848c5cab8e13996f84c0/app-release.apk). آزمون‌های Instrumentation و smoke جداگانه در آن اجرا به‌دلیل شرط‌های workflow رد شدند؛ بنابراین اجرای کامل آن‌ها هنوز لازم است.
  
مخزن: `abg7501-cloud/iraqi-persian-offline-translator` (خصوصی)  
شاخه: `main`

## تصمیم فعلی

**پروژه هنوز کامل نیست.** برنامهٔ اندروید و APK آزمایشی وجود دارد. Phrasebook و مسیر آزمایشی NLLB در کد حضور دارند؛ NLLB روی Android Emulator از نظر فنی اجرا شده است. با این حال کیفیت ترجمهٔ آزاد عراقی تأیید نشده، آزمون گوشی فیزیکی و حالت پرواز انجام نشده، چهار تست UI end-to-end برای مسیر واقعی Activity به مخزن اضافه شده‌اند، اما هنوز به‌علت اجرا نشدن CI روی commit جاری نتیجهٔ اجرایی ندارند و آخرین CI روی commit جاری پیش از اجرای stepها شکست خورده است.

## معماری و رفتار واقعی برنامه

- زبان‌ها: عربی عراقی `acm_Arab` و فارسی `pes_Arab`.
- برنامه ابتدا `OfflinePhrasebook.translateIfKnown` را اجرا می‌کند. فقط وقتی همهٔ بخش‌های ورودی با عبارت کامل ثبت‌شده تطبیق کنند، خروجی Phrasebook برگردانده می‌شود.
- برای متن ناشناخته، اگر بستهٔ NLLB در فضای خصوصی برنامه نصب باشد، preflight حافظه و SHA-256 شش فایل انجام می‌شود و سپس `NllbOnnxTranslator` با ONNX Runtime Android اجرا می‌شود.
- اگر مدل نصب نباشد، fallback واژه‌نامه ترجمهٔ آزاد تولید نمی‌کند و پیام محدودیت نشان می‌دهد.
- مدل داخل APK نیست و برنامه آن را دانلود نمی‌کند؛ واردکردن دستی پوشهٔ حاوی شش فایل لازم است.
- تاریخچه و علاقه‌مندی‌ها محلی‌اند. گفتار و TTS غیرفعال‌اند. مجوزهای INTERNET و RECORD_AUDIO در Manifest وجود ندارند.

## مدل و مجوز

- مدل: `boat1603/nllb-200-distilled-600M-mobile`
- revision: `194ce94e41ac1403a2ad4e45c1cf6463e44af69c`
- فایل‌ها: `encoder.onnx`, `encoder.bin`, `decoder.onnx`, `decoder.bin`, `shared.bin`, `tokenizer.json`.
- حجم: 658,182,611 بایت (حدود 658 MB / 628 MiB).
- مجوز اعلام‌شده: `CC-BY-NC-4.0`؛ استفادهٔ تجاری مجاز نیست و attribution لازم است.
- حداقل preflight: RAM کل 3 GB و RAM آزاد 1.8 GB. این شرط تضمین عملکرد یا کیفیت نیست.

## کیفیت ترجمه

NLLB از نظر فنی روی Android Emulator در هر دو جهت اجرا شده است. نمونه‌های خام ثبت‌شده شامل «شلونك؟» → «چطوره ؟»، «وين رايح؟» → «کجا میرم ؟» و «حالت چطوره؟» → «كيف حالك؟» هستند. این نمونه‌ها خطای معنا یا خروجی عربی معیار را نشان می‌دهند.

نتیجه: کیفیت ترجمهٔ آزاد **NOT CERTIFIED** است. ارزیابی انسانی مستقل و مجموعهٔ آزمون داوری‌شده برای بغداد، کربلا، نجف و جنوب هنوز وجود ندارد. خروجی NLLB باید آزمایشی معرفی شود.

## شواهد CI

### آخرین اجرای کامل موفق برای کد برنامه

[Run 49139047452](https://github.com/abg7501-cloud/iraqi-persian-offline-translator/actions/runs/49139047452)، commit `3361bdeafae0ba02b0a6126341c6ca2dc3b5cae8`:
- Unit tests موفق.
- چهار Android Instrumentation tests روی Emulator API 35 موفق؛ صفر شکست، صفر خطا، صفر مورد ردشده.
- APK و AAB ساخته و امضا بررسی شد.
- APK آزمایشی در Release منتشر شد.

### آخرین CI شاخهٔ main

[Run 49151639198](https://github.com/abg7501-cloud/iraqi-persian-offline-translator/actions/runs/49151639198)، commit `6d572b3e1e42c5c64ba9fe82c1b82b7dc0e9166e`:
- اجرای اولیه و تلاش مجدد (attempt 2) در job `build` پیش از تخصیص runner و بدون اجرای step شکست خوردند.
- در تلاش مجدد فقط job ساخت اجرا شد؛ job آزمون Instrumentation به‌دلیل شرط Workflow اجرا نشد، چون پیام این commit نشانگر `[run-android-instrumentation]` را نداشت.
- برای job ساخت runner و step ثبت نشده و دریافت log با `BlobNotFound` ممکن نیست.
- علت ریشه‌ای هنوز مشخص نیست؛ شواهد، نسبت‌دادن قطعی مشکل به کد، سهمیه یا تنظیمات Actions را توجیه نمی‌کنند.

برای اجرای تست‌های Instrumentation باید commit با نشانگر یادشده push شود. اجرای مجدد Run فعلی نیز با شکست پیش از runner پایان یافت. این وضعیت، موفقیت Run قبلی را باطل نمی‌کند؛ اما سبز بودن commit جاری را ثابت نمی‌کند.

## APK آزمایشی قابل ردیابی

آخرین APK که build و چهار تست Instrumentation آن روی همان commit موفق بوده:
- [صفحهٔ Release](https://github.com/abg7501-cloud/iraqi-persian-offline-translator/releases/tag/android-3361bdeafae0ba02b0a6126341c6ca2dc3b5cae8)
- [دانلود مستقیم APK](https://github.com/abg7501-cloud/iraqi-persian-offline-translator/releases/download/android-3361bdeafae0ba02b0a6126341c6ca2dc3b5cae8/app-release.apk)
- [SHA256SUMS](https://github.com/abg7501-cloud/iraqi-persian-offline-translator/releases/download/android-3361bdeafae0ba02b0a6126341c6ca2dc3b5cae8/SHA256SUMS)
- حجم: 190,034,394 بایت.
- SHA-256: `9ebdbc49ab7eef6db36eb8eae1d6c57cc939648d889fbd9d301451f50adb35aa`.
- APK مدل NLLB را شامل نمی‌شود و Release از نوع prerelease است.
- مخزن Private است؛ دریافت نیازمند حساب GitHub دارای دسترسی است.

## اسناد هم‌راستا شده

README، قابلیت‌های آفلاین، محدودیت‌ها، راهنمای ساخت و گزارش آزمون باید یک معماری واحد را توصیف کنند: Phrasebook-first با NLLB آزمایشی برای ورودی ناشناخته. SMaLL-100 فقط مسیر قدیمی candidate است.

## تست‌های جدید اضافه‌شده، هنوز اجرا‌نشده

فایل `app/src/androidTest/java/com/iraqipersian/translator/MainActivityTranslationFlowTest.kt` چهار مسیر را از Activity بررسی می‌کند: عراقی به فارسی، فارسی به عراقی، جابه‌جایی جهت، و ورودی ناشناخته بدون ترجمهٔ ساختگی. این تست‌ها به‌صورت کد اضافه شده‌اند؛ چون GitHub Actions پیش از تخصیص runner و بدون step شکست می‌خورد، هنوز نمی‌توان آن‌ها را تست موفق گزارش کرد.

## دروازه‌های باقی‌مانده برای تحویل نهایی

1. بازیابی GitHub Actions و اجرای موفق build/unit tests روی commit جاری.
2. اجرای موفق instrumentation و NLLB Android smoke روی همان commit.
3. تست end-to-end UI.
4. نصب و آزمون روی گوشی فیزیکی و حالت پرواز.
5. ارزیابی انسانی مستقل دوطرفه و گزارش جداگانهٔ گویش‌های عراقی.
6. اندازه‌گیری RAM، latency، cold start و پایداری.
7. بررسی نهایی مجوز و انتساب مدل و حفظ کلید امضای پایدار.

**پروژه هنوز کامل نیست.**


## به‌روزرسانی وضعیت — 2026-12-16 (جایگزین گزارش‌های CI قدیمی بالا)

آخرین commit بررسی‌شده: `f538ef33c8f6d014011db75a2d221d306048bfc2` روی شاخهٔ `main`.

- Run [49704165583](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/actions/runs/49704165583) کامل شد.
- Job ساخت موفق: `gradle testDebugUnitTest assembleRelease bundleRelease`، اعتبارسنجی manifest، آزمون سیاست آفلاین، ۷ تست اعتبارسنجی داده، امضای APK/AAB و انتشار Release.
- Job Android Instrumentation موفق: ۹ تست روی Emulator API 35، صفر شکست، صفر خطا، صفر skipped. تست‌ها شامل اجرای Activity، نبود مجوز اینترنت/میکروفون، Phrasebook، جابه‌جایی جهت و اجرای NLLB در هر دو جهت هستند.
- چهار job جداگانهٔ `tokenizer-vectors`, `nllb-android-smoke`, `model-smoke`, `nllb-model-smoke` در این اجرا skipped شدند؛ بنابراین نباید آن‌ها را موفق گزارش کرد.
- آخرین Release: [APK امضاشده](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/releases/tag/android-f538ef33c8f6d014011db75a2d221d306048bfc2). حجم 190,034,406 بایت؛ SHA-256 APK: `3281e627a37e8b0424c4fb6df6dadc472d64fc975eb10ed0043babab983b513a`.
- شناسهٔ بستهٔ مستقل: `com.iraqipersian.translator.standalone`.
- TTS اکنون در کد، صدای آفلاین دقیق منطقه‌ای را ترجیح می‌دهد و در نبود آن فقط به صدای آفلاین همان زبان fallback می‌کند. تست‌های واحد منطق انتخاب صدا وجود دارند؛ صدای واقعی و خروجی صوتی روی گوشی فیزیکی تست نشده‌اند.
- کیفیت ترجمهٔ آزاد عراقی هنوز NOT CERTIFIED است؛ آزمون فنی مدل روی شبیه‌ساز کیفیت انسانی را ثابت نمی‌کند.
- گوشی فیزیکی، حالت پرواز، عملکرد/حافظه روی دستگاه‌های مختلف و ارزیابی انسانی مستقل هنوز دروازه‌های تحویل هستند.

این گزارش جدید، ارجاع‌های تاریخی Run 70/73 و وضعیت‌های قدیمی «TTS غیرفعال» یا «CI جاری شکست خورده» را برای وضعیت فعلی supersede می‌کند.
