package com.cadena.pataspacasa

import com.cadena.pataspacasa.core.error.AppError
import com.cadena.pataspacasa.data.network.RestClient
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertSame
import org.junit.Test

class RestClientTimeoutTest {
    @Test
    fun stalledResponseReturnsRecoverableTimeout() = runBlocking {
        ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { server ->
            val peer = thread(isDaemon = true) {
                server.accept().use { socket ->
                    socket.soTimeout = 2000
                    // Read until the client disconnects without sending a response.
                    runCatching { socket.getInputStream().readBytes() }
                }
            }
            try {
                val result = runCatching {
                    RestClient().request("GET", "http://127.0.0.1:${server.localPort}/", timeoutMillis = 250)
                }
                assertSame(AppError.RequestTimeout, result.exceptionOrNull())
            } finally {
                peer.join(3000)
            }
        }
    }
}
