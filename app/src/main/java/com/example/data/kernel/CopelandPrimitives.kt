package com.example.data.kernel

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Copeland-inspired closed Option<T> algebraic type.
 * Eliminates ambient nullability across the telemetry kernel and hardware boundaries.
 */
sealed interface Option<out T> {
    data class Some<out T>(val value: T) : Option<T>
    data object None : Option<Nothing>

    val isSome: Boolean get() = this is Some
    val isNone: Boolean get() = this is None

    fun getOrNull(): T? = when (this) {
        is Some -> value
        None -> null
    }

    fun <R> fold(onNone: () -> R, onSome: (T) -> R): R = when (this) {
        is Some -> onSome(value)
        None -> onNone()
    }

    fun <R> map(transform: (T) -> R): Option<R> = when (this) {
        is Some -> Some(transform(value))
        None -> None
    }

    fun <R> flatMap(transform: (T) -> Option<R>): Option<R> = when (this) {
        is Some -> transform(value)
        None -> None
    }

    companion object {
        fun <T : Any> fromNullable(value: T?): Option<T> =
            if (value != null) Some(value) else None
    }
}

inline fun <T> Option<T>.getOrElse(defaultValue: () -> T): T = when (this) {
    is Option.Some -> value
    Option.None -> defaultValue()
}

/**
 * Copeland-inspired explicit Result boundary type.
 * Ensures OS throttles, missing permissions, and hardware exceptions are never silently swallowed.
 */
sealed interface CopeResult<out T, out E> {
    data class Ok<out T>(val value: T) : CopeResult<T, Nothing>
    data class Err<out E>(val error: E) : CopeResult<Nothing, E>

    val isOk: Boolean get() = this is Ok
    val isErr: Boolean get() = this is Err

    fun <R> fold(onErr: (E) -> R, onOk: (T) -> R): R = when (this) {
        is Ok -> onOk(value)
        is Err -> onErr(error)
    }

    fun <R> map(transform: (T) -> R): CopeResult<R, E> = when (this) {
        is Ok -> Ok(transform(value))
        is Err -> this
    }

    fun getOrNull(): T? = when (this) {
        is Ok -> value
        is Err -> null
    }

    fun errorOrNull(): E? = when (this) {
        is Ok -> null
        is Err -> error
    }
}

/**
 * Immutable nominal fault record emitted at Android hardware/OS boundaries.
 */
data class BoundaryFault(
    val id: Long = 0L,
    val domain: String,
    val code: String,
    val message: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val timestampFormatted: String = KernelClockFormatter.format(timestampMs)
)

/**
 * Copeland-inspired strict separation between fixed-capacity mutable ring storage
 * and immutable read-only snapshots (newest-first).
 */
class FixedRingBuffer<T>(val capacity: Int) {
    private val buffer = ArrayDeque<T>(capacity.coerceAtLeast(1))

    @Synchronized
    fun push(item: T) {
        buffer.addFirst(item)
        while (buffer.size > capacity) {
            buffer.removeLast()
        }
    }

    @Synchronized
    fun clear() {
        buffer.clear()
    }

    @Synchronized
    fun size(): Int = buffer.size

    @Synchronized
    fun snapshot(): List<T> = buffer.toList()
}

internal object KernelClockFormatter {
    private val formatter = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    @Synchronized
    fun format(epochMs: Long): String = try {
        formatter.format(Date(epochMs))
    } catch (_: Exception) {
        epochMs.toString()
    }
}

inline fun <T> copeCatching(
    domain: String,
    code: String,
    block: () -> T
): CopeResult<T, BoundaryFault> {
    return try {
        CopeResult.Ok(block())
    } catch (se: SecurityException) {
        CopeResult.Err(
            BoundaryFault(
                domain = domain,
                code = "${code}_PERMISSION",
                message = se.message ?: "Missing Android runtime permission"
            )
        )
    } catch (t: Throwable) {
        CopeResult.Err(
            BoundaryFault(
                domain = domain,
                code = code,
                message = t.message ?: t.javaClass.simpleName
            )
        )
    }
}
