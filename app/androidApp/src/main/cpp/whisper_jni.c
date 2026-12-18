// Whisper (whisper.cpp) ka chhota JNI: model kholo, 16 kHz mono float awaaz do, segments (text, shuru, ant) lo.
// Ek handle ek model ka hai. `nativeRun` ek hi thread se chalao; `nativeAbort` / `nativeProgress` dusre thread se bulaye ja sakte hain.
#include <jni.h>
#include <stdlib.h>
#include <string.h>
#include <stdbool.h>
#include <android/log.h>
#include <dlfcn.h>
#include "whisper.h"
#include "ggml-backend.h"

#define TAG "WhisperJNI"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)

typedef struct { struct whisper_context *ctx; volatile int abort; volatile int progress; } handle_t;

static bool abort_cb(void *ud) { return ((handle_t *)ud)->abort != 0; }
static void progress_cb(struct whisper_context *c, struct whisper_state *s, int p, void *ud) { (void)c; (void)s; ((handle_t *)ud)->progress = p; }

/** ggml ke CPU backend (.so) usi folder me hain jahan ye library hai; phone ke CPU wala sabse tez chunta hai. */
static void load_backends(void) {
    static int done = 0;
    Dl_info info;
    if (done || !dladdr((void *)load_backends, &info) || !info.dli_fname) return;
    char dir[1024];
    strncpy(dir, info.dli_fname, sizeof(dir) - 1); dir[sizeof(dir) - 1] = 0;
    char *slash = strrchr(dir, '/');
    if (!slash) return;
    *slash = 0;
    ggml_backend_load_all_from_path(dir);
    done = 1;
}

#define FN(name) Java_com_jugnuclip_app_whisper_WhisperNative_##name

JNIEXPORT jlong JNICALL FN(nativeInit)(JNIEnv *env, jobject thiz, jstring path) {
    (void)thiz;
    const char *p = (*env)->GetStringUTFChars(env, path, NULL);
    load_backends();
    struct whisper_context_params cp = whisper_context_default_params();
    cp.use_gpu = false;
    struct whisper_context *ctx = whisper_init_from_file_with_params(p, cp);
    (*env)->ReleaseStringUTFChars(env, path, p);
    if (!ctx) return 0;
    handle_t *h = (handle_t *)calloc(1, sizeof(handle_t));
    h->ctx = ctx;
    return (jlong)(intptr_t)h;
}

JNIEXPORT void JNICALL FN(nativeFree)(JNIEnv *env, jobject thiz, jlong hp) {
    (void)env; (void)thiz;
    handle_t *h = (handle_t *)(intptr_t)hp;
    if (!h) return;
    whisper_free(h->ctx); free(h);
}

JNIEXPORT void JNICALL FN(nativeAbort)(JNIEnv *env, jobject thiz, jlong hp) { (void)env; (void)thiz; handle_t *h = (handle_t *)(intptr_t)hp; if (h) h->abort = 1; }
JNIEXPORT jint JNICALL FN(nativeProgress)(JNIEnv *env, jobject thiz, jlong hp) { (void)env; (void)thiz; handle_t *h = (handle_t *)(intptr_t)hp; return h ? h->progress : 0; }

/** 0 = theek, 1 = rok diya gaya (abort), baaki = galti. `lang`: "hi", "en", "auto" ... */
JNIEXPORT jint JNICALL FN(nativeRun)(JNIEnv *env, jobject thiz, jlong hp, jfloatArray samples, jstring lang, jint threads, jboolean translate) {
    (void)thiz;
    handle_t *h = (handle_t *)(intptr_t)hp;
    if (!h) return 100;
    h->abort = 0; h->progress = 0;
    jsize n = (*env)->GetArrayLength(env, samples);
    jfloat *data = (*env)->GetFloatArrayElements(env, samples, NULL);
    const char *l = (*env)->GetStringUTFChars(env, lang, NULL);

    struct whisper_full_params p = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
    p.n_threads = threads > 0 ? threads : 4;
    p.language = l;                 // "auto" = bhasha khud pehchano
    p.translate = translate ? true : false; p.no_context = true; p.single_segment = false;
    p.print_progress = false; p.print_realtime = false; p.print_timestamps = false; p.print_special = false;
    p.suppress_nst = true;
    p.greedy.best_of = 1;           // fallback ke waqt 5 decoder (default) 5 guna kaam karte the; ek hi
    p.temperature_inc = 0.4f;       // galat lage to dobara koshish, par kam baar (default 0.2 = 5 baar)
    p.progress_callback = progress_cb; p.progress_callback_user_data = h;
    p.abort_callback = abort_cb; p.abort_callback_user_data = h;

    int rc = whisper_full(h->ctx, p, data, (int)n);
    (*env)->ReleaseStringUTFChars(env, lang, l);
    (*env)->ReleaseFloatArrayElements(env, samples, data, JNI_ABORT);
    if (h->abort) return 1;
    return rc == 0 ? 0 : 2 + (rc < 0 ? -rc : rc);
}

JNIEXPORT jint JNICALL FN(nativeSegments)(JNIEnv *env, jobject thiz, jlong hp) { (void)env; (void)thiz; handle_t *h = (handle_t *)(intptr_t)hp; return h ? whisper_full_n_segments(h->ctx) : 0; }
/** Text bytes me: Whisper kabhi akshar aadha kaat deta hai, aur NewStringUTF us par poora app band kar deta hai. */
JNIEXPORT jbyteArray JNICALL FN(nativeText)(JNIEnv *env, jobject thiz, jlong hp, jint i) {
    (void)thiz;
    handle_t *h = (handle_t *)(intptr_t)hp;
    const char *t = h ? whisper_full_get_segment_text(h->ctx, i) : "";
    jsize n = (jsize)strlen(t);
    jbyteArray out = (*env)->NewByteArray(env, n);
    if (out) (*env)->SetByteArrayRegion(env, out, 0, n, (const jbyte *)t);
    return out;
}
/** samay 10 millisecond ki ikai me */
JNIEXPORT jlong JNICALL FN(nativeStart)(JNIEnv *env, jobject thiz, jlong hp, jint i) { (void)env; (void)thiz; handle_t *h = (handle_t *)(intptr_t)hp; return whisper_full_get_segment_t0(h->ctx, i); }
JNIEXPORT jlong JNICALL FN(nativeEnd)(JNIEnv *env, jobject thiz, jlong hp, jint i) { (void)env; (void)thiz; handle_t *h = (handle_t *)(intptr_t)hp; return whisper_full_get_segment_t1(h->ctx, i); }
