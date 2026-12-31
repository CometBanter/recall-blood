package com.example.core

/**
 * Bridge to Recall's Blood core: the parsing and grading logic compiled from
 * Blood into a native arm64 library that ships inside this APK.
 */
object BloodCore {

    private val loaded: Boolean = try {
        System.loadLibrary("recallcore")
        true
    } catch (t: Throwable) {
        false
    }

    val isAvailable: Boolean get() = loaded

    private external fun nativeCall(op: Int, input: String?): String?

    fun parseBlocks(text: String): String? = call(OP_PARSE, text)

    fun grade(text: String): String? = call(OP_GRADE, text)

    fun version(): String? = call(OP_VERSION, null)

    private fun call(op: Int, input: String?): String? {
        if (!loaded) return null
        return try {
            nativeCall(op, input)?.takeIf { it.isNotBlank() }
        } catch (t: Throwable) {
            null
        }
    }

    private const val OP_PARSE = 0
    private const val OP_GRADE = 1
    private const val OP_VERSION = 2
}
