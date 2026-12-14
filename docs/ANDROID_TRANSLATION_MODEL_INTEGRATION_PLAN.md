# Android translation-model integration plan

## Purpose

This document defines the next engineering stage for replacing the current limited phrasebook adapter with a real, local neural translation backend. It is a plan and compatibility checklist, not evidence that a model has already been integrated.

## Current application contract

The app calls `OfflineTranslationEngine.translate(input, iraqiToPersian)`. `PhrasebookTranslationEngine` remains the only connected implementation. Keep this contract stable so UI, history, favorites, and text actions do not need to depend on a particular model runtime.

The current app must continue to work without downloading or loading a neural model. If a model package is absent, invalid, incompatible, or too large for the device, the phrasebook fallback must remain available and must not be presented as full machine translation.

## Candidate model and runtime

An earlier candidate under review was an INT8 mobile export of NLLB-200 distilled 600M, with files reported at approximately 658 MB. Its CC-BY-NC-4.0 licensing is not compatible with an unrestricted public free-distribution plan without additional permission. It remains documented for comparison only; the SMaLL-100 track below is the current leading candidate.

ONNX Runtime publishes an Android Java/Kotlin package. Its mobile deployment guidance says the model must fit both on device storage and in memory, and that CPU is the default execution path; accelerator performance is device- and model-specific. Start with CPU for the first compatibility prototype rather than making NNAPI a requirement. See [ONNX Runtime mobile deployment](https://onnxruntime.ai/docs/tutorials/mobile/) and [Android installation](https://onnxruntime.ai/docs/install/).

## Local package staging prototype

The selected `Small100ModelPackage` pins the upstream repository revision, MIT label reported by that candidate repository, four deployment filenames, approximate model size, language-token IDs, and upstream-to-installed path mapping. The dedicated SMaLL-100 local folder importer is implemented separately from the legacy NLLB flow. It copies the four files into app-private candidate storage, enforces per-file and total size ceilings, supports cancellation and progress, stages before replacement, preserves the previous candidate on commit failure, and performs a structural preflight.

During copying, the importer computes SHA-256 for each source stream and independently hashes the stored destination file, rejecting a mismatch. These are local copy-integrity checks only: they do not authenticate the files against the pinned upstream repository. No trusted upstream per-file SHA-256 values have been established. The candidate therefore remains inactive. No network download is performed by the app, and a successful import does not enable neural translation until upstream authenticity, graph loading, tokenizer parity, and inference tests pass.

## Model-package status screen

A menu action named **«وضعیت موتور ترجمهٔ آفلاین»** reports the selected SMaLL-100 revision, four deployment filenames, approximate graph size, and the fact that neural inference is not enabled. The old six-file NLLB integrity checker is not a SMaLL-100 package verifier.

The status screen describes the SMaLL-100 revision and local import state. Structural preflight checks the four expected files, language-token IDs, tokenizer BPE vocabulary size and vocabulary-ID uniqueness. The importer also compares source-stream and destination SHA-256 values to detect copy corruption. Neither operation authenticates the files against upstream trusted digests or loads ONNX graphs. The UI explicitly keeps the candidate inactive and states that neural inference is not connected.

The status inspector reports zero verified files if any package-integrity check fails. This avoids implying that a partially matching package is safe to load.

## Required engineering work before connecting the model

1. **Pin and verify the runtime.** Select a released `onnxruntime-android` version, pin it rather than using a floating version, and confirm the AAR supports the app's minimum Android API and required ABIs. Record the chosen version and licence.
2. **Verify model graph compatibility.** Load the encoder and decoder graphs on Android CPU. Inspect input/output names, tensor types, dynamic dimensions, required operators, and decoder cache/state behavior. Do not assume that a successful desktop run proves Android compatibility.
3. **Resolve external weights correctly.** Keep ONNX graphs and their external data files in the exact relative layout expected by the export. Verify that Android can open every external weight file after the model package is installed or copied into app-private storage.
4. **Implement and test the tokenizer.** The model's tokenizer is part of the model, not an interchangeable text preprocessor. Use a tokenizer implementation that demonstrably reproduces the candidate's token IDs and decoding on a fixed test corpus. Test Arabic/Persian normalization, punctuation, special language tokens, truncation, and Unicode round trips. Do not substitute a generic tokenizer.
5. **Implement decoding exactly.** Match the export's documented encoder/decoder inputs, output selection, start/end tokens, language IDs, and greedy decoding behavior. Add a maximum generation length and cancellation so a long or malformed input cannot keep the UI busy indefinitely.
6. **Keep inference off the UI thread.** Add explicit loading, progress, cancellation, and failure states. Avoid loading the model on every button press; manage its lifecycle and release native sessions safely.
7. **Use a separately versioned model package.** Do not put a roughly 658 MB model inside the APK. Define a model manifest containing model ID, pinned revision, file names, byte sizes, SHA-256 checksums, tokenizer revision, and licence/attribution. Until a trustworthy distribution and integrity-verification flow exists, the app should simply use the phrasebook fallback.
8. **Measure on physical Android devices.** Record cold-start and warm translation latency, peak memory, storage, battery impact, crash rate, and output quality. Include low-memory devices and the app's minimum supported Android version. A model that works only on a high-end test phone is not a general Android release.
9. **Evaluate language quality separately from runtime correctness.** NLLB language codes for Iraqi Arabic and Persian do not prove good colloquial Iraqi-to-Persian quality. Evaluate Baghdad, Karbala, Najaf, and southern varieties separately with consented, reviewed sentence pairs and native-speaker ratings. Do not claim a dialect is supported until it is represented in the evaluation set.

## Release gates

The model-backed engine may replace the phrasebook adapter as the default only after all of the following pass:

- Android CPU inference succeeds on the declared minimum API and supported ABIs.
- External weight files and tokenizer assets are integrity-checked and loaded fully offline.
- Both translation directions pass deterministic tokenizer/decoding tests.
- Model load failure, missing files, low-memory conditions, cancellation, and unsupported devices fall back safely.
- Device benchmarks meet documented storage, memory, and latency limits.
- A reviewed evaluation set demonstrates acceptable meaning preservation for each dialect variety the app claims to support.
- Model licence, attribution, and the intended public free distribution are reviewed before bundling or distributing model files.

## Pinned candidate package metadata

The historical NLLB candidate manifest remains for audit only and is not the selected model. The selected SMaLL-100 deployment repository is [casawolice/small100-onnx](https://huggingface.co/casawolice/small100-onnx) at revision `a0d8498bbf489866eeff5e53b53f6997d2b299db`. Its four universal files are `onnx/encoder_model.onnx`, `onnx/decoder_model_merged.onnx`, `tokenizer.json`, and `lang_tokens.json`. Exact per-file byte counts and SHA-256 digests still need to be independently pinned before import or activation.

## Current status

- Phrasebook adapter is connected to the app and covered by unit tests.
- ONNX Runtime 1.32.0 and Gson are included as infrastructure dependencies; no native tokenizer dependency is used.
- A pure-Kotlin SMaLL-100 BPE tokenizer and sequence-framing helper exist, with synthetic unit tests but no upstream golden-vector parity test yet.
- No neural model weights are included in the APK or repository.
- No complete Android encoder/decoder inference loop or model-quality benchmark has passed yet.
- App version remains `0.1.0`; do not change it during this integration stage.

## References

- [ONNX Runtime mobile deployment](https://onnxruntime.ai/docs/tutorials/mobile/)
- [ONNX Runtime installation](https://onnxruntime.ai/docs/install/)
- [ONNX Runtime Android build and R8 notes](https://onnxruntime.ai/docs/build/android.html)
- [NLLB INT8 mobile candidate model card](https://huggingface.co/boat1603/nllb-200-distilled-600M-mobile)
- [Hugging Face tokenizer pipeline overview](https://huggingface.co/docs/tokenizers/main/guides/pipeline)

## ONNX Runtime dependency and release gates (2026-12-08)

The official ONNX Runtime Android install guide documents the Maven artifact
`com.microsoft.onnxruntime:onnxruntime-android`. Maven Central currently lists
version `1.32.0` for this Android artifact; its published package metadata lists
the MIT license. This is a candidate runtime version, not yet an app dependency.

References:
- [ONNX Runtime Android installation](https://onnxruntime.ai/docs/install/)
- [ONNX Runtime Android artifact on Maven Central](https://central.sonatype.com/artifact/com.microsoft.onnxruntime/onnxruntime-android)

The official compatibility page currently gives a broad Android note: API 28
is listed as tested, while API 21+ is described only as potentially compatible.
That page does not certify the specific 1.32.0 AAR on API 24. Therefore the
project's minSdk 24 is plausible, but must remain an unverified compatibility
target until a real API 24 emulator/device smoke test succeeds. Do not treat
the general compatibility note as a release guarantee.

The official mobile deployment guide also states that the model must fit both
available storage and device memory. Maven Central describes the Android AAR as
the full ONNX Runtime package with the standard operator set; this does not
remove the need to verify this candidate's actual graph operators, native ABIs,
and external-data loading.

References:
- [ONNX Runtime compatibility matrix](https://onnxruntime.ai/docs/reference/compatibility.html)
- [ONNX Runtime mobile deployment requirements](https://onnxruntime.ai/docs/tutorials/mobile/)
- [ONNX Runtime Android 1.32.0 artifact metadata](https://central.sonatype.com/artifact/com.microsoft.onnxruntime/onnxruntime-android/1.32.0)

The ONNX Runtime dependency has since been added as a compatibility prototype. Before exposing any model-backed UI, verify Android API 24 support, supported ABIs, final APK size, loading the candidate encoder and decoder with all required files, and memory use on low-RAM devices. A successful session open is not proof that the model can translate correctly; tokenizer and decoder-loop tests are separate requirements.

**Model licensing remains a release blocker to resolve.** The selected NLLB
candidate and its upstream model identify the license as CC-BY-NC-4.0
(Attribution-NonCommercial). A free download or a non-paid app does not by itself
establish that every public distribution scenario is non-commercial. Keep the
model optional and out of the APK; obtain an appropriate license review or choose
a model with distribution terms compatible with the intended public release.

References:
- [Mobile NLLB candidate model card and license](https://huggingface.co/boat1603/nllb-200-distilled-600M-mobile)
- [Upstream NLLB-200 model card](https://huggingface.co/facebook/nllb-200-distilled-600M)

The model's tokenizer vocabulary includes the language identifiers `acm_Arab`
and `pes_Arab`, but tokenizer compatibility still needs executable Android
tests; language-code presence alone does not establish Iraqi-dialect translation
quality.


## Model import storage preflight (2026-12-08)

Before copying the candidate package, the app now estimates the temporary disk
space needed for an atomic replacement: the incoming package size, the size of
any currently installed package that must remain available during staging, and
a 64 MiB safety reserve. If the app-private files directory reports less
available space, import is stopped before copying and the user is shown the
estimated required and available MiB.

This is only a conservative preflight. Available-space values can change,
document providers can fail while streaming, and filesystem quotas or other
writes can still interrupt an import. The staging verifier and rollback logic
remain authoritative; the preflight does not certify model compatibility or
activate neural translation. Unit tests cover exact-fit, insufficient-space,
negative-input normalization, and arithmetic-overflow behavior.


## Pinned mobile decoder contract (2026-12-08)

The pinned mobile model card documents the merged decoder inputs as
`input_ids`, `encoder_hidden_states`, `encoder_attention_mask`,
`past_key_values.*`, and `use_cache_branch`. Its first decoder output is
`next_token` (int64 token IDs), so this export is intended for greedy
decoding rather than reading a full vocabulary-logits tensor. The encoder
signature is deliberately not hard-coded from this description; it must be
inspected from the exact pinned `encoder.onnx` graph.

The app now records this documented decoder contract in
`NllbRuntimeContract` and unit-tests the required base inputs, presence of
KV-cache inputs, language codes, and external weight filenames. These are
metadata-level tests only. They do not inspect an ONNX graph, load a session,
validate tensor shapes/types, or prove that the decoder loop is implemented.
The exact graph's input/output metadata and cache behavior remain runtime
integration gates.

Source: [pinned mobile model card](https://huggingface.co/boat1603/nllb-200-distilled-600M-mobile).


## Public-distribution model and data licence review (2026-12-08)

A further search was made for a directly usable Arabic↔Persian model and Iraqi-dialect data with terms compatible with a free public Android release. This is a preliminary screening, not legal advice or an exhaustive catalogue.

### Findings

- The pinned NLLB mobile candidate remains marked CC-BY-NC-4.0. It must not be bundled or distributed with the public app until the intended distribution is reviewed and an appropriate permission or alternative is established.
- The Hugging Face Translation-Dataset-Large result advertises Arabic↔Persian pairs, but its dataset card states CC-BY-NC-4.0 and says the corpus aggregates sources with their own attribution requirements. It is not a suitable default for a broadly redistributable training package without further rights review.
- The ArSyra Arabic dialect↔MSA dataset includes Iraqi dialect material, but the dataset card states CC-BY-NC-SA-4.0, provides only a small preview publicly, and describes research/evaluation access conditions. It is not a ready Iraqi↔Persian parallel corpus and is not approved for redistribution in this project.
- A multilingual MiniTranslator-2B model card advertises Arabic and Persian language coverage and Apache-2.0, but its listed Q4_K_M file is about 1.56 GB. The card does not establish a validated Iraqi-Arabic↔Persian translation direction, Android 7 compatibility, or acceptable low-memory performance. Treat it only as a research lead, not a selected replacement.
- Apache-2.0 Arabic↔English OPUS models and Android ONNX exports were also found. They do not provide a direct Arabic↔Persian pair; chaining through English would add another model, more storage and latency, and additional quality loss. They are not a drop-in replacement for the required bidirectional translator.

### Decision

No candidate found in this preliminary search is currently cleared to replace the NLLB candidate for the project's public free release. Do not silently substitute a model based only on a permissive-looking model-card label or language list.

Next model-selection gate:
1. obtain a model whose actual Arabic↔Persian translation direction, architecture, tokenizer, and Android runtime path can be tested;
2. verify the licence of the exact weights, tokenizer, conversion, and any training data independently;
3. benchmark storage, RAM, latency, and API 24 compatibility on physical Android devices;
4. measure Iraqi colloquial quality separately for Baghdad, Karbala, Najaf, and southern varieties.

If no suitable redistributable model exists, the project should continue with an optional user-imported model and a transparent phrasebook fallback until a rights-cleared model is identified. No licence conclusion is made here; obtain appropriate review before public distribution.

Screening references:
- [Arabic↔Persian Translation-Dataset-Large card](https://huggingface.co/datasets/Arshia82sbn/Translation-Dataset-Large)
- [ArSyra dialect corpus card](https://huggingface.co/datasets/ArSyra/arsyra-translation)
- [MiniTranslator-2B model card](https://huggingface.co/Caldalis/MiniTranslator-2B)
- [Helsinki-NLP Arabic↔English OPUS model](https://huggingface.co/Helsinki-NLP/opus-mt-ar-en)
- [Android ONNX export of OPUS English→Arabic](https://huggingface.co/ObaidaBit/opus-mt-en-ar-onnx)

## Document-picker selection validation (2026-12-08)

The local model import flow now validates the selected document names through a small Android-independent ModelPackageSelection helper before opening any file streams. It requires exactly the six pinned names and rejects missing, unexpected, duplicate, null, and blank display names. Unit tests cover each case. This validation is only a selection preflight: the actual file bytes, sizes, and SHA-256 values are still checked by ModelPackageIntegrity in the staging directory before the package can replace the active copy.

## Android tokenizer feasibility screening (2026-12-08)

The NLLB tokenizer is a first-class runtime dependency: the Hugging Face NLLB documentation describes language-specific special-token placement, and the tokenizer implementation is SentencePiece/Unigram-based rather than a generic whitespace or WordPiece tokenizer. The exact serialized tokenizer.json from the pinned mobile export must be loaded and compared against reference token IDs and decoded strings; special source/target language IDs and the export's legacy-versus-prefix behavior must not be guessed.

A possible technical route is Hugging Face's Rust tokenizers library through JNI. The HFTA Android reference project demonstrates this shape and pins tokenizers 0.22.1 in its Rust Cargo manifest. However, the checked-in Android example currently shows a native library for arm64-v8a, and a root LICENSE file was not found during this screening. It is therefore a research reference only, not a dependency approved for this app. Before reuse, verify the project and transitive licences, build and test all intended Android ABIs, and verify Android 7 compatibility. A native tokenizer library adds build, binary-size, ABI, and maintenance costs that must be measured.

The first tokenizer milestone should be a standalone, offline golden-test harness: for a small consented set of Arabic Iraqi and Persian inputs, compare token IDs, attention masks, source/target language tokens, and decoded output against the exact upstream reference implementation. Only after those tests pass should the tokenizer be connected to ONNX inference.

Screening references:
- Hugging Face Tokenizers documentation: https://huggingface.co/docs/tokenizers/index
- Hugging Face NLLB tokenizer documentation: https://huggingface.co/docs/transformers/v4.56.0/en/model_doc/nllb
- HFTA Android reference implementation: https://github.com/jawrainey/hfta
- HFTA Rust dependency manifest: https://github.com/jawrainey/hfta/blob/main/rs-hfta/Cargo.toml


## Pinned NLLB tokenizer framing contract (2026-12-08)

The candidate mobile model card states that its `tokenizer.json` is unchanged from the Xenova NLLB export. The exact upstream Xenova revision used by that export is `261c31d1a5732c67cdd16d80e8d6088507c7ccea`; its `tokenizer_config.json` explicitly sets `legacy_behaviour=false`. Hugging Face's NLLB documentation defines this non-legacy behavior as a source-language prefix followed by source tokens and EOS, and a target-language prefix followed by target tokens and EOS. This removes the prior uncertainty about prefix-versus-suffix framing for this pinned candidate.

A small Android-independent `NllbSequenceFraming` helper and unit tests now encode that ordering. The helper accepts token IDs that must already have been resolved by a compatible tokenizer; it does not tokenize text, parse `tokenizer.json`, resolve language IDs, produce attention masks, or execute ONNX. The numeric IDs in tests are fixtures for ordering only and are not a claim that the Android app has a working tokenizer. Golden tokenization tests against the exact 17.3 MB tokenizer file and the upstream implementation remain a release gate.

References:
- [Pinned Xenova tokenizer config at revision 261c31d1](https://huggingface.co/Xenova/nllb-200-distilled-600M/blob/261c31d1a5732c67cdd16d80e8d6088507c7ccea/tokenizer_config.json)
- [Mobile candidate model card](https://huggingface.co/boat1603/nllb-200-distilled-600M-mobile)
- [Hugging Face NLLB tokenizer behavior](https://huggingface.co/docs/transformers/v5.6.2/en/model_doc/nllb)


### Tokenizer artifact identity check (2026-12-08)

The candidate manifest's `tokenizer.json` entry was cross-checked against the published mobile model card's mirrored-file table: 17,331,224 bytes and SHA-256 `8ac789ad7dabea44d41537822d48c516ba358374c51813e2cba78c006e150c94`. The values match exactly. A unit test now pins both values so an accidental metadata change is detected. This establishes file identity against the published checksum, not tokenizer execution correctness; the app still has no tokenizer runtime or end-to-end golden tokenization test.

Source: [mobile candidate model card and mirrored checksums](https://huggingface.co/boat1603/nllb-200-distilled-600M-mobile).


### NLLB language-token IDs pinned (2026-12-08)

For the checksum-pinned tokenizer vocabulary, the NLLB language special-token mapping is `acm_Arab = 256003` and `pes_Arab = 256053`; EOS is `2` and PAD is `1`. The Android-independent framing helper now records these IDs and unit tests assert them. These are vocabulary IDs, not proof that the app can tokenize strings: the tokenizer.json parser/runtime, SentencePiece/BPE pre-tokenization behavior, attention masks, and end-to-end reference token IDs are still not implemented or validated.

Sources:
- [NLLB tokenizer vocabulary special-token mapping](https://huggingface.co/Xenova/nllb-200-distilled-600M/discussions/3/files)
- [NLLB tokenizer framing configuration pinned to Xenova revision](https://huggingface.co/Xenova/nllb-200-distilled-600M/blob/261c31d1a5732c67cdd16d80e8d6088507c7ccea/tokenizer_config.json)


The framing helper also exposes direction-aware language-token routing: Iraqi-to-Persian uses `acm_Arab` as source and `pes_Arab` as target; Persian-to-Iraqi reverses those IDs. Unit tests cover both directions. This only prevents a future integration from swapping the language IDs; it does not activate model inference.


### Encoder input row preparation

Added a small, tested single-example encoder-input builder. Given already-tokenized and NLLB-framed IDs, it right-pads to a caller-supplied sequence length with PAD ID 1 and creates the matching attention mask (1 for real tokens, 0 for padding). It rejects empty, negative, and overlength input. This is not a tokenizer, does not determine the model's actual runtime sequence limit, and does not create ONNX tensors; the limit must be read/validated against the exact graph and device implementation before use.


### Direction-safe sequence framing

The framing helper now provides direction-aware entry points that choose the source and target language IDs internally, then add the pinned EOS token. Tests cover both Iraqi-to-Persian and Persian-to-Iraqi source and target sequences. Callers no longer need to manually pass language-token IDs for this framing step. Text tokenization and decoder generation remain unimplemented.


## Vocabulary-bound checks for encoder inputs (2026-12-08)

The pinned NLLB candidate configuration declares a vocabulary size of 256,206. The Android-side encoder input builder now defaults to this bound and rejects any input token ID or padding ID outside the half-open range [0, 256206). This catches invalid IDs before tensor creation. Unit tests cover an out-of-range content ID and an out-of-range PAD ID.

This is a defensive input check only. It does not prove that IDs emitted by a tokenizer are semantically correct, that the tokenizer is implemented, or that the encoder graph accepts the resulting tensors. The real tokenizer and ONNX runtime remain unintegrated.


## Sequence framing limits (2026-12-08)

The pinned NLLB tokenizer metadata declares a maximum input length of 1,024 tokens. The sequence-framing helper now rejects language, EOS, or content IDs outside the pinned 256,206-entry vocabulary and rejects framed sequences longer than 1,024 IDs. Tests cover invalid language/EOS/content IDs, the exact 1,024-token boundary, and overflow. This protects the pre-tokenizer boundary only; real tokenization and ONNX execution remain unimplemented.


## Direction-safe encoder row builder (2026-12-08)

A convenience entry point now accepts already-tokenized source content IDs plus the translation direction, applies the pinned source-language prefix and EOS framing, and builds the padded encoder row with its attention mask. Tests assert Iraqi-to-Persian and Persian-to-Iraqi prefixes, masks, and maximum-length rejection. This reduces the chance that a future caller swaps language IDs when constructing encoder input. It still requires IDs from a real tokenizer; no tokenizer implementation, ONNX tensor creation, or inference has been added.


## Android tokenizer runtime decision (2026-12-08)

The official Hugging Face Tokenizers project documents a Rust implementation and Apache-2.0 licensing for its core repository. Its current repository describes Java/C bindings as planned rather than an official supported binding. A third-party Android JNI example (HFTA) demonstrates that a Rust-to-Java wrapper can load tokenizer.json, but its repository-level licence was not confirmed in this review, so its code and prebuilt native library are not adopted.

Decision: do not add an unverified third-party AAR/JNI binary or hand-write a partial NLLB tokenizer. The preferred investigation path is to build a small, project-owned JNI bridge against the licensed upstream Rust core, after verifying the exact crate revision, all transitive dependency licences, Android NDK/API 24 compatibility, and required ABIs. The bridge must load the exact tokenizer.json locally and expose encode/decode plus special-token metadata. Before enabling it, add golden parity fixtures generated by the pinned upstream tokenizer for Iraqi Arabic and Persian examples, covering normalization, whitespace, punctuation, Unicode forms, special-token placement, truncation, and decode round trips. No tokenizer runtime or JNI library is integrated yet.

References: https://github.com/huggingface/tokenizers (Apache-2.0 core; current binding status); https://github.com/jawrainey/hfta (third-party Android JNI reference, licence not confirmed in this review).


## Encoder maximum-length ceiling (2026-12-08)

A follow-up review found that the generic encoder-row builder accepted a caller-supplied padded length greater than the pinned tokenizer maximum, even though direction-safe framing already enforced the 1,024-token sequence cap. The builder now also rejects configured maximum lengths above 1,024, with a regression test. This prevents callers from accidentally allocating an input shape beyond the candidate's declared limit. It remains input preparation only, not a tokenizer or ONNX implementation.


## Decoder start-language selection (2026-12-08)

The sequence helper now exposes the initial decoder token for each translation direction: the requested target-language token (Persian for Iraqi-to-Persian, Iraqi for Persian-to-Iraqi). A unit test checks both routes. This only records the expected generation prefix; no decoder tensors, KV-cache loop, ONNX session, or generated-token decoding is implemented.


## Bounded generation stop policy (2026-12-08)

A pure Kotlin helper, `NllbGenerationStopPolicy`, now defines two decoder-loop
termination conditions for a future integration: stop when the newly produced
ID equals the pinned EOS token, or when the count of newly generated tokens
reaches a positive configured budget. It rejects out-of-vocabulary token IDs,
invalid EOS IDs, non-positive counts, and non-positive budgets. Unit tests cover
EOS termination, continuation below the limit, exact-limit termination, and
invalid arguments.

This helper is deliberately not wired into the app and does not implement
sampling/greedy selection, ONNX calls, KV-cache updates, tokenizer decoding,
streaming, or cancellation. The eventual inference loop must count generated
tokens consistently and call this policy after each decoder output; graph-level
integration tests remain required before any neural translation claim.



## Official Rust tokenizer integration checkpoint (2026-12-08)

A fresh review of the upstream Hugging Face Tokenizers repository confirms
that the Rust core is licensed Apache-2.0. The current Cargo manifest identifies
the package as a Rust library; it does not provide an official Android JNI
wrapper that can simply be added as a Kotlin dependency. The current main-branch
manifest is also a 1.0.0 release-candidate development version using Rust
edition 2024, so it must not be treated as a stable, prebuilt Android artifact.

Decision remains to avoid a third-party JNI binary whose provenance or licence
is unclear. The next implementation should be a minimal project-owned JNI
adapter around a specifically pinned upstream Rust release, with network
features disabled and tokenizer files loaded only from app-private local
storage. Pinning the Rust crate alone is insufficient: record and audit the
full Cargo.lock dependency graph and licences, compiler/toolchain versions,
NDK version, Android ABIs, and resulting native-library sizes.

Before adding the bridge to the production app, build it as an isolated
instrumentation-test module and prove all of the following:
- native library builds for each ABI the app intends to support, including
  the ABI used by the minimum-API test device;
- the library loads on Android API 24 without network access;
- the exact pinned 17,331,224-byte tokenizer.json is parsed successfully;
- encode results match golden token IDs from the pinned upstream reference
  for both Iraqi Arabic and Persian, including punctuation, diacritics,
  whitespace, Unicode normalization, and unknown/rare characters;
- language special tokens are applied exactly once (the existing Kotlin
  framing helper adds source/target language prefixes and EOS, so the JNI
  boundary must not silently add a second copy);
- decode round trips and truncation behavior match the reference implementation;
- cancellation, malformed input, and native allocation failures return safe
  errors rather than crashing the Activity.

The official Rust crate's Apache-2.0 licence does not change the NLLB model's
CC-BY-NC-4.0 licence. Tokenizer software licensing and model-weight licensing
are separate release checks. No JNI bridge, Rust dependency, tokenizer runtime,
or neural inference is added by this checkpoint.

References:
- [Official Hugging Face Tokenizers repository and Cargo manifest](https://github.com/huggingface/tokenizers)
- [Hugging Face Tokenizers Rust guide](https://huggingface.co/docs/tokenizers/main/getting-started/rust)
- [Pinned mobile NLLB candidate and tokenizer checksum](https://huggingface.co/boat1603/nllb-200-distilled-600M-mobile)

## ONNX Runtime package decision notes (2026-12-08)

A fresh check of the official deployment and compatibility documentation adds several constraints to the runtime selection:

- The official mobile guide identifies `onnxruntime-android` as the Android Java/C/C++ package. It contains the full operator set, runs on CPU by default, and also offers NNAPI and XNNPACK execution providers. The guide recommends starting with CPU for quantized models; accelerator performance is device- and model-specific. A successful dependency resolution is not a model-compatibility test.
- The current compatibility page says Android API 28 is tested and API 21+ may be compatible. It does not certify every artifact/version/ABI combination. The app's minSdk 24 must therefore be verified on an API 24 emulator/device before release.
- The Android NNAPI provider requires Android 8.1 (API 27) or newer, with Android 9+ recommended. It cannot be the only inference path while the app supports API 24.
- The Android build guide warns that R8-minimized applications currently need the keep rule `-keep class ai.onnxruntime.** { *; }` to avoid runtime crashes. If ONNX Runtime is added, verify the rule in a minified build.
- Maven Central currently lists `com.microsoft.onnxruntime:onnxruntime-android:1.32.0` with MIT metadata. This is a candidate full-runtime version, not a dependency approved or added to this app.
- Maven Central also lists `onnxruntime-mobile:1.18.0`, a smaller runtime with a reduced operator/type set that requires the model to be converted to ORT format. It is not a drop-in replacement for the existing ONNX graphs. Do not select it until the exact encoder/decoder model is converted and operator coverage is verified.

### Updated implementation status

The app now includes the full `onnxruntime-android:1.32.0` AAR and a small
`OnnxModelSession` helper. A GitHub Actions build for the dependency-only
checkpoint completed successfully and produced the debug artifact. This proves
Gradle resolution and compilation for that checkpoint; it does not prove
loading on API 24, R8/minified runtime behavior, or compatibility with the
candidate translation graphs.

Next, verify the helper and a tiny known-good graph on API 24 and a current
Android API, then inspect the exact candidate encoder/decoder graphs and
external weights. Keep CPU as the baseline and treat NNAPI as an optional
optimization only for supported devices. The phrasebook remains active until
tokenizer, graph, decoding, licensing, and device-quality release gates pass.

References:
- [ONNX Runtime mobile deployment](https://onnxruntime.ai/docs/tutorials/mobile/)
- [ONNX Runtime compatibility matrix](https://onnxruntime.ai/docs/reference/compatibility.html)
- [ONNX Runtime Android build and R8 notes](https://onnxruntime.ai/docs/build/android.html)
- [NNAPI requirements](https://onnxruntime.ai/docs/execution-providers/NNAPI-ExecutionProvider.html)
- [ONNX Runtime Android 1.32.0 artifact metadata](https://central.sonatype.com/artifact/com.microsoft.onnxruntime/onnxruntime-android)
- [ONNX Runtime Mobile 1.18.0 artifact metadata](https://central.sonatype.com/artifact/com.microsoft.onnxruntime/onnxruntime-mobile)



## ONNX Runtime loading prototype (2026-12-08)

The app Gradle module now includes the pinned
`com.microsoft.onnxruntime:onnxruntime-android:1.32.0` dependency. A small
`OnnxModelSession` helper opens a local ONNX graph with
`OrtEnvironment`/ `OrtSession` and closes the session safely. This enables
the next compatibility build to verify that the Android AAR resolves and that
the Kotlin API compiles.

This is deliberately not wired into `OfflineTranslationEngine` or the Activity.
It does not tokenize text, create model tensors, run the NLLB encoder/decoder,
apply KV-cache updates, decode generated IDs, or translate. No model files are
bundled, downloaded, or enabled. The NLLB candidate's non-commercial licence
and API 24/device compatibility remain unresolved release gates. The next
verification is the Android CI build; after that, a real model-session smoke
test still requires a legally cleared model package and an Android device.


## Alternative model candidate: M2M100 418M INT8 (2026-12-08)

A more promising public-distribution candidate was identified for evaluation:
`kein5/m2m100_418M-onnx-int8`, converted from Meta's
`facebook/m2m100_418M`. The source model is MIT-licensed and lists Arabic
(`ar`) and Persian (`fa`) among its supported languages. This is standard
Arabic coverage, not evidence of Iraqi-colloquial quality.

The conversion repository states that it is an unofficial third-party ONNX
export, not made or endorsed by Meta. It reports MIT licensing inherited from
the source model, provides a LICENSE file, and describes an encoder graph plus
a merged decoder graph using `use_cache_branch`. It also states that
`tokenizer.json` and `vocab.json` preserve the source model token IDs.

Published file metadata (must still be independently re-downloaded and
SHA-256 verified before use):

| File | Bytes | SHA-256 |
|---|---:|---|
| decoder_model_merged_quantized.onnx | 204415021 | 6b2dedcb10e06a2d5217ab42f521e751ded0a25dab3dcea8c469712409e629ce |
| encoder_model_quantized.onnx | 152962633 | 10682bd44f3f3712e07d132d8f419812da9d71dfed1983db1144300b3e8ac7be |
| tokenizer.json | 14694138 | 8829d6a6593a07e732769df78393f8724edbcd401a091afa8ae58944fffc91f6 |
| vocab.json | 2458026 | 732227c79c616054e3111ac02aeac8fd134502c0a83a26f84c95ccd9bfc1f68a |
| vocabulary.data | 131186688 | 9b005d492b924caa229f01b946a396453da0c18a3a0177957d781a49077ba5a1 |

Total published package size: 505,716,506 bytes (about 482 MiB, before staging
space and filesystem overhead).

### Why this candidate is not yet activated

- The conversion repository's exact commit/revision must be pinned before
  downloading any files; the source model commit alone does not pin the ONNX
  conversion.
- The model's actual ONNX input/output tensor names, shapes, cache tensors,
  and required operators must be inspected from these exact graphs.
- A compatible tokenizer runtime for the Android app is still missing.
  The published tokenizer JSON needs golden token-ID parity tests on Android.
- M2M100 uses source-language selection and a forced target-language BOS token;
  this differs from the existing NLLB-specific language-token helpers. Do not
  reuse NLLB framing or decoder contracts.
- The ONNX session helper added to the app only opens a graph. It does not yet
  create encoder/decoder tensors or perform autoregressive generation.
- Arabic support does not prove Iraqi dialect quality. Evaluate Baghdad,
  Karbala, Najaf, and southern Iraqi speech/text with reviewed examples before
  making dialect claims.

Decision: promote this as the leading licence-compatible research candidate,
but do not download it into the app, change the active translation engine, or
claim neural translation until revision pinning, Android tokenizer parity,
graph inspection, decoder-loop tests, and device benchmarks pass.

References:
- https://huggingface.co/facebook/m2m100_418M
- https://huggingface.co/kein5/m2m100_418M-onnx-int8


## Android tokenizer implementation checkpoint (2026-12-08)

The official Hugging Face Tokenizers documentation describes the tokenizer pipeline and
loading a serialized `tokenizer.json`, but its current binding roadmap does not provide
a supported first-party Java/Android API. A community Android reference project,
HFTA, demonstrates building Rust Tokenizers into a shared library and calling it through
JNI, including on-device instrumentation tests. This is a credible technical direction
for a tokenizer prototype, not yet an approved dependency: its repository is a small
reference implementation, and this review has not established a redistributable licence,
a stable published artifact, ABI coverage for this app, or parity with this candidate's
exact tokenizer configuration.

Decision:
- Do not add HFTA as an app dependency or copy its native code until its complete source
  licence and dependency licences are verified and its Rust/NDK build is reproducible.
- Prototype the exact pinned `tokenizer.json` against a host reference implementation,
  then create golden Iraqi/Persian strings with expected token IDs and decoded output.
- Only after that, build the JNI tokenizer for the app's supported ABIs and compare every
  golden case on Android. A tokenizer that loads but emits different IDs is a hard failure.
- Keep special-language-token framing separate from tokenization and retain the phrasebook
  fallback until end-to-end ONNX decoding is tested.

References:
- [Hugging Face Tokenizers documentation](https://huggingface.co/docs/tokenizers/index)
- [Hugging Face Tokenizers binding status](https://github.com/huggingface/tokenizers)
- [HFTA Android Rust/JNI reference implementation](https://github.com/jawrainey/hfta)


## Additional licence-compatible candidate: SMaLL-100 INT8 ONNX (2026-12-08)

A second candidate is `PEWTER/small100-onnx-int8`, a community ONNX export of
`alirezamsh/small100`. The Hub model card declares Apache-2.0 and describes
separate encoder and decoder graphs plus a Hugging Face `tokenizer.json`.
Its documented encoder input framing is
`[target_language_id, ...sentencepiece_ids, eos=2]`; generation starts from
`eos=2` and greedily decodes. This is not the M2M100 framing and must not
reuse any NLLB helper or assume the standard M2M100 decoder-start convention.

The Hub file pages identify the following at immutable repository revision
`4bdedf1a5538fb66be850fd1e0f35cdee8ab60b8`:
- `encoder.onnx`: 287 MB; SHA-256
  `f6894b88890bb324e34bdca0d0064f3b7a85c72e50c374f33aad582b1a7fabcd`.
- `decoder.onnx`: 317,356,857 bytes; SHA-256
  `4fcd300ea22e51df57413952cfdda64f0cb9461227082240bc225f568554d02d`.
- `tokenizer.json`: present in the repository at the pinned revision; its
  exact size and checksum still need independent retrieval and verification.

This candidate is promising for a reproducible mobile prototype because the
model card declares Apache-2.0 and gives a simple non-merged graph contract.
However, its 600+ MB graph footprint, Android peak memory, exact tokenizer
parity, output quality for Iraqi colloquial Arabic, and actual API 24 device
compatibility are unverified. Standard Arabic/Persian language support is not
evidence of Iraqi dialect competence. Do not bundle it or enable it in the UI
until checksums, graph metadata, tokenizer golden vectors, device benchmarks,
and human-reviewed Iraqi↔Persian evaluation pass.

References:
- [SMaLL-100 ONNX model card](https://huggingface.co/PEWTER/small100-onnx-int8)
- [Pinned repository README](https://huggingface.co/PEWTER/small100-onnx-int8/blob/4bdedf1a5538fb66be850fd1e0f35cdee8ab60b8/README.md)
- [Encoder file metadata](https://huggingface.co/PEWTER/small100-onnx-int8/blob/66492f1542f88958c9cc397e64588911b7cc95a5/encoder.onnx)
- [Decoder file metadata](https://huggingface.co/PEWTER/small100-onnx-int8/blob/23b7908efbdabfd18dc85bc4a27c55bd75a9de64/decoder.onnx)

## HFTA licence gate

The HFTA Android Rust/JNI reference repository was inspected at commit
`203631ff3cbcac8adb77b3dc8f8a9a06a6153022`. Its root listing and Rust crate
listing did not expose a LICENSE file, and the GitHub repository API did not
report a declared SPDX licence. Therefore its redistributable licence is not
established by this review. Do not copy its implementation or bundle a
derivative until the author confirms the licence and all native dependency
licences are checked.


## SMaLL-100 Android tokenizer prototype (2026-12-09)

The project now has a second model-specific integration track for the
community SMaLL-100 INT8 ONNX export at
`casawolice/small100-onnx`, pinned to repository revision
`a0d8498bbf489866eeff5e53b53f6997d2b299db`. Its model card declares MIT,
and the base model is SMaLL-100. The export's published deployment set is
approximately 609 MB and consists of the encoder graph, merged decoder graph,
`tokenizer.json`, and `lang_tokens.json`. This is a candidate, not an
approved or bundled model package.

The upstream Android sample uses ONNX Runtime and DJL, but DJL's latest
published Android native tokenizer library is not 16 KB page-size aligned.
Rather than ship a known-incompatible native library, the app now uses a
model-specific pure-JVM Kotlin BPE tokenizer. It reads `vocab`, `merges`, and
special-token metadata from the exact local `tokenizer.json` using Gson; it
performs NFKC normalization, metaspace word-boundary handling, ranked BPE
merges, unknown-token fusion, and special-token-aware decoding. It does not
fetch model files or load native tokenizer code. The tokenizer deliberately
rejects unexpected tokenizer structures instead of silently guessing.

The app also now contains a separately tested SMaLL-100 sequence-framing
contract. Important differences from NLLB:
- Source text is tokenized with the model's tokenizer, which is expected to
  append EOS (ID 2).
- The **target** language token is prepended to the encoder input.
- Arabic target token ID is 128006; Persian target token ID is 128025.
- Decoder start and EOS IDs are both 2.
- These IDs and rules are SMaLL-100-specific and must never be reused by NLLB.

The pure-Kotlin tokenizer currently has synthetic fixture tests for merge
ordering, full-width punctuation/whitespace handling, unknown-token fusion,
decoding, and input length rejection. It has not yet passed golden token-ID parity against the
pinned upstream `tokenizer.json` on a real device. The upstream Android sample
is still labelled a reference implementation, not a device-verified Android
release. Removing DJL's native tokenizer avoids its known 16 KB page-size
alignment blocker, but the complete APK must still be scanned for native
library alignment before public distribution.
The model's 609 MB storage footprint, peak memory, graph input/output names,
decoder KV-cache handling, ABI support, and minimum API 24 behaviour remain
unverified on physical devices.

Do not switch the UI to this backend and do not claim neural translation until
the full encoder + merged-decoder loop, resource lifecycle, cancellation,
golden tokenizer parity, device tests, and dialect-specific human evaluation
have passed.

References:
- [Pinned SMaLL-100 model and Android reference](https://huggingface.co/casawolice/small100-onnx/tree/a0d8498bbf489866eeff5e53b53f6997d2b299db)
- [Pinned Android translator reference](https://huggingface.co/casawolice/small100-onnx/blob/a0d8498bbf489866eeff5e53b53f6997d2b299db/examples/android/Small100Translator.kt)
- [Pinned SMaLL-100 sequence recipe](https://huggingface.co/casawolice/small100-onnx/blob/a0d8498bbf489866eeff5e53b53f6997d2b299db/USAGE.md)
- [SMaLL-100 model card and tokenizer contract](https://huggingface.co/casawolice/small100-onnx)
- [SMaLL-100 pure-Dart BPE reference](https://huggingface.co/casawolice/small100-onnx/blob/main/examples/flutter/bpe_tokenizer.dart)
- [SMaLL-100 language-token map](https://huggingface.co/casawolice/small100-onnx/blob/main/lang_tokens.json)
- [DJL 16 KB page-size issue (reason for avoiding its native tokenizer)](https://github.com/deepjavalibrary/djl/issues/3815)

## Corrected runtime status (2026-12-09)

The ONNX Runtime Android dependency is already included in the app at
`1.32.0`; earlier text in this document saying it was not included is
historical and superseded by the dependency commit. The earlier DJL tokenizer binding was removed after compile-time and native
alignment issues were identified. The app now uses Gson plus the pure-Kotlin
BPE tokenizer prototype instead. Both are infrastructure dependencies:
there are still no neural model weights in the APK, no complete inference
engine connected to the UI, and the phrasebook remains the only active
translation backend.


## Tokenizer implementation correction and CI follow-up (2026-12-09)

The first pure-Kotlin tokenizer build exposed one incorrect synthetic test
expectation: the leading metaspace token is a known vocabulary token, so an
unknown word with two adjacent unknown characters still produces the leading
metaspace ID before the fused unknown ID. The test now checks that behaviour.
The implementation's normalization was also narrowed to the exact full-width
punctuation substitutions used by the SMaLL-100 reference tokenizer rather
than applying broad Unicode NFKC folding to every input character.

The upstream reference describes the fast tokenizer as BPE over the model's
vocabulary and merge ranks, with metaspace conversion and unknown-token fusion.
It also states that the target language token is prepended by app code and the
tokenizer post-processor appends EOS. The app's tokenizer adapter and framing
helper follow that split. This is still a local implementation prototype:
synthetic tests are not a substitute for golden token-ID comparisons against
the exact pinned tokenizer file, particularly for Arabic and Persian inputs.

The DJL native tokenizer dependency has been removed. Gson is used only to
parse the model's local `tokenizer.json`; no tokenizer native library is
packaged. ONNX Runtime remains an infrastructure dependency. No model weights
are bundled, and the tokenizer is not connected to the active phrasebook
translation engine.

References:
- [SMaLL-100 tokenizer implementation notes](https://huggingface.co/casawolice/small100-onnx)
- [Pinned pure-Dart BPE reference implementation](https://huggingface.co/casawolice/small100-onnx/blob/main/examples/flutter/bpe_tokenizer.dart)
- [Pinned Android reference translator](https://huggingface.co/casawolice/small100-onnx/blob/main/examples/android/Small100Translator.kt)
- [SMaLL-100 language-token IDs](https://huggingface.co/casawolice/small100-onnx/blob/main/lang_tokens.json)

## Tokenizer vocabulary-integrity checks (2026-12-09)

The pure-Kotlin SMaLL-100 tokenizer loader now rejects duplicate vocabulary
IDs, an unknown-token ID that differs from the pinned model contract, and BPE
merge entries whose merged token is absent from the vocabulary. These checks
prevent malformed or mismatched tokenizer files from being accepted as valid.
Synthetic unit tests cover each rejection path. They do not establish token
parity with the upstream tokenizer; golden Arabic/Persian vectors and device
verification remain mandatory before model inference can be enabled.


## Greedy decoder helper checkpoint (2026-12-09)

A pure Kotlin `Small100GreedyTokenSelector` helper now selects the highest finite logit
at the final sequence position of a flattened single-batch logits array. It validates
tensor dimensions and forbidden token IDs, skips non-finite scores, and resolves ties
deterministically in favor of the lower token ID. Unit tests cover these cases.

This is only a tested utility for a future decoder loop. It does not create ONNX tensors,
run either graph, maintain key/value caches, apply language-specific generation rules,
or translate text. It is not connected to the app's active translation engine.


## Decoder graph name-contract checkpoint (2026-12-09)

The app now has a name-level contract for the pinned SMaLL-100 merged decoder: its four fixed inputs, four key/value cache inputs and outputs for each of three decoder layers, and the logits output. `OnnxModelSession.validateSmall100DecoderGraph()` can compare a loaded session's actual input/output names against this contract before any inference is attempted. Unit tests cover the expected name counts and missing required names.

This is deliberately only a metadata preflight. Tensor element types, dynamic dimensions, initial empty-cache tensor shapes, cache update ownership, and an end-to-end encoder/decoder run remain unverified. Do not treat name validation as a successful model load or translation.

## SMaLL-100 tokenizer reference audit (2026-12-09)

The SMaLL-100 candidate is based on the Hugging Face repository
[`casawolice/small100-onnx`](https://huggingface.co/casawolice/small100-onnx).
The model package revision remains pinned separately from the reference-code
revision. The model card identifies the universal runtime files as the two
ONNX graphs, `tokenizer.json`, and `lang_tokens.json`; the target-language
token ID is prepended to the source sequence, and generation starts from
token ID 2. Arabic and Persian language IDs are 128006 and 128025,
respectively. The candidate uses a 3-layer decoder, 16 attention heads,
head dimension 64, and vocabulary size 128112.

The upstream repository's later Flutter example adds a pure-Dart BPE
implementation described as verified against the Python `tokenizers`
output and used in a production translator. Its Android Kotlin example is
explicitly a reference implementation, not a production-verified Android
integration. This distinction matters: the upstream Flutter implementation
is useful as an algorithmic cross-check, but it does not certify this app's
independent pure-Kotlin port or Android ONNX inference path.

The app's current `Small100Tokenizer` parses the pinned BPE vocabulary and
merge list, handles the Metaspace prefix, applies the documented punctuation
mapping, fuses adjacent unknown pieces, appends EOS, and decodes by removing
special tokens and restoring spaces. Its tests currently use synthetic
tokenizer JSON. They verify parser and algorithm invariants, not token-ID
parity on the real 5.81 MB tokenizer file. No golden Arabic/Persian token
vectors have yet been generated by an authoritative upstream tokenizer
runtime. This remains a hard gate; do not enable inference or claim tokenizer
compatibility until exact vectors pass in both languages and representative
Unicode/punctuation cases.

### Next verification sequence

1. Obtain reference encodings and decoded outputs from the pinned upstream
   tokenizer for a small fixed corpus containing Iraqi Arabic, Persian,
   mixed punctuation, multiple whitespace forms, and unknown/special tokens.
2. Check those exact vectors into app test resources with source revision and
   generation method recorded; test the Kotlin tokenizer against them.
3. Validate the real tokenizer file's post-processing and special-token
   configuration rather than relying only on synthetic fixtures.
4. Load the exact encoder and merged decoder on Android CPU, inspect actual
   tensor names, element types, and dimensions, and verify cache input/output
   semantics before constructing inference tensors.
5. Only after these checks, implement the encoder/decoder loop with bounded
   generation, cancellation, and explicit tensor/session cleanup.

References:
- [Pinned SMaLL-100 model repository](https://huggingface.co/casawolice/small100-onnx/tree/a0d8498bbf489866eeff5e53b53f6997d2b299db)
- [Upstream pure-Dart tokenizer and translator reference commit](https://huggingface.co/casawolice/small100-onnx/commit/0f6cfddc901273d71510f792f24bdfe5af2d2e6d)
- [Upstream model card and platform status](https://huggingface.co/casawolice/small100-onnx)

## Upstream decoder-loop and cache-layout audit (2026-12-09)

The pinned repository's production-verified Flutter reference provides a more
specific decoder-loop recipe than the graph-name list alone:

- The initial empty key/value cache tensors are Float32 with shape
  `[1, 16, 0, 64]` for each of the 3 decoder layers and both decoder/encoder
  attention caches.
- The first merged-decoder call uses `use_cache_branch=false` and the decoder
  start token ID 2. Later calls use `true`, pass the previous decoder cache,
  and retain the encoder cache produced by the first call.
- The decoder emits logits shaped as a sequence/vocabulary tensor; greedy
  selection reads the final sequence position and suppresses PAD ID 1.
- The reference explicitly releases step tensors, output tensors not retained
  as caches, replaced cache tensors, and the final caches/encoder tensors.
  This ownership pattern must be translated carefully to ONNX Runtime Java;
  retaining every result or closing a cache before its replacement is safe
  would cause memory growth or invalid native handles.

The reference tokenizer's `encode` returns subword IDs only; its translator
adds the target-language token at the front and EOS at the end. In this app,
`Small100Tokenizer.encode` appends EOS itself, while
`Small100SequenceFraming.frameEncoderInput` prepends the target token.
The resulting encoder sequence has the same intended order and must not
receive a second EOS in any future inference adapter.

The app's greedy selector now always suppresses the pinned PAD token even if
its score is the largest. A regression test covers this behavior. Other
generation rules, including EOS stopping, maximum output length, and
cancellation, remain responsibilities of the future inference loop.

These details are taken from the upstream reference implementation and are
not yet validated against the actual loaded Android ONNX graph's tensor
metadata. Before inference, confirm the real graph's tensor types/shapes and
that Java ONNX Runtime returns outputs with the expected layout. Do not copy
the Flutter native-resource lifecycle mechanically; verify Java API ownership
and close semantics for the exact ONNX Runtime version used by this app.

References:
- [Pinned SMaLL-100 Flutter translator reference](https://huggingface.co/casawolice/small100-onnx/blob/0f6cfddc901273d71510f792f24bdfe5af2d2e6d/examples/flutter/small100_translator.dart)
- [Pinned SMaLL-100 pure-Dart BPE reference](https://huggingface.co/casawolice/small100-onnx/blob/0f6cfddc901273d71510f792f24bdfe5af2d2e6d/examples/flutter/bpe_tokenizer.dart)


## Runtime tensor-metadata inspection (2026-12-09)

The ONNX session wrapper now exposes immutable snapshots of each loaded graph input/output tensor's Java element type, ONNX element type, and declared shape. This uses ONNX Runtime's `NodeInfo.getInfo()` and `TensorInfo` metadata rather than assuming tensor dimensions from a model-card example. Non-tensor graph nodes are rejected by this inspection helper.

This is an inspection primitive only: no actual SMaLL-100 graph has yet been opened from the candidate package on Android, so no tensor metadata has been observed or certified. The next step is to run it against the exact pinned encoder and decoder files and record the real dimensions, symbolic dimensions, and element types before implementing tensor creation or KV-cache updates.

References: [ONNX Runtime NodeInfo API](https://onnxruntime.ai/docs/api/java/ai/onnxruntime/NodeInfo.html), [TensorInfo API](https://onnxruntime.ai/docs/api/java/ai/onnxruntime/TensorInfo.html), and [Java inference guide](https://onnxruntime.ai/docs/get-started/with-java.html). The Java guide also documents that inference results own child values and should be closed to prevent native-resource leaks.


## Fast-path model decision: SMaLL-100 ONNX (2026-12-09)

The current fastest practical offline candidate is the pinned SMaLL-100 ONNX export at `casawolice/small100-onnx`, revision `a0d8498bbf489866eeff5e53b53f6997d2b299db`. Its model card declares MIT licensing and lists Arabic (`ar`) and Persian (`fa`) among 100 languages. The four files required by the cross-platform runtime are `onnx/encoder_model.onnx`, `onnx/decoder_model_merged.onnx`, `tokenizer.json`, and `lang_tokens.json`; the two int8 ONNX graphs total roughly 609 MB before the tokenizer and language map. This is materially smaller and more suitable for a mobile offline prototype than the earlier NLLB candidate, whose non-commercial licence blocks the intended unrestricted distribution.

The model's documented decoder contract is three decoder layers, 16 attention heads, head dimension 64, hidden dimension 1024, vocabulary 128112, decoder start/EOS 2 and PAD 1. Its merged decoder uses the standard named KV-cache inputs/outputs and starts with empty cache tensors of shape `[1,16,0,64]`. The target-language token is prepended to the encoder source sequence; it is not supplied as a forced BOS token. The upstream Android Kotlin sample is explicitly a reference implementation rather than a wired/verified Android build; the upstream Flutter implementation is described as production-verified, but that does not prove this app's Kotlin/ONNX integration or this model's Iraqi dialect quality.

**Decision:** use this pinned SMaLL-100 export as the primary integration candidate and stop spending time on the NLLB package for the first usable neural prototype. Do not claim Iraqi colloquial quality merely because the model supports generic Arabic and Persian. The current Kotlin tokenizer is a prototype with synthetic tests only; exact Arabic/Persian golden-token parity remains required. The model weights are not in the repository or APK, the app's six-file NLLB importer does not yet stage the four SMaLL-100 files, and no complete ONNX inference loop is connected. Therefore the phrasebook remains active until the new package path, graph tensor metadata, inference lifecycle, and on-device translation tests pass.

References:
- [Pinned SMaLL-100 ONNX model card and file list](https://huggingface.co/casawolice/small100-onnx/tree/a0d8498bbf489866eeff5e53b53f6997d2b299db)
- [Model usage and KV-cache recipe](https://huggingface.co/casawolice/small100-onnx/blob/a0d8498bbf489866eeff5e53b53f6997d2b299db/USAGE.md)
- [Android Kotlin reference implementation](https://huggingface.co/casawolice/small100-onnx/blob/a0d8498bbf489866eeff5e53b53f6997d2b299db/examples/android/Small100Translator.kt)
- [Flutter implementation and resource lifecycle reference](https://huggingface.co/casawolice/small100-onnx/blob/a0d8498bbf489866eeff5e53b53f6997d2b299db/examples/flutter/small100_translator.dart)


## SMaLL-100 four-file package contract (2026-12-09)

The app now has a candidate metadata object, `Small100ModelPackage`, for the exact upstream revision `a0d8498bbf489866eeff5e53b53f6997d2b299db`. It identifies the four platform-independent deployment files, the approximate 609 MB graph set, MIT licence label, and Arabic/Persian target-language IDs (`ar` = 128006, `fa` = 128025). Unit tests verify the revision, filenames, language IDs, and rejection of the legacy NLLB filename set.

This change does **not** make the model installable or executable. A local SMaLL-100 folder picker and transactional candidate importer are now present. Exact file sizes and SHA-256 values have not yet been independently pinned in the app, and no model artifacts are activated. The Android reference example in the model repository is marked as a reference implementation, not a production-wired Android integration. Keep the phrasebook as the active fallback until the separate SMaLL-100 importer, verified hashes, actual graph metadata checks, tokenizer golden-vector parity, decoder loop, and device benchmarks all pass.

The metadata now records the exact upstream relative paths separately from the flat names used by the app-private package: `onnx/encoder_model.onnx` → `encoder_model.onnx`, `onnx/decoder_model_merged.onnx` → `decoder_model_merged.onnx`, while `tokenizer.json` and `lang_tokens.json` stay at the repository root. This is a path-mapping contract and unit-tested, not yet an importer or downloader.

Upstream references:
- [Pinned SMaLL-100 ONNX model card](https://huggingface.co/casawolice/small100-onnx/tree/a0d8498bbf489866eeff5e53b53f6997d2b299db)
- [Pinned universal usage recipe](https://huggingface.co/casawolice/small100-onnx/blob/a0d8498bbf489866eeff5e53b53f6997d2b299db/USAGE.md)


### Local package structural preflight (implemented, not activation)

`Small100PackagePreflight.inspect(directory)` checks that all four expected files are present and non-empty, that `lang_tokens.json` contains the pinned Arabic/Persian language IDs and special-token IDs, and that `tokenizer.json` declares a BPE vocabulary with the expected size and unique in-range IDs. Unit tests cover missing files and mismatched metadata.

This is only a structural preflight. It does **not** verify SHA-256 hashes, validate the ONNX protobuf graphs or external tensor data, activate a model, or run inference. The candidate's Android Kotlin sample is explicitly a reference implementation rather than a verified Android build; its tokenizer path uses DJL. The app's pure-Kotlin tokenizer still requires parity tests against authoritative Arabic and Persian vectors before it can be trusted.


### Android folder import (implemented, candidate only)

The status screen now opens Android's Storage Access Framework folder picker. It locates the two ONNX graphs under the upstream `onnx/` folder and the two JSON files at the selected root, then copies the four files on a worker thread into an app-private staging directory. The importer enforces per-file and total size ceilings, supports cancellation, runs the structural preflight, and atomically replaces the previous candidate only after successful checks. Invalid or cancelled imports leave the previous candidate intact.

The imported directory is explicitly a **candidate**, not an active model. The import path does not yet verify pinned SHA-256 values, parse the ONNX protobuf graph and external tensor metadata, prove tokenizer parity, or run inference. No network permission or network download is added.


### Local import SHA-256 copy verification (implemented, not upstream authentication)

During each local import, the app now computes SHA-256 while streaming each source file into the staging directory, then independently hashes the stored copy and requires the two values to match before accepting the candidate. The successful import result retains a per-file digest map for diagnostics. A unit test checks the known SHA-256 for a three-byte fixture and verifies that all four files receive a digest.

These are **locally computed copy-integrity hashes only**. They do not authenticate the files against Hugging Face or the pinned model revision because authoritative upstream SHA-256 values for the four exact revision files have not yet been established. The candidate must remain inactive until trusted expected hashes are independently obtained and compared.


## SMaLL-100 pinned package path and decoder contract clarification (2026-12-09)

The active candidate in the application is SMaLL-100 at
`casawolice/small100-onnx`, revision
`a0d8498bbf489866eeff5e53b53f6997d2b299db`. Its exact package paths are
`onnx/encoder_model.onnx`, `onnx/decoder_model_merged.onnx`,
`tokenizer.json`, and `lang_tokens.json`. The Android folder picker now
requires these exact relative paths; a same-named file in another folder is
not accepted.

The SMaLL-100 merged-decoder name contract in code expects the base inputs,
three layers of decoder/encoder key-value cache inputs, `use_cache_branch`,
`logits`, and the corresponding `present.*` cache outputs. The older
`next_token` description elsewhere in this document belongs to the separate
NLLB candidate audit and must not be applied to SMaLL-100. These name-level
contracts and unit tests still do not replace inspection of the actual pinned
ONNX files, tensor types/shapes, external-data references, or an Android CPU
inference test.

The local importer's SHA-256 values are calculated independently before and
after copying each file. They prove copy consistency only; they are not
upstream authenticity checks because trusted expected digests for this pinned
revision have not yet been established.


## SMaLL-100 tokenizer implementation cross-check (2026-12-09)

The Kotlin `Small100Tokenizer` was reviewed against the pinned repository's
`examples/flutter/bpe_tokenizer.dart` reference. The two implementations use
the same vocabulary/merge-rank BPE approach, prepend the Metaspace marker per
whitespace-delimited piece, apply the same explicit full-width punctuation map,
fuse adjacent unknown pieces, and skip special IDs while decoding. The Kotlin
API appends EOS inside `encode`; the Dart reference returns content IDs only
and its caller appends EOS before adding the target-language token. The Kotlin
sequence-framing helper therefore expects and validates the already-appended
EOS, and prepends the target-language token exactly once.

This source-level comparison is useful but is **not a tokenizer parity test**.
The current Kotlin tests use a small synthetic vocabulary and do not compare
real Persian or Arabic token IDs against Hugging Face `tokenizers` or the
reference implementation. The upstream model card reports fast-tokenizer
parity checks for Chinese, English, Japanese, and Korean; that statement does
not itself establish parity for Persian or Arabic. Keep neural inference
blocked until checked-in golden vectors from the exact pinned tokenizer are
compared on Android/JVM for both required languages, including punctuation,
whitespace, diacritics, mixed-script text, and decoding.

Reference: [pinned SMaLL-100 Flutter BPE tokenizer](https://huggingface.co/casawolice/small100-onnx/blob/a0d8498bbf489866eeff5e53b53f6997d2b299db/examples/flutter/bpe_tokenizer.dart)
and [model tokenizer notes](https://huggingface.co/casawolice/small100-onnx/blob/a0d8498bbf489866eeff5e53b53f6997d2b299db/README.md).


## SMaLL-100 local import and decoder metadata audit (2026-12-09)

The dedicated four-file local folder import is now implemented. The importer stages files in an app-private temporary directory, applies file and aggregate size limits, supports cancellation/progress, validates the package structure, and replaces the previous candidate with rollback if the staged directory cannot be committed. Per-file SHA-256 is calculated while copying and independently recalculated from the stored file. This proves only local copy consistency, not origin authenticity: expected trusted upstream hashes are still unavailable.

The pinned merged-decoder name contract now rejects both missing and unexpected input/output names. It expects the four fixed decoder inputs, four cache tensors per each of three decoder layers, logits, and the corresponding twelve present-cache outputs. Unit tests cover missing and extra names. This is a name-only check: it does not yet validate ONNX tensor element types, ranks, dimensions, dynamic axes, actual cache semantics, or run inference. `OnnxModelSession` can read those metadata from a loaded graph, but no verified Android graph-load result is recorded yet.

The first CI attempts for strict decoder-name validation exposed a duplicate Kotlin local-variable declaration. That compile error was corrected in commit `f608cab071eae389e51e6c13391fe87d5244b724`; its CI run is the current validation gate. Do not mark the decoder contract as build-verified until that run completes successfully.
