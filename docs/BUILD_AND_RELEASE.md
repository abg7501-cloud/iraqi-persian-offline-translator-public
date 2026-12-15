# راهنمای ساخت، آزمون و انتشار Android

آخرین بازبینی: 2026-12-15

## ابزارهای لازم

- JDK 17
- Gradle 8.9
- Android SDK platform 35
- Android build-tools 35.0.0
- Android platform-tools
- NDK نسخهٔ 27.2.12479018 برای مسیرهای native موردنیاز build

## ساخت محلی

از ریشهٔ مخزن:

```bash
gradle testDebugUnitTest assembleDebug
```

خروجی Debug APK در مسیر زیر ساخته می‌شود:

```
app/build/outputs/apk/debug/app-debug.apk
```

برای ساخت محلی Release/AAB، کلید امضا باید به‌درستی پیکربندی شود؛ صرف اجرای `assembleRelease bundleRelease` به معنی داشتن APK قابل انتشار و پایدار نیست.

## GitHub Actions

Workflow اصلی: `.github/workflows/android.yml`.

Jobها:
- `build`: بررسی manifest مدل، سیاست آفلاین، validator داده، دریافت tokenizer مرجع، unit tests و ساخت APK/AAB.
- `android-instrumentation`: نصب بستهٔ NLLB و اجرای تست‌های Instrumentation روی Android Emulator API 35.
- `nllb-android-smoke`: اجرای واقعی مدل NLLB روی Emulator.
- `nllb-model-smoke`: اجرای CPU smoke برای مدل NLLB.
- `model-smoke`: smoke مدل/توکن‌ساز SMaLL-100 قدیمی.
- `tokenizer-vectors`: تولید golden vectors مرجع.

پنج job تخصصی با markerهای مشخص در پیام commit فعال می‌شوند؛ `build` در pushهای عادی اجرا می‌شود. در نتیجه برای اعتبارسنجی کامل باید پیام commit شامل markerهای تعریف‌شده در workflow باشد.

## امضای پایدار Release

برای امضای release از GitHub repository secrets استفاده می‌شود. هر چهار secret زیر باید تنظیم شده باشند:

- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

### آماده‌سازی کلید انتشار روی رایانهٔ خودت

کلید امضا باید متعلق به صاحب پروژه باشد و فقط روی رایانهٔ خودت ساخته شود. فایل را داخل مخزن یا پوشهٔ همگام‌سازی عمومی قرار نده. نمونهٔ زیر برای ساخت یک keystore با نام `translator-release.jks` است؛ رمزها را در ترمینال وارد کن و در چت نفرست:

```bash
keytool -genkeypair -v -keystore translator-release.jks -alias translator -keyalg RSA -keysize 2048 -validity 10000
```

مقادیر alias، رمز keystore و رمز کلید را یادداشت و در جای امن نگهداری کن. از فایل JKS یک نسخهٔ پشتیبان آفلاین و امن تهیه کن. گم‌شدن کلید می‌تواند انتشار به‌روزرسانی سازگار برای نصب‌های قبلی را ناممکن کند.

برای ساخت مقدار Base64:

