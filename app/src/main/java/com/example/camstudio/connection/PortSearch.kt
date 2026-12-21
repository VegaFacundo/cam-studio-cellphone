package com.example.camstudio.connection

import java.net.BindException
import java.net.ServerSocket

internal const val DEFAULT_PORT = 5000
internal const val MAX_PORT = 65535
internal const val MIN_PORT = 1024

internal fun nextPort(port: Int) = if (port == MAX_PORT) DEFAULT_PORT else port + 1

internal fun portBatches(first: Int): Sequence<IntRange> = sequence {
    require(first in MIN_PORT..MAX_PORT)
    // Automatic selection never goes below 5000 unless explicitly requested.
    for (span in listOf(first..MAX_PORT, DEFAULT_PORT until first)) {
        for (start in span step 100) yield(start..minOf(start + 99, span.last))
    }
}

// Keep the bound socket. A separate availability check would race another app.
internal fun bindFirstFree(
    first: Int,
    skip: Int? = null,
    onBatch: (IntRange) -> Unit = {},
    bind: (Int) -> ServerSocket = { ServerSocket(it) }
): ServerSocket? {
    for (batch in portBatches(first)) {
        onBatch(batch)
        for (port in batch) {
            if (Thread.currentThread().isInterrupted) return null
            if (port == skip) continue
            try {
                return bind(port)
            } catch (_: BindException) {
                // A busy port is local to this candidate. Other I/O errors propagate.
            }
        }
    }
    return null
}
