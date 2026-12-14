# ادامهٔ اجرایی پروژه

این فایل نقطهٔ ادامهٔ پایدار پروژه است تا در گفتگوهای بعدی کار از ابتدا بررسی نشود. وضعیت باید پس از هر تغییر واقعی و CI موفق به‌روزرسانی شود.

## فرمان ادامه

`IRAQI_TRANSLATOR_CONTINUE_TO_RELEASE`

با دریافت این فرمان، کار را از اولین مورد بازِ فهرست زیر ادامه بده؛ سؤال تأییدی نپرس، مخزن را از روی وضعیت واقعی GitHub بررسی کن، تغییرات کوچک و قابل‌آزمایش ثبت کن، CI را بررسی کن و نتیجه را شفاف گزارش بده. این فرمان به‌تنهایی اجرای پس‌زمینه یا اجرای خودکار پس از پایان پاسخ ایجاد نمی‌کند.

## وضعیت تأییدشده

- [x] manifest مدل و سیاست آفلاین/محلی در CI بررسی می‌شوند.
- [x] واردکنندهٔ چهار فایل SMaLL-100 با محدودیت اندازه، لغو، مرحله‌بندی و rollback وجود دارد.
- [x] SHA-256 ورودی و فایل ذخیره‌شده برای کنترل سلامت کپی مقایسه می‌شود؛ این اصالت upstream را ثابت نمی‌کند.
- [x] preflight ساختاری شناسه‌های زبان و BPE vocabulary را بررسی می‌کند.
- [x] قرارداد نام ورودی/خروجی decoder و تست‌های نام‌گذاری وجود دارد.
- [x] خطای duplicate local در decoder contract رفع شده است.
- [x] CI مربوط به commit `f608cab071eae389e51e6c13391fe87d5244b724` موفق شده و APK debug بارگذاری شده است.
- [x] README و طرح ادغام، مرزهای فعلی importer و graph name contract را توضیح می‌دهند.
- [x] کشف فایل‌های پوشهٔ انتخابی از رشتهٔ UI خارج شده و لغو حین پیمایش پشتیبانی می‌شود.
- [x] callbackهای کشف/واردسازی پس از پایان عمر Activity از نمایش UI جدید جلوگیری می‌کنند.
- [x] تست لغو حین کپی و خطای خواندن provider، حفظ candidate قبلی را بررسی می‌کند.
- [x] CI اجرای commit `734f887dc580b6aa80f92958fc46ce0a9be482fb` با موفقیت تمام شد؛ این commit پس از تغییرات `b90c33e6` و `14a29c75` روی main ساخته شده و workflow شامل unit tests و debug APK build موفق بود.

## کارهای باز به ترتیب اولویت

1. **CI و پایداری importer**
   - CI مربوط به lifecycle و importer در run `48379420954` موفق شد؛ تست‌ها و ساخت APK دیباگ پاس شدند.
   - هنوز تست شکست rename و مجوز SAF روی دستگاه واقعی لازم است.
   - تست لغو حین کپی و خطای خواندن provider اضافه شده؛ هنوز تست شکست rename و مجوز SAF روی دستگاه واقعی لازم است.
   - کشف فایل‌ها و کپی در worker thread انجام می‌شود؛ callbackهای پس از نابودی Activity محافظت شده‌اند.
2. **تأیید منشأ بسته**
   - برای چهار فایل در revision ثابت‌شده، هش‌های معتبر upstream از منبع قابل‌اعتماد و مستقل پیدا و pin کن.
   - اگر هش قابل‌اعتماد پیدا نشد، بسته را غیرفعال نگه دار؛ هرگز هش را حدس نزن.
3. **بازرسی واقعی ONNX**
   - فایل‌های واقعی همان revision را در محیط کنترل‌شده دریافت کن.
   - ورودی/خروجی encoder و decoder، نوع element، rank، ابعاد ثابت/پویا و metadata external data را از گراف واقعی استخراج کن.
   - قرارداد Kotlin را فقط بر اساس metadata مشاهده‌شده اصلاح کن و برای آن تست بنویس.
