#include <jni.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
#include <pthread.h>
#include "recall_core.h"

/* Blood runtime: foreign threads register before their first call. */
static pthread_key_t g_key;
static pthread_once_t g_once = PTHREAD_ONCE_INIT;

static void thread_exit(void *p) {
    (void)p;
    blood_thread_leave();
}

static void key_init(void) {
    pthread_key_create(&g_key, thread_exit);
}

static void ensure_thread(void) {
    pthread_once(&g_once, key_init);
    if (pthread_getspecific(g_key) == NULL) {
        blood_thread_enter();
        pthread_setspecific(g_key, (void *)1);
    }
}

static int64_t dispatch(int op, const uint8_t *in, size_t n, uint8_t *out, size_t cap) {
    switch (op) {
        case 0: return recall_parse_blocks(in, n, out, cap);
        case 1: return recall_grade(in, n, out, cap);
        case 2: return recall_version(out, cap);
        default: return -1;
    }
}

JNIEXPORT jstring JNICALL
Java_com_example_core_BloodCore_nativeCall(JNIEnv *env, jclass cls, jint op, jstring input) {
    (void)cls;
    ensure_thread();
    const char *utf = NULL;
    jsize n = 0;
    if (input != NULL) {
        utf = (*env)->GetStringUTFChars(env, input, NULL);
        n = (*env)->GetStringUTFLength(env, input);
    }
    char stack_buf[65536];
    int64_t r = dispatch(op, (const uint8_t *)(utf ? utf : ""), (size_t)n,
                         (uint8_t *)stack_buf, sizeof(stack_buf));
    char *buf = stack_buf;
    if (r < 0) {
        size_t need = (size_t)(-r - 1);
        char *heap = (char *)malloc(need + 1);
        if (heap == NULL) {
            if (utf) (*env)->ReleaseStringUTFChars(env, input, utf);
            return (*env)->NewStringUTF(env, "{\"error\":\"out of memory\"}");
        }
        r = dispatch(op, (const uint8_t *)(utf ? utf : ""), (size_t)n, (uint8_t *)heap, need);
        buf = heap;
    }
    if (r < 0) r = 0;
    buf[r] = '\0';
    jstring result = (*env)->NewStringUTF(env, buf);
    if (buf != stack_buf) free(buf);
    if (utf) (*env)->ReleaseStringUTFChars(env, input, utf);
    return result;
}
