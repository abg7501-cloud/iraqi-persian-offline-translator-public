#include <jni.h>
#include <algorithm>
#include <thread>
#include <string>
#include <vector>
#include "whisper.h"

extern "C" JNIEXPORT jlong JNICALL
Java_com_iraqipersian_translator_WhisperNative_loadModel(
        JNIEnv *env, jobject, jstring model_path) {
    const char *path = env->GetStringUTFChars(model_path, nullptr);
    if (path == nullptr) return 0;
    whisper_context *ctx = whisper_init_from_file(path);
    env->ReleaseStringUTFChars(model_path, path);
    return reinterpret_cast<jlong>(ctx);
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_iraqipersian_translator_WhisperNative_transcribe(
        JNIEnv *env, jobject, jlong handle, jfloatArray audio, jstring language) {
    auto *ctx = reinterpret_cast<whisper_context *>(handle);
    if (ctx == nullptr || audio == nullptr || language == nullptr) {
        return env->NewStringUTF("");
    }

    const jsize count = env->GetArrayLength(audio);
    if (count <= 0) return env->NewStringUTF("");

    std::vector<float> samples(static_cast<size_t>(count));
    env->GetFloatArrayRegion(audio, 0, count, samples.data());
    if (env->ExceptionCheck()) return env->NewStringUTF("");

    const char *lang = env->GetStringUTFChars(language, nullptr);
    if (lang == nullptr) return env->NewStringUTF("");

    whisper_full_params params = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
    params.print_realtime = false;
    params.print_progress = false;
    params.print_timestamps = false;
    params.translate = false;
    params.no_context = true;
    params.single_segment = false;
    // Use available CPU cores without oversubscribing small phones.
    const unsigned int hardware_threads = std::thread::hardware_concurrency();
    const unsigned int usable_threads = hardware_threads == 0 ? 2U : hardware_threads;
    params.n_threads = static_cast<int>(std::clamp(usable_threads, 1U, 4U));
    // Leave room for complete multi-clause utterances instead of clipping longer transcripts.
    params.max_tokens = 256;
    params.temperature_inc = 0.0f;
    params.language = lang;
    // A short language-specific context prompt helps the multilingual base model
    // preserve colloquial Persian and Iraqi Arabic wording and native script.
    // Keep the string alive for the full whisper_full call.
    const std::string initial_prompt =
            (std::string(lang) == "fa")
            ? "گفتار به زبان فارسی محاوره‌ای است. متن را کامل و دقیق با خط فارسی بنویس؛ واژه‌ها را حذف نکن."
            : "الكلام باللهجة العراقية المحكية. اكتب النص كاملاً بدقة وبالخط العربي ولا تحذف الكلمات.";
    params.initial_prompt = initial_prompt.c_str();

    const int status = whisper_full(ctx, params, samples.data(), count);
    env->ReleaseStringUTFChars(language, lang);
    if (status != 0) return env->NewStringUTF("");

    std::string transcript;
    const int segments = whisper_full_n_segments(ctx);
    for (int i = 0; i < segments; ++i) {
        const char *part = whisper_full_get_segment_text(ctx, i);
        if (part != nullptr) transcript += part;
    }
    return env->NewStringUTF(transcript.c_str());
}

extern "C" JNIEXPORT void JNICALL
Java_com_iraqipersian_translator_WhisperNative_releaseModel(
        JNIEnv *, jobject, jlong handle) {
    auto *ctx = reinterpret_cast<whisper_context *>(handle);
    if (ctx != nullptr) whisper_free(ctx);
}