4. **Tokenizer parity**
   - tokenizer واقعی upstream را با پیاده‌سازی Kotlin روی مجموعهٔ golden vectors فارسی و عربی مقایسه کن.
   - special tokens، normalization، punctuation، whitespace، BPE merges، EOS و decode را بررسی کن.
   - تا زمان تطابق برداری، tokenizer را تأییدشده اعلام نکن.
5. **Inference end-to-end**
   - encoder و merged decoder را با tensorهای درست و cache semantics واقعی اجرا کن.
   - تست حافظه، طول ورودی/خروجی، cancellation، EOS، PAD، greedy decode و خطای مدل اضافه کن.
   - بارگذاری مدل بزرگ فقط با اقدام صریح کاربر و خارج از main thread انجام شود.
6. **ارزیابی کیفیت و لهجه**
   - ارزیابی انسانی رضایت‌مندانه و بازبینی‌شده برای فارسی↔عربی عراقی طراحی و اجرا کن.
   - بغداد، کربلا، نجف و جنوب را جداگانه بسنج؛ پشتیبانی عمومی ar/fa را معادل کیفیت لهجه عراقی ندان.
7. **ادغام UI و آزمون دستگاه**
   - پس از عبور از تمام gateهای بالا، مدل را به رابط ترجمه وصل کن.
   - نصب، گفتار، TTS، حالت پرواز، مجوزها، مصرف حافظه و crash را روی چند دستگاه واقعی بررسی کن.
8. **انتشار**
   - مجوز و حقوق توزیع مدل و داده را دوباره بررسی کن.
   - نسخه را فقط پس از release gate افزایش بده؛ فعلاً versionName برابر 0.1.0 بماند.
   - مخزن را بدون اجازهٔ صریح صاحب آن public نکن.

## قواعد عدم ادعای نادرست

- کپی سالم SHA-256 با اصالت upstream یکی نیست.
- نام‌های صحیح گراف با نوع/ابعاد Tensor و اجرای inference یکی نیست.
- نصب مدل با فعال بودن مدل یکی نیست.
- مدل چندزبانه با دقت لهجهٔ عراقی یکی نیست.
- تست واحد و CI با آزمون روی گوشی واقعی یکی نیست.
- تا وقتی هر gate واقعاً پاس نشده، وضعیت آن را «باز» نگه دار.

## آخرین نقطهٔ ثبت‌شده

- آخرین commit تغییر کد: `14a29c75aef051a8d441c56c0ac7f16b19548eb2`
- آخرین commit مخزن پس از ثبت وضعیت CI: `734f887dc580b6aa80f92958fc46ce0a9be482fb`
- commit اصلاح لغو و lifecycle: `b90c33e68d71e8fcb8379f0c4c84840d3ded70df`
- آخرین CI موفق: run `48379420954` برای commit `734f887dc580b6aa80f92958fc46ce0a9be482fb`.
- نتیجه: unit tests موفق، debug APK build موفق، artifact upload موفق؛ release signing به‌علت نبود secrets رد شد.
- مدل SMaLL-100 هنوز candidate غیرفعال است؛ موتور ترجمهٔ عصبی در UI فعال نیست.

- CI اجرای commit `3d6674f00dfaf0287b1110fe1256e887d39801b7` با run `48452774649` در 2026-12-10 با نتیجهٔ success تمام شد؛ بررسی manifest مدل و سیاست آفلاین، unit tests، ساخت APK دیباگ و بارگذاری artifact موفق بودند. امضای release به‌دلیل نبود secrets اجرا نشد.
- وضعیت فعلی کد دوباره بررسی شد: `MainActivity` همچنان `PhrasebookTranslationEngine` را انتخاب می‌کند؛ `Small100ModelPackageImporter` فقط candidate محلی می‌سازد و graph loading یا inference ندارد. `app/build.gradle.kts` وابستگی ONNX Runtime Android `1.32.0` را دارد، اما وجود dependency به معنی استفاده از آن نیست.

## یافتهٔ بررسی منبع مدل در 2026-12-10

