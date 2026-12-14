# منشأ مدل و یکپارچگی بسته

آخرین بازبینی: 2026-12-11

## مدل نامزد

- Hub: [casawolice/small100-onnx](https://huggingface.co/casawolice/small100-onnx)
- Revision پین‌شده: `a0d8498bbf489866eeff5e53b53f6997d2b299db`
- خانواده: SMaLL-100، مشتق از M2M-100؛ خروجی ONNX جامعه‌محور.
- مدل‌کارت upstream مجوز MIT را اعلام می‌کند؛ متن کامل مجوز و lineage باید پیش از توزیع عمومی مستقلاً بازبینی شوند.
- ONNX export رسمی سازندهٔ مدل نیست.
- مدل در UI فعال نیست و در APK/AAB جاسازی نشده است.

## فایل‌ها و SHA-256 پین‌شده

چهار digest زیر در Run 458 دوباره از همان revision دریافت و assert شدند:

| فایل | مسیر upstream | SHA-256 |
|---|---|---|
| `encoder_model.onnx` | `onnx/encoder_model.onnx` | `a130f553106646e56c1908094074f354353c45d86b3e8d222b037784035e6dcd` |
| `decoder_model_merged.onnx` | `onnx/decoder_model_merged.onnx` | `f966ce4f1f484c2307dc007ef0beadc3a1651220c1ff9b33ea8dddbce468a4b0` |
| `tokenizer.json` | `tokenizer.json` | `e4fb8024a6278640a0e4a2f813e4ed4e0b531cadb12a54e10283a2ed5faf6bf3` |
| `lang_tokens.json` | `lang_tokens.json` | `c638e65941c57577fff6321d5be72b2b25afc39fde7d6a48adecd2e44b504ddf` |

این مقادیر digestهای مشاهده‌شده و پین‌شده‌اند، نه امضای دیجیتال یا attestation مستقل upstream.

## کنترل یکپارچگی در برنامه

- `Small100ModelPackage` revision، نام فایل‌ها و SHA-256 مورد انتظار را نگه می‌دارد.
- `Small100ModelPackageImporter` کپی فایل را hash می‌کند و `Small100PackagePreflight` مقادیر را با digestهای پین‌شده مقایسه می‌کند.
- `Small100OnnxTranslator.open` نیز preflight را اجرا می‌کند؛ بستهٔ تغییرکرده نباید باز شود.
- تست‌های واحد شامل ردکردن بسته با checksum اشتباه هستند.
- `small100_onnx_smoke_test.py` digestهای فایل‌های دریافت‌شده را assert می‌کند؛ Run 458 موفق بود.

## قرارداد زبان و گراف

- `ar = 128006`
- `fa = 128025`
- EOS = 2، PAD = 1، decoder start = 2
- اندازهٔ واژگان = 128112
- encoder: `input_ids`, `attention_mask`
- decoder merged دارای `use_cache_branch` و cacheهای لایه‌ای است.

## محدودیت کیفیت و دستگاه

Run 458 گراف‌های ONNX را روی CPU بارگذاری کرد و در دو جهت متن تولید کرد. نمونه‌های عراقی→فارسی نامقبول‌اند و نمونه‌های فارسی→عربی عمدتاً عربی معیار هستند. کیفیت انسانی `NOT CERTIFIED` و Android inference `NOT TESTED` است. مدل در UI فعال نیست.

Checksum فقط نشان می‌دهد فایل با digest پین‌شده مطابقت دارد. این کار مالکیت، صحت حقوقی، اصالت امضاشدهٔ ناشر یا کیفیت ترجمه را ثابت نمی‌کند.


## مدل فعلی NLLB — وضعیت در ۱۳ دسامبر ۲۰۲۶

مدل فعلی که مسیر آزمایشی برنامه از آن استفاده می‌کند، نامزد موبایل NLLB-200 distilled 600M با quantization نوع INT8 است:

- منبع: [boat1603/nllb-200-distilled-600M-mobile](https://huggingface.co/boat1603/nllb-200-distilled-600M-mobile)
- Revision پین‌شده: `194ce94e41ac1403a2ad4e45c1cf6463e44af69c`
- مجوز اعلام‌شده: `CC-BY-NC-4.0`؛ استفادهٔ تجاری مجاز نیست.
- کد عربی عراقی: `acm_Arab`؛ کد فارسی: `pes_Arab`.
- شش فایل بسته: `encoder.onnx`, `encoder.bin`, `decoder.onnx`, `decoder.bin`, `shared.bin`, `tokenizer.json`.
- اندازهٔ کل: 658,182,611 بایت.
- SHA-256 هر فایل در `docs/model-packages/nllb-200-distilled-600m-int8-mobile.manifest.json` و `NllbCandidatePackage.kt` ثبت و با CI تطبیق داده می‌شود.
- برنامه فایل‌ها را از انتخاب محلی کاربر وارد می‌کند؛ دانلود خودکار یا جاسازی در APK وجود ندارد.
- NLLB در `MainActivity` برای ورودی‌های ناشناخته، پس از بررسی بسته و RAM، به‌صورت آزمایشی اجرا می‌شود؛ Phrasebook دقیق مقدم است.
- Run 553 اجرای ONNX در Android Emulator را ثابت کرد، اما خروجی‌های نمونه از نظر کیفیت عراقی/فارسی قابل قبول نبودند.

این مدل صرفاً از نظر اجرای فنی آزمایش شده است؛ برای ترجمهٔ عراقی طبیعی یا انتشار تجاری تأیید نشده است. انتساب لازم: Meta AI/NLLB Team، Xenova و boat1603، مطابق مدل‌کارت و مجوزهای بالادستی.

## SMaLL-100

بخش‌های پیشین این سند دربارهٔ SMaLL-100 مربوط به بررسی قدیمی‌تر هستند؛ SMaLL-100 موتور فعال فعلی برنامه نیست و نباید با بستهٔ NLLB یا APK منتشرشده اشتباه گرفته شود.
