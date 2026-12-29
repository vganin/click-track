package com.vsevolodganin.clicktrack.utils

fun String.toFileName(): String {
    return map { if (it in FORBIDDEN_FILE_NAME_CHARACTERS || it.isISOControl()) '_' else it }
        .joinToString("")
        .take(MAX_FILE_NAME_LENGTH)
        .trimEnd { it.isHighSurrogate() || it.isWhitespace() || it == '.' }
        .trimStart { it.isWhitespace() || it == '.' }
        .ifEmpty { DEFAULT_FILE_NAME }
}

private const val DEFAULT_FILE_NAME = "Click Track"
private const val MAX_FILE_NAME_LENGTH = 80
private const val FORBIDDEN_FILE_NAME_CHARACTERS = "\\/:*?\"<>|"