- مدل‌کارت revision ثابت‌شدهٔ `casawolice/small100-onnx` توضیح می‌دهد که خروجی tokenizer.json، توکن زبان مقصد را خودش اضافه نمی‌کند؛ توکن زبان مقصد باید پیش از توالی tokenizer و در ابتدای ورودی encoder قرار گیرد و EOS در خروجی tokenizer حاضر است.
- مدل‌کارت می‌گوید تطبیق tokenizer با SMaLL-100 رسمی برای zh/en/ja/ko بررسی شده است؛ این ادعا به‌تنهایی parity فارسی/عربی را ثابت نمی‌کند. بنابراین golden vectors فارسی و عربی همچنان gate اجباری هستند.
- نمونهٔ Android در revision ثابت‌شده از ONNX Runtime و DJL HuggingFace tokenizer استفاده می‌کند و خودش صریحاً «reference implementation» است، نه پیاده‌سازی آمادهٔ محصول. نسخه‌های ذکرشده در نمونه با dependency فعلی پروژه یکی نیستند؛ APIها و tensorها باید با نسخهٔ فعلی و گراف واقعی آزمایش شوند.
- نمونهٔ Android روند کلی را مشخص می‌کند: encoder با input_ids و attention_mask، سپس decoder ادغام‌شده با cache خالی در گام اول، به‌روزرسانی KV cache در گام‌های بعد، توقف روی EOS و decode نهایی. این طرح جایگزین بازرسی واقعی نوع/ابعاد Tensor و تست end-to-end نیست.
- منبع: مدل‌کارت و Android reference در Hugging Face برای همان revision `a0d8498bbf489866eeff5e53b53f6997d2b299db`؛ لینک‌ها در گزارش ادامه ثبت شده‌اند.


## بررسی دقیق‌تر نمونهٔ Android مدل در 2026-12-10

- فایل `examples/android/Small100Translator.kt` در revision ثابت‌شده، خود را reference implementation معرفی می‌کند و نسخه‌های نمونه را ONNX Runtime Android `1.20.0` و DJL tokenizers `0.30.0` ذکر می‌کند؛ پروژهٔ ما فعلاً ONNX Runtime Android `1.32.0` دارد و DJL را وابسته نکرده است. بنابراین کپی مستقیم نمونه بدون تطبیق API و تست build مجاز نیست.
- نمونه فرض‌های صریح `3` لایهٔ decoder، `16` head و head dimension برابر `64` دارد و برای past-cache خالی Tensor با نوع float ایجاد می‌کند. این‌ها سرنخ‌های پیاده‌سازی هستند، نه تأیید نوع/ابعاد واقعی همهٔ ورودی‌ها و خروجی‌های گراف نسخهٔ pin‌شده؛ فقط بارگذاری گراف واقعی با ONNX Runtime می‌تواند این موارد را تأیید کند.
- نمونهٔ Android upstream الگوریتم encode → prepend target language token → encoder → greedy merged-decoder با KV cache → decode را نشان می‌دهد، اما صراحتاً برای اتصال به asset loading و نسخهٔ API میزبان نیازمند تطبیق است. مدیریت عمر Tensorها/نتایج نیز باید در پیاده‌سازی محصول جداگانه طراحی و با تست حافظه بررسی شود.
- مدل‌کارت زبان‌های `ar` و `fa` را در فهرست زبان‌های مدل می‌آورد؛ این فقط پشتیبانی عمومی عربی و فارسی است و کیفیت لهجه‌های عراقی بغداد، کربلا، نجف یا جنوب را تضمین نمی‌کند.
- منبع دقیق: https://huggingface.co/casawolice/small100-onnx/tree/a0d8498bbf489866eeff5e53b53f6997d2b299db و https://huggingface.co/casawolice/small100-onnx/blob/a0d8498bbf489866eeff5e53b53f6997d2b299db/examples/android/Small100Translator.kt


## بازبینی کد توکن‌ساز Kotlin در 2026-12-10

