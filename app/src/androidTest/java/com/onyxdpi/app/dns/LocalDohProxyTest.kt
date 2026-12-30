package com.onyxdpi.app.dns

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.onyxdpi.app.model.DohProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

/** Asks the real local resolver, which needs internet access to Cloudflare. */
@RunWith(AndroidJUnit4::class)
class LocalDohProxyTest {

    /** One query at a time: an answer must not depend on another query arriving after it. */
    @Test
    fun everySingleLookupIsAnsweredWithoutAnotherQuery() {
        val proxy = LocalDohProxy(DohProvider.CLOUDFLARE)
        val port = proxy.start()
        try {
            for (name in listOf("example.com", "wikipedia.org", "discord.com", "example.com")) {
                DatagramSocket().use { socket ->
                    socket.soTimeout = 4500
                    val query = query(name)
                    socket.send(DatagramPacket(query, query.size, InetAddress.getByName("127.0.0.1"), port))
                    val reply = DatagramPacket(ByteArray(4096), 4096)
                    socket.receive(reply)
                    assertEquals("$name response code", 0, reply.data[3].toInt() and 0x0F)
                }
            }
            assertEquals(4L, proxy.queriesResolved)
            assertFalse(proxy.isFailing)
        } finally {
            proxy.stop()
        }
    }

    private fun query(name: String): ByteArray = ByteArrayOutputStream().apply {
        write(byteArrayOf(1, 2, 1, 0, 0, 1, 0, 0, 0, 0, 0, 0))
        for (label in name.split('.')) {
            write(label.length)
            write(label.toByteArray())
        }
        write(byteArrayOf(0, 0, 1, 0, 1))
    }.toByteArray()
}
