package com.vsevolodganin.clicktrack.crash

import kotlin.experimental.ExperimentalNativeApi
import platform.Foundation.NSException
import platform.Foundation.NSNumber
import platform.Foundation.numberWithUnsignedLongLong

internal fun Throwable.toNSException(): NSException {
    val throwables = withCauses()
    return ThrowableNSException(
        name = className,
        reason = throwables.joinToString(separator = "\nCaused by: ") { throwable ->
            if (throwable === this) message.orEmpty() else listOfNotNull(throwable.className, throwable.message).joinToString(": ")
        },
        returnAddresses = mergeStackTraces(throwables.map { it.throwSiteAddresses() }),
    )
}

@OptIn(ExperimentalNativeApi::class)
internal fun Throwable.throwSiteAddresses(): List<Long> {
    val addresses = getStackTraceAddresses()
    val constructorCount = getStackTrace().takeWhile { CONSTRUCTOR_FRAME in it }.size
    return addresses.drop(constructorCount).ifEmpty { addresses }
}

internal fun mergeStackTraces(stackTraces: List<List<Long>>): List<Long> {
    val outerStackTraces = listOf(emptyList<Long>()) + stackTraces
    return stackTraces.zip(outerStackTraces).flatMap { (stackTrace, outer) ->
        val sharedCount = stackTrace.asReversed().zip(outer.asReversed()).takeWhile { (a, b) -> a == b }.size
        stackTrace.dropLast(sharedCount)
    }
}

private fun Throwable.withCauses(): List<Throwable> {
    val throwables = mutableListOf(this)
    while (true) {
        val cause = throwables.last().cause ?: break
        if (throwables.any { it === cause }) break
        throwables += cause
    }
    return throwables
}

private val Throwable.className: String
    get() = this::class.qualifiedName ?: this::class.simpleName ?: "Throwable"

private class ThrowableNSException(
    name: String,
    reason: String,
    private val returnAddresses: List<Long>,
) : NSException(name = name, reason = reason, userInfo = null) {
    override fun callStackReturnAddresses(): List<*> {
        return returnAddresses.map { NSNumber.numberWithUnsignedLongLong(it.toULong()) }
    }
}

private const val CONSTRUCTOR_FRAME = "#<init>"