- بازبینی Small100Tokenizer.kt نشان داد که پیاده‌سازی فعلی فقط نوع BPE، وجود یک Metaspace با replacement برابر ▁، واژگان و mergeها را می‌خواند؛ اجرای کامل pipeline فایل tokenizer.json را پیاده نمی‌کند.
- کد فعلی normalization را به یک نگاشت محدود از چند نشانهٔ تمام‌عرض تقلیل می‌دهد و پیکربندی normalizer، گزینه‌های دقیق Metaspace مانند prepend_scheme و split، رفتار added-token extraction و decoder/post-processor را به‌طور عمومی اجرا یا تطبیق نمی‌دهد. این نکته به‌تنهایی ثابت نمی‌کند خروجی‌ها غلط‌اند، اما مانع ادعای parity است.
- تست‌های موجود از fixture مصنوعی کوچک استفاده می‌کنند؛ هیچ‌کدام خروجی tokenizer واقعی pinned revision را با Kotlin برای ورودی فارسی و عربی مقایسه نمی‌کند.
- مدل‌کارت upstream می‌گوید فایل tokenizer.json یک Hugging Face fast tokenizer معتبر است و تطبیق گزارش‌شده با tokenizer رسمی برای zh/en/ja/ko انجام شده؛ نمونهٔ Flutter نیز یک BPE tokenizer مستقل و production-verified معرفی شده است. این‌ها منابع مرجع مناسبی برای ساخت golden vectors هستند، اما جای تست مستقل در همین پروژه را نمی‌گیرند.
- تصمیم فنی: فعلاً tokenizer Kotlin را در وضعیت candidate نگه دار؛ پیش از inference/UI activation باید خروجی token IDs و decode برای golden vectors فارسی و عربی با پیاده‌سازی مرجع مقایسه شود. اگر اختلاف وجود داشت، به‌جای افزودن اصلاحات حدسی، pipeline واقعی tokenizer یا binding معتبر Hugging Face/DJL بررسی شود.
- منابع: https://huggingface.co/casawolice/small100-onnx/blob/a0d8498bbf489866eeff5e53b53f6997d2b299db/README.md و https://huggingface.co/casawolice/small100-onnx/tree/main/examples

## CI آخرین مستندات

- اجرای 48453360245 برای commit d10b2345a94330b7381bed5bef3ac464b7be2c4b در 2026-12-10 با نتیجهٔ success تمام شد؛ unit tests، ساخت APK دیباگ، بارگذاری artifact و summary موفق بودند. artifact با نام iraqi-persian-translator-debug و حجم حدود 61.6 MB در Actions موجود است. امضای release به‌دلیل نبود secrets اجرا نشد.


## CI و مرجع tokenizer — به‌روزرسانی 2026-12-10

- آخرین commit ثبت‌شدهٔ پروژه `67345d9260372bff95754cbe6328d6b2bfb4b2ea` با GitHub Actions run `48459380137` با نتیجهٔ `success` ساخته شد.
- job شامل بررسی pinned model manifest، سیاست آفلاین/محلی، unit tests، ساخت debug APK و upload artifact بود؛ همه موفق شدند. مراحل امضای release و upload آن به‌دلیل نبود signing secrets به‌درستی skip شدند.
- artifact فعال و قابل دریافت: `iraqi-persian-translator-debug`، شناسهٔ `16359184516`، اندازهٔ `61,605,048` بایت، ایجادشده در `2026-12-10T02:49:33Z`. این APK دیباگ است، نه release امضاشده.
- بررسی مجدد کد تأیید کرد که `MainActivity` هنوز `PhrasebookTranslationEngine` را استفاده می‌کند؛ ترجمهٔ عصبی در UI فعال نیست.
- مرجع upstream اضافه‌شده برای مرحلهٔ بعد: `examples/flutter/bpe_tokenizer.dart` در commit `0f6cfddc901273d71510f792f24bdfe5af2d2e6d` از مخزن `casawolice/small100-onnx`. مدل‌کارت آن را tokenizer مستقل Dart معرفی می‌کند که فایل tokenizer.json را می‌خواند و در نمونهٔ Flutter تولیدی استفاده شده است. این یک مرجع مقایسهٔ الگوریتم است، نه اثبات parity کد Kotlin ما.
- ادعای upstream دربارهٔ تطبیق دقیق tokenizer با مدل رسمی محدود به zh/en/ja/ko است؛ golden vectors عربی و فارسی برای پروژهٔ ما همچنان لازم‌اند. فایل خام مرجع از طریق مرورگر فعلی قابل دریافت نبود؛ بنابراین هنوز الگوریتم آن با کد Kotlin مقایسهٔ خط‌به‌خط نشده است.
- اقدام بعدی: دسترسی قابل اتکا به منبع Dart و tokenizer.json در revision ثابت‌شده را فراهم کن، سپس golden vectors عربی/فارسی را با خروجی مرجع تولید و در تست Kotlin ثبت کن. تا آن زمان tokenizer و مدل همچنان تأییدنشده و غیرفعال می‌مانند.


