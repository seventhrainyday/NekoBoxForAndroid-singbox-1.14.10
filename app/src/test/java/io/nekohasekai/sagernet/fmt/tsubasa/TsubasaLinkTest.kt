package io.nekohasekai.sagernet.fmt.tsubasa

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TsubasaLinkTest {

    @Test
    fun parseFullLink() {
        val link = "tsubasa://L4wCp8q6wXpO7HPVkJo8nPhQ9nRNT9K9@187.7.197.22:15400?ip=10.9.0.2%2F24&obfs=tls#187.7.197.22"
        val bean = parseTsubasaLink(link)
        assertEquals("187.7.197.22", bean.serverAddress)
        assertEquals(15400, bean.serverPort)
        assertEquals("L4wCp8q6wXpO7HPVkJo8nPhQ9nRNT9K9", bean.password)
        assertEquals("10.9.0.2/24", bean.address)
        assertTrue(bean.obfs == true)
        assertEquals("tls", bean.obfsPrefix)
        assertEquals("187.7.197.22", bean.name)
    }

    @Test
    fun roundTripWithViaAndIp() {
        val link = "tsubasa://p%40ss@example.com:15300?transport=tcp&obfs=tls&sni=www.bing.com&ip=10.9.0.5%2F24&via=upstream-phrase#Tokyo"
        val bean = parseTsubasaLink(link)
        assertEquals("example.com", bean.serverAddress)
        assertEquals(15300, bean.serverPort)
        assertEquals("p@ss", bean.password)
        assertEquals("tcp", bean.transport)
        assertEquals("www.bing.com", bean.sni)
        assertEquals("10.9.0.5/24", bean.address)
        assertEquals("upstream-phrase", bean.via)

        val uri = bean.toUri()
        assertTrue(uri.contains("ip=10.9.0.5%2F24"))
        assertTrue(uri.contains("via=upstream-phrase"))
        val bean2 = parseTsubasaLink(uri)
        assertEquals(bean.serverAddress, bean2.serverAddress)
        assertEquals(bean.serverPort, bean2.serverPort)
        assertEquals(bean.password, bean2.password)
        assertEquals(bean.transport, bean2.transport)
        assertEquals(bean.obfs, bean2.obfs)
        assertEquals(bean.obfsPrefix, bean2.obfsPrefix)
        assertEquals(bean.sni, bean2.sni)
        assertEquals(bean.address, bean2.address)
        assertEquals(bean.via, bean2.via)
        assertEquals(bean.name, bean2.name)
    }

    @Test
    fun defaultsAreSane() {
        val bean = parseTsubasaLink("tsubasa://pw@h.example:15300#N")
        assertEquals("udp", bean.transport)
        assertFalse(bean.obfs == true)
        assertEquals("", bean.via)
        assertEquals("10.9.0.2/24", bean.address)
    }
}
