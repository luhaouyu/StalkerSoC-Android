#pragma once
#if defined(__ANDROID__)
#include <pthread.h>
static inline int oxr_android_pthread_cancel(pthread_t t) { (void)t; return 0; }
#define pthread_cancel(t) oxr_android_pthread_cancel(t)
#endif