## پیگیری مرجع BPE و CI — 2026-12-10 (نوبت بعد)

- run `48513662848` برای commit `9a7c8fa078038c9325279c9e0dabfaed048c0aa0` با نتیجهٔ `success` پایان یافت. بررسی manifest، سیاست آفلاین، unit tests، ساخت debug APK و upload artifact موفق؛ release signing به‌علت نبود secrets skip شد.
- منبع commit ثابت‌شدهٔ upstream `0f6cfddc901273d71510f792f24bdfe5af2d2e6d`، فایل `examples/flutter/bpe_tokenizer.dart` را به‌عنوان tokenizer خالص Dart برای خواندن مستقیم tokenizer.json معرفی می‌کند؛ نمونهٔ Flutter همراه آن، مسیر encoder و merged decoder با KV-cache و greedy decoding را در یک اپلیکیشن واقعی گزارش می‌کند. این گزارش upstream است و جای بازتولید مستقل روی دستگاه‌های این پروژه را نمی‌گیرد.
- مرور فایل تغییرات نشان می‌دهد مرجع Dart نیز بر SentencePiece-BPE، metaspace marker `▁`، واژگان و merge rankها تکیه دارد و encode آن subword IDها را می‌دهد؛ caller توکن زبان مقصد و EOS را اضافه می‌کند. پیاده‌سازی Kotlin فعلی EOS را در `encode` اضافه می‌کند و `Small100SequenceFraming` توکن زبان مقصد را prepend می‌کند؛ بنابراین ترتیب کلی framing با توضیح upstream سازگار است.
- در کد Dart منتشرشده، توضیح normalization به نگاشت شکل‌های تمام‌عرض به ASCII اشاره می‌کند و CJK punctuation را بدون folding نگه می‌دارد. Kotlin نیز یک نگاشت محدود از punctuation تمام‌عرض دارد؛ اما بدون دسترسی و اجرای کامل هر دو implementation روی tokenizer.json واقعی، این شباهت به معنی parity نیست.
- صفحهٔ commit upstream تأیید می‌کند فایل مرجع 133 خط و tokenizer نمونهٔ Flutter 241 خط است؛ محتوای کامل فایل خام در دسترس ابزار فعلی قرار نگرفت. هیچ golden token ID برای فارسی یا عربی از این بررسی استخراج نشده است.
- تصمیم: از این یافته‌ها تست عددی حدسی ساخته نشود و tokenizer فعال نشود. گام درست بعدی دریافت منبع خام همان commit و tokenizer.json واقعی، اجرای reference encoder روی مجموعهٔ کوچک فارسی/عربی، ثبت IDهای دقیق به‌عنوان golden vectors، و مقایسهٔ Kotlin با آن‌هاست.
- منابع: `https://huggingface.co/casawolice/small100-onnx/commit/0f6cfddc901273d71510f792f24bdfe5af2d2e6d`, `https://huggingface.co/casawolice/small100-onnx/blob/main/examples/README.md`, `https://huggingface.co/casawolice/small100-onnx/blob/main/README.md`.


