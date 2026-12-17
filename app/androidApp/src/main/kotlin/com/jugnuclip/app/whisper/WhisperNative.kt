package com.jugnuclip.app.whisper

/** whisper.cpp (JNI) ke seedhe kaam. Seedha mat bulao: `WhisperEngine` use karo. */
internal object WhisperNative {
    init { System.loadLibrary("whisper_jni") }
    external fun nativeInit(path: String): Long
    external fun nativeFree(handle: Long)
    external fun nativeAbort(handle: Long)
    external fun nativeProgress(handle: Long): Int
    external fun nativeRun(handle: Long, samples: FloatArray, lang: String, threads: Int, translate: Boolean): Int
    external fun nativeSegments(handle: Long): Int
    external fun nativeText(handle: Long, i: Int): ByteArray
    external fun nativeStart(handle: Long, i: Int): Long
    external fun nativeEnd(handle: Long, i: Int): Long
}
