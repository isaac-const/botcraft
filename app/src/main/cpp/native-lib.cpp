// Ponte mínima: inicia o Node (libnode.so) dentro do processo e manda stdout/stderr para o logcat.
#include <jni.h>
#include <android/log.h>
#include <pthread.h>
#include <unistd.h>
#include <cstdlib>
#include <cstring>
#include <string>
#include <vector>
namespace node { int Start(int argc, char* argv[]); }  // símbolo exportado pelo libnode.so (evita os headers do V8, que pedem C++20)

#define TAG "BotCraftNode"
static int pfd[2];

static void* logger(void*) {
    char buf[2048]; ssize_t n;
    while ((n = read(pfd[0], buf, sizeof(buf) - 1)) > 0) {
        if (buf[n - 1] == '\n') n--;
        buf[n] = 0;
        __android_log_write(ANDROID_LOG_INFO, TAG, buf);
    }
    return nullptr;
}

extern "C" JNIEXPORT jint JNICALL
Java_studio_botcraft_motor_Node_start(JNIEnv* env, jobject, jobjectArray jargs) {
    setvbuf(stdout, nullptr, _IONBF, 0);
    setvbuf(stderr, nullptr, _IONBF, 0);
    pipe(pfd); dup2(pfd[1], 1); dup2(pfd[1], 2);
    pthread_t th; pthread_create(&th, nullptr, logger, nullptr); pthread_detach(th);

    int argc = env->GetArrayLength(jargs);
    std::vector<std::string> v;
    size_t total = 0;
    for (int i = 0; i < argc; i++) {
        auto s = (jstring) env->GetObjectArrayElement(jargs, i);
        const char* c = env->GetStringUTFChars(s, nullptr);
        v.emplace_back(c); total += strlen(c) + 1;
        env->ReleaseStringUTFChars(s, c);
    }
    // O Node espera os argumentos em memória contígua.
    char* mem = (char*) calloc(total, 1);
    char** argv = (char**) malloc(sizeof(char*) * argc);
    char* p = mem;
    for (int i = 0; i < argc; i++) { memcpy(p, v[i].c_str(), v[i].size() + 1); argv[i] = p; p += v[i].size() + 1; }
    return node::Start(argc, argv);
}
