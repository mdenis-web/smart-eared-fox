/* JNI wrapper of TinyASR for NativeEngine.kt. */
#define _GNU_SOURCE
#include <jni.h>
#include <sched.h>
#include <stdio.h>
#include <string.h>
#include "tinyasr.h"

/* From tinyasr.h: keeps the calling thread on the big cores, returns their number. */
static int pin_to_big_cores(void) {
    int cap[CPU_SETSIZE], n = 0, max = 0, big = 0;
    for (; n < CPU_SETSIZE; n++) {
        char path[64];
        snprintf(path, sizeof path, "/sys/devices/system/cpu/cpu%d/cpu_capacity", n);
        FILE *f = fopen(path, "r");
        if (f == NULL) break;
        if (fscanf(f, "%d", &cap[n]) != 1) cap[n] = 0;
        fclose(f);
        if (cap[n] > max) max = cap[n];
    }
    cpu_set_t set;
    CPU_ZERO(&set);
    for (int i = 0; i < n; i++) if (max > 0 && cap[i] * 10 >= max * 9) { CPU_SET(i, &set); big++; }
    if (big > 0) sched_setaffinity(0, sizeof set, &set);
    return big;
}

static void fail(JNIEnv *e, const char *text) {
    (*e)->ThrowNew(e, (*e)->FindClass(e, "java/lang/IllegalStateException"), text);
}

/* Bytes, not NewStringUTF: that one expects Java's own form of UTF-8. */
static jbyteArray bytes(JNIEnv *e, const char *s) {
    if (s == NULL) return NULL;
    jsize n = (jsize)strlen(s);
    jbyteArray a = (*e)->NewByteArray(e, n);
    if (a != NULL) (*e)->SetByteArrayRegion(e, a, 0, n, (const jbyte *)s);
    return a;
}

#define F(ret, name) JNIEXPORT ret JNICALL Java_com_smartearedfox_speech_NativeEngine_##name

F(jlong, load)(JNIEnv *e, jobject o, jstring asr, jstring vad) {
    char err[512] = "";
    const char *a = (*e)->GetStringUTFChars(e, asr, NULL), *v = (*e)->GetStringUTFChars(e, vad, NULL);
    tinyasr_models *m = tinyasr_load_file(a, v, err, sizeof err);
    (*e)->ReleaseStringUTFChars(e, asr, a);
    (*e)->ReleaseStringUTFChars(e, vad, v);
    if (m == NULL) fail(e, err);
    return (jlong)m;
}

F(void, unload)(JNIEnv *e, jobject o, jlong m) {
    tinyasr_free((tinyasr_models *)m);
}

F(jint, threads)(JNIEnv *e, jobject o, jlong m) {
    int big = pin_to_big_cores();
    tinyasr_set_threads((tinyasr_models *)m, big > 0 ? big : 1);
    return big;
}

F(jlong, start)(JNIEnv *e, jobject o, jlong m, jstring lang, jboolean low, jbyteArray hints) {
    char err[512] = "";
    const char *l = (*e)->GetStringUTFChars(e, lang, NULL);
    tinyasr_session *s = tinyasr_session_new((tinyasr_models *)m, l, NULL, 0, low, err, sizeof err);
    (*e)->ReleaseStringUTFChars(e, lang, l);
    if (s == NULL) {
        fail(e, err);
        return 0;
    }
    /* As a description, the weakest kind: stronger hints make the engine invent words. Too long ones are skipped. */
    char text[2048];
    jsize n = (*e)->GetArrayLength(e, hints);
    if (n > 0 && n < (jsize)sizeof text) {
        (*e)->GetByteArrayRegion(e, hints, 0, n, (jbyte *)text);
        text[n] = 0;
        tinyasr_session_set_context(s, NULL, text, NULL, 0);
    }
    return (jlong)s;
}

F(jbyteArray, push)(JNIEnv *e, jobject o, jlong s, jfloatArray pcm, jint n) {
    jfloat *x = (*e)->GetFloatArrayElements(e, pcm, NULL);
    const char *r = tinyasr_session_push((tinyasr_session *)s, x, (size_t)n);
    (*e)->ReleaseFloatArrayElements(e, pcm, x, JNI_ABORT);
    return bytes(e, r);
}

F(jbyteArray, finish)(JNIEnv *e, jobject o, jlong s) {
    return bytes(e, tinyasr_session_finish((tinyasr_session *)s));
}

F(void, end)(JNIEnv *e, jobject o, jlong s) {
    tinyasr_session_free((tinyasr_session *)s);
}
