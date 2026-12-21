package com.example.camstudio

import com.example.camstudio.connection.*
import java.io.IOException
import java.net.BindException
import java.net.ServerSocket
import org.junit.Assert.*
import org.junit.Test

class PortSearchTest {
    @Test fun skipsBusyBlockAndStopsAtFirstFree() {
        val attempts = mutableListOf<Int>()
        val batches = mutableListOf<IntRange>()
        ServerSocket().use { chosen ->
            val found = bindFirstFree(5000, onBatch = { batches.add(it) }) {
                attempts.add(it)
                if (it < 5101) throw BindException()
                chosen
            }
            assertSame(chosen, found)
            assertEquals((5000..5101).toList(), attempts)
            assertEquals(listOf(5000..5099, 5100..5199), batches)
        }
    }

    @Test fun realBusyPortDoesNotReleaseOriginalListener() {
        ServerSocket(0).use { busy ->
            checkNotNull(bindFirstFree(busy.localPort)).use {
                assertTrue(it.isBound)
                assertNotEquals(busy.localPort, it.localPort)
                assertFalse(busy.isClosed)
            }
        }
    }

    @Test fun upperLimitWrapsWithoutRepeatingCandidates() {
        assertEquals(5000, nextPort(65535))
        val ports = portBatches(65534).flatMap { it.asSequence() }.toList()
        assertEquals(listOf(65534, 65535, 5000), ports.take(3))
        assertEquals((5000..65535).toList(), ports.sorted())
    }

    @Test fun retrySkipsCurrentListener() {
        ServerSocket().use { chosen ->
            val found = bindFirstFree(5000, skip = 5000) {
                assertEquals(5001, it)
                chosen
            }
            assertSame(chosen, found)
        }
    }

    @Test(expected = IOException::class)
    fun nonBindingFailuresStopSearch() {
        bindFirstFree(5000) { throw IOException("No sockets available") }
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidPortIsRejected() {
        bindFirstFree(65536)
    }
}