## شفاف‌سازی رابط کاربری و CI — 2026-12-10

- در `MainActivity.kt` یک اعلان ثابت و قابل‌دسترسی به صفحهٔ اصلی افزوده شد: «نسخهٔ آزمایشی: فعلاً فقط واژه‌نامهٔ محدود فعال است؛ ترجمهٔ عصبی کامل هنوز آماده نیست.» هدف این تغییر جلوگیری از برداشت اشتباه کاربر از واژه‌نامه به‌عنوان مترجم کامل است؛ هیچ ادعای جدیدی دربارهٔ کیفیت ترجمه ایجاد نمی‌کند.
- commit کد: `628b61e9045720772031610db324625da687fab1`.
- CI مربوط به این commit: run `48543629075`؛ در زمان ثبت این یادداشت queued بود. run قبلی `48543348769` برای commit مستندات با نتیجهٔ success تمام شد.
- آخرین بازبینی منبع upstream نشان داد که README مدل، tokenizer.json را validated HF fast tokenizer توصیف می‌کند و می‌گوید تطبیق دقیق با tokenizer رسمی فقط برای zh/en/ja/ko گزارش شده است؛ برای ar/fa هنوز golden vectors مستقل لازم است. همچنین خود README روش Android را بر پایهٔ DJL tokenizers معرفی می‌کند، درحالی‌که پروژهٔ ما فعلاً فقط Gson و tokenizer خالص Kotlin آزمایشی دارد. بنابراین افزودن یک dependency یا کپی‌کردن کد Flutter بدون بررسی API و تست واقعی Android، راه‌حل تأییدشده نیست.
- run قبلی `48543348769` در نهایت با success پایان یافت؛ ساخت debug APK و upload artifact برای آن commit موفق بود. artifact نهایی commit `628b61e` باید پس از اتمام run `48543629075` جداگانه بررسی شود.
- وضعیت انتشار: هنوز مترجم عصبی کامل نیست، مدل candidate غیرفعال است، گراف‌های واقعی ONNX در runtime این پروژه load و اجرا نشده‌اند، آزمون گوشی واقعی انجام نشده، و release signing secrets موجود نیست.


## CI و آزمون فاصله‌های Unicode — 2026-12-10

- commit کد `772aaad51c37fc917468a45f7336ed3d7bf375df` الگوی whitespace توکن‌ساز را از `\\s+` به `[\\s\\p{Z}]+` گسترش داد تا جداکننده‌های Unicode مانند NBSP نیز پوشش داده شوند.
- commit تست `e6d7b4eb76287179a78575fc7e6c96047afacda2` یک تست مشخص برای `hi\\u00A0hi` اضافه کرد. این تست از fixture مصنوعی استفاده می‌کند و هنوز golden vector مدل واقعی نیست.
- GitHub Actions run `48544294929` برای commit بالا با نتیجهٔ `success` تمام شد: بررسی manifest و سیاست آفلاین، setup جاوا/Android/Gradle، unit tests، ساخت debug APK و upload artifact همگی موفق بودند. مراحل signed release به‌دلیل نبود signing secrets skip شدند.
- artifact دیباگ run `48544294929`: شناسه `16403763279`، نام `iraqi-persian-translator-debug`، اندازه `61,606,554` بایت. این خروجی debug است و release امضاشده نیست.
- بررسی مجدد `MainActivity` و `OfflineTranslationEngine` تأیید کرد که موتور فعال رابط همچنان `PhrasebookTranslationEngine` است. وجود ONNX Runtime، tokenizer candidate و importer به معنی اجرای مدل یا ترجمهٔ عصبی نیست.
- در بازبینی منبع upstream، مدل‌کارت `casawolice/small100-onnx` می‌گوید `tokenizer.json` یک HF fast tokenizer معتبر است و تطبیق دقیق اعلام‌شده با tokenizer رسمی مربوط به zh/en/ja/ko است؛ برای ar/fa هنوز golden vector قابل استناد از منبع مرجع تولید نشده است. نمونهٔ Flutter commit `0f6cfddc901273d71510f792f24bdfe5af2d2e6d` نیز یک tokenizer خالص Dart را معرفی می‌کند، ولی فایل خام آن در این نوبت از مسیر مرورگر قابل دریافت نشد.
- اقدام بعدی امن: تهیهٔ خروجی مرجع قابل بازتولید برای ورودی‌های عربی و فارسی از همان revision ثابت‌شده و ثبت IDهای دقیق؛ تا آن زمان از ساختن token ID حدسی یا فعال‌کردن tokenizer خودداری شود. پس از آن، دریافت و بازرسی واقعی ONNX graphها و tensorها مقدم بر نوشتن decoder loop است.


