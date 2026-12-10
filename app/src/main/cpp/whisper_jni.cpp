// Ponte JNI do whisper.cpp: carrega o modelo uma vez e transcreve PCM mono 16 kHz (float).
#include <jni.h>
#include <string>
#include <thread>
#include <android/log.h>
#include "whisper.h"

#define LOG(...) __android_log_print(ANDROID_LOG_INFO, "botcraft-whisper", __VA_ARGS__)

extern "C" JNIEXPORT jlong JNICALL Java_studio_botcraft_motor_Whisper_abrir(JNIEnv* env, jobject, jstring caminho) {
    const char* c = env->GetStringUTFChars(caminho, nullptr);
    whisper_context_params p = whisper_context_default_params();
    p.use_gpu = false;
    whisper_context* ctx = whisper_init_from_file_with_params(c, p);
    env->ReleaseStringUTFChars(caminho, c);
    return reinterpret_cast<jlong>(ctx);
}

extern "C" JNIEXPORT void JNICALL Java_studio_botcraft_motor_Whisper_fechar(JNIEnv*, jobject, jlong h) {
    if (h) whisper_free(reinterpret_cast<whisper_context*>(h));
}

extern "C" JNIEXPORT jstring JNICALL Java_studio_botcraft_motor_Whisper_transcrever(JNIEnv* env, jobject, jlong h, jfloatArray pcm, jint threads, jstring idioma) {
    auto* ctx = reinterpret_cast<whisper_context*>(h);
    jsize n = env->GetArrayLength(pcm);
    jfloat* d = env->GetFloatArrayElements(pcm, nullptr);
    whisper_full_params p = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
    const char* lg = env->GetStringUTFChars(idioma, nullptr); std::string lang = lg ? lg : "pt"; if (lg) env->ReleaseStringUTFChars(idioma, lg);
    p.language = lang.c_str(); p.translate = false; p.print_progress = false; p.print_realtime = false; p.print_timestamps = false; p.print_special = false;
    p.no_timestamps = true; p.n_threads = threads > 0 ? threads : 4; p.suppress_blank = true;
    int r = whisper_full(ctx, p, d, n);
    env->ReleaseFloatArrayElements(pcm, d, JNI_ABORT);
    if (r != 0) { LOG("whisper_full falhou: %d", r); return nullptr; }
    std::string out; int segs = whisper_full_n_segments(ctx);
    for (int i = 0; i < segs; i++) out += whisper_full_get_segment_text(ctx, i);
    return env->NewStringUTF(out.c_str());
}
