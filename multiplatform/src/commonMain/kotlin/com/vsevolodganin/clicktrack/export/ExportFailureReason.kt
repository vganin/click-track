package com.vsevolodganin.clicktrack.export

import kotlin.time.Duration

enum class ExportFailureReason {
    NOT_ENOUGH_STORAGE,
    UNKNOWN,
    ;

    companion object {
        fun of(audioDuration: Duration, usableBytes: Long): ExportFailureReason {
            val fileBytes = audioDuration.inWholeSeconds * EXPORT_BIT_RATE / Byte.SIZE_BITS
            val requiredBytes = fileBytes * SIMULTANEOUS_COPIES + SPARE_BYTES
            return if (usableBytes < requiredBytes) NOT_ENOUGH_STORAGE else UNKNOWN
        }

        private const val SIMULTANEOUS_COPIES = 2
        private const val SPARE_BYTES = 10L * 1024 * 1024
    }
}

const val EXPORT_BIT_RATE = 96 * 1024