## مقایسهٔ الگوریتم توکن‌ساز با مرجع Dart — 2026-12-10

- منبع دقیق `examples/flutter/bpe_tokenizer.dart` در commit upstream `0f6cfddc901273d71510f792f24bdfe5af2d2e6d` از طریق صفحهٔ commit بازیابی و با `Small100Tokenizer.kt` مقایسه شد.
- تطبیق ساختاری مشاهده‌شده: هر دو روش از BPE حریصانه با کمترین merge-rank برای جفت مجاور استفاده می‌کنند؛ هر دو `▁` را به ابتدای هر قطعهٔ whitespace-separated اضافه می‌کنند؛ هر دو نگاشت محدود نشانه‌گذاری تمام‌عرض یکسان دارند؛ هر دو ادغام UNK را با وضعیت `prevUnk` در طول قطعات انجام می‌دهند؛ و هر دو special IDs را هنگام decode حذف و metaspace را به فاصله تبدیل می‌کنند.
- تفاوت رابط encode: مرجع Dart فقط subword IDs را برمی‌گرداند و caller توکن زبان مقصد و EOS را اضافه می‌کند؛ Kotlin `encode`، EOS را اضافه می‌کند و `Small100SequenceFraming` توکن زبان مقصد را در ابتدای توالی قرار می‌دهد. ترتیب نهایی توالی در این دو مسیر با هم سازگار است.
- Kotlin whitespace regex برابر `[\\s\\p{Z}]+` است، در حالی که مرجع از `RegExp(r'\\s+')` استفاده می‌کند؛ تست NBSP برای مسیر Kotlin اضافه شده است. این اختلاف باید با golden vectors روی runtime واقعی بررسی شود.
- این بررسی فقط مقایسهٔ کد/الگوریتم است؛ نه اجرای هر دو tokenizer روی tokenizer.json واقعی، نه مقایسهٔ token IDs فارسی/عربی، و نه اثبات parity کامل. Golden vectors واقعی همچنان gate باز هستند.
- منبع: https://huggingface.co/casawolice/small100-onnx/commit/0f6cfddc901273d71510f792f24bdfe5af2d2e6d


## تأیید CI پس از مقایسهٔ الگوریتم — 2026-12-11

- commit جاری کد/مستندات: `447825e08c803c4581590a37f284065d8423bab7`.
- GitHub Actions run `48607456916` با نتیجهٔ `success` پایان یافت. بررسی manifest مدل، سیاست آفلاین، setup ابزارها، آزمون‌های واحد، ساخت debug APK و upload artifact موفق بودند.
- artifact: `iraqi-persian-translator-debug`، شناسهٔ `16433693370`، اندازهٔ `61,606,558` بایت. این آرشیو خروجی debug است، نه APK انتشار امضاشده.
- مراحل آماده‌سازی کلید، ساخت signed release و upload آن skip شدند؛ کلیدهای امضای انتشار در تنظیمات CI موجود نیستند.
- اجرای موفق CI هیچ تغییری در وضعیت محصول ایجاد نمی‌کند: موتور فعال رابط هنوز واژه‌نامهٔ محدود است؛ مدل ONNX در برنامهٔ واقعی اجرا نشده و آزمون دستگاه واقعی/کیفیت لهجه‌ها انجام نشده است.
- منبع مدل در README خود Android را نمونهٔ مرجع مبتنی بر DJL tokenizers معرفی می‌کند و Flutter را پیاده‌سازی runnable معرفی می‌کند. این تفاوت، دلیل دیگری است که پیش از ادغام باید مسیر Android و tokenizer با دادهٔ واقعی و تست‌های قابل بازتولید تأیید شود.
- گام‌های مسدودکنندهٔ انتشار: golden token IDs فارسی/عربی در برابر مرجع؛ اعتبارسنجی ورودی/خروجی و cache tensorهای ONNX واقعی؛ اجرای end-to-end روی دستگاه؛ ارزیابی کیفی برای بغداد، کربلا، نجف و جنوب؛ سپس پیکربندی امن signing برای ساخت release.