- Linux: `base64 -w 0 translator-release.jks`
- macOS: `base64 < translator-release.jks | tr -d '\\n'`
- PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes('translator-release.jks'))`

خروجی Base64 را فقط مستقیم در GitHub Secret با نام `ANDROID_KEYSTORE_BASE64` وارد کن؛ در فایل، Issue، چت یا commit قرار نده. Base64 رمزگذاری نیست و فایل keystore همچنان باید محرمانه بماند.

در مخزن عمومی به **Settings → Secrets and variables → Actions → New repository secret** برو و این چهار Secret را جداگانه اضافه کن:

| نام Secret | مقدار |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | خروجی Base64 فایل JKS |
| `ANDROID_KEYSTORE_PASSWORD` | رمز keystore |
| `ANDROID_KEY_ALIAS` | alias، مثلاً `translator` |
| `ANDROID_KEY_PASSWORD` | رمز کلید |

مقادیر باید دقیقاً با کلیدی که ساخته‌ای مطابقت داشته باشند. Pull Requestها عمداً فقط Debug APK بدون امضای release می‌سازند. اگر حتی یکی از Secretها خالی یا نادرست باشد، workflow نسخهٔ signed تولید نمی‌کند. پس از افزودن هر چهار Secret، از زبانهٔ **Actions** اجرای workflow را با **Run workflow** آغاز کن یا یک تغییر مرتبط را به شاخهٔ `main` بفرست.

کلید امضا را برای همهٔ نسخه‌های بعدی ثابت نگه دارید؛ Android برای به‌روزرسانی درجا به package ID و گواهی امضای یکسان نیاز دارد. تغییر کلید باعث می‌شود نصب قبلی به‌صورت مستقیم قابل به‌روزرسانی نباشد.

## بررسی امضا و checksum

در مسیر release، workflow:
- با `apksigner verify --verbose --print-certs` امضای APK را بررسی می‌کند.
- با `jarsigner -verify -certs` امضای AAB را بررسی می‌کند.
- SHA-256 فایل‌های خروجی را در `SHA256SUMS` ثبت می‌کند.
- APK و checksum را به GitHub Release آزمایشی متصل می‌کند.

گواهی self-signed ساختار امضا را تأیید می‌کند، اما هویت ناشر یا زنجیرهٔ اعتماد عمومی را ثابت نمی‌کند. checksum نیز فقط یکپارچگی فایل نسبت به مقدار منتشرشده را بررسی می‌کند.

## آخرین خروجی قابل استناد

[Run 49139047452](https://github.com/abg7501-cloud/iraqi-persian-offline-translator/actions/runs/49139047452)، commit `3361bdeafae0ba02b0a6126341c6ca2dc3b5cae8`:
- Unit tests موفق.
- چهار Android Instrumentation tests روی Emulator API 35 موفق؛ صفر شکست، صفر خطا و صفر مورد ردشده.
- APK و AAB ساخته شدند و امضا بررسی شد.
- APK آزمایشی به GitHub Release متصل شد.

APK:
- اندازه: 190,034,394 بایت.
- SHA-256: `9ebdbc49ab7eef6db36eb8eae1d6c57cc939648d889fbd9d301451f50adb35aa`.
- [دانلود مستقیم](https://github.com/abg7501-cloud/iraqi-persian-offline-translator/releases/download/android-3361bdeafae0ba02b0a6126341c6ca2dc3b5cae8/app-release.apk).
- [صفحهٔ Release](https://github.com/abg7501-cloud/iraqi-persian-offline-translator/releases/tag/android-3361bdeafae0ba02b0a6126341c6ca2dc3b5cae8).

این APK مدل NLLB را در خود ندارد و prerelease است.

## وضعیت آخرین CI

Run `49151639198` روی commit `6d572b3e...` در job `build`، حتی پس از تلاش مجدد (attempt 2)، پیش از تخصیص runner و بدون اجرای step شکست خورد. هیچ runner یا step ثبت نشده و log با `BlobNotFound` قابل دریافت نیست. job `android-instrumentation` در این run زمان‌بندی نشد، چون پیام commit نشانگر `[run-android-instrumentation]` را نداشت. این شواهد برای تعیین علت شکست build کافی نیستند؛ وضعیت Actions، دسترسی runner و محدودیت‌های حساب/سازمان باید توسط صاحب مخزن بررسی شود.

## نکتهٔ مهم دربارهٔ مدل

NLLB در APK/AAB جاسازی نشده است. فایل‌ها از revision ثابت‌شدهٔ upstream جداگانه دریافت می‌شوند و کاربر آن‌ها را در برنامه وارد می‌کند. مجوز اعلام‌شدهٔ مدل `CC-BY-NC-4.0` استفادهٔ تجاری را منع می‌کند. برای انتشار تجاری باید مدل جایگزین با مجوز مناسب انتخاب و ارزیابی شود.

**پروژه هنوز کامل نیست.** سبزشدن build و امضای APK به‌تنهایی کیفیت ترجمه یا عملکرد روی گوشی واقعی را تأیید نمی‌کند.


## وضعیت تأییدشدهٔ فعلی (2026-12-15)

Run [49498570014](https://github.com/abg7501-cloud/iraqi-persian-offline-translator-public/actions/runs/49498570014) موفق شد: job ساخت Debug APK و job آزمون Android Instrumentation هر دو سبز شدند و هر ۹ تست Instrumentation قبول شدند. چون چهار Secret امضای Release هنوز تنظیم نشده‌اند، مرحلهٔ امضای پایدار و انتشار `app-release.apk` در این اجرا عمداً رد شد. پس از تنظیم Secretها، اجرای جدید لازم است تا APK/AAB امضاشده ساخته و گواهی و checksum آن‌ها بررسی شود.