## امضای Release و خروجی قابل نصب — 2026-12-11

- آخرین commit ثبت‌شده برای اصلاح گزارش وضعیت امضا در workflow: `d14b1bc1105f55b3d23eb273a67e334b5c24fb33`.
- اجرای GitHub Actions با شناسهٔ `48692569831` و نتیجهٔ `success` پایان یافت.
- مرحلهٔ آماده‌سازی کلید انتشار، اجرای unit tests و ساخت `assembleRelease`، و بارگذاری APK انتشار همگی موفق شدند؛ مسیر Debug به‌درستی skip شد.
- artifact انتشار: `iraqi-persian-translator-release`، شناسهٔ `16476558135`، حجم ZIP برابر 71,875,681 بایت، زمان ایجاد 2026-12-11 01:46 UTC، انقضا 2026-12-25.
- SHA-256 آرشیو artifact: `af51dbc83f55e02ef33ffba7ba60841590d02869b20bdf8e7dbcf19b3551ba85`. فایل `app-release.apk` از آرشیو استخراج و وجود آن بررسی شد؛ اندازهٔ APK برابر 162,341,402 بایت است.
- این نتیجه ساخت Release را تأیید می‌کند، اما ابزار مستقل `apksigner` در محیط بررسی حاضر نبود؛ بنابراین در این مرحله ادعای بررسی رمزنگاری امضای APK با apksigner ثبت نمی‌شود. گزارش موفق workflow نشان می‌دهد مراحل ساخت Release با signing config و upload موفق بوده‌اند.
- این APK هنوز نسخهٔ آزمایشی 0.1.0 است و موتور فعال آن واژه‌نامهٔ محدود است؛ ساخت موفق Release به معنی تکمیل ترجمهٔ عصبی یا تأیید کیفیت لهجه‌های عراقی نیست.
- صفحهٔ اجرای CI: https://github.com/abg7501-cloud/iraqi-persian-offline-translator/actions/runs/48692569831

## بازبینی منبع مدل پس از ساخت Release — 2026-12-11

- صفحهٔ مدل SMaLL-100 ONNX تأیید می‌کند بستهٔ Android به چهار فایل universal نیاز دارد: دو گراف ONNX، `tokenizer.json` و `lang_tokens.json`. همان صفحه، نمونهٔ Android را reference implementation و نمونهٔ Flutter را مسیر runnable/verified معرفی می‌کند؛ بنابراین نمونهٔ Android به‌تنهایی گواه اجرای موفق در این پروژه نیست.
- صفحهٔ مدل، زبان‌های عمومی عربی و فارسی را فهرست می‌کند؛ این موضوع دقت یا طبیعی‌بودن لهجه‌های بغداد، کربلا، نجف و جنوب را ثابت نمی‌کند.
- منبع: https://huggingface.co/casawolice/small100-onnx/tree/a0d8498bbf489866eeff5e53b53f6997d2b299db و https://huggingface.co/casawolice/small100-onnx
- وضعیت gateها بدون تغییر می‌ماند: هش‌های upstream قابل اعتماد برای هر چهار فایل، بازرسی metadata گراف‌های واقعی، golden vectors فارسی/عربی، اجرای end-to-end و آزمون دستگاه هنوز لازم‌اند. تا عبور از آن‌ها، candidate غیرفعال و Phrasebook موتور فعال باقی می‌ماند.
