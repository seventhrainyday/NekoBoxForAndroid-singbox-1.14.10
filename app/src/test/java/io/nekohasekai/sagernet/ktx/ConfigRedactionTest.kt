package io.nekohasekai.sagernet.ktx

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfigRedactionTest {

    @Test
    fun secretsAreMasked() {
        val config = """
            {
              "inbounds": [{"type":"mixed","users":[{"username":"u1","password":"mixed-secret-xyz"}]}],
              "endpoints": [{"type":"tsubasa","tag":"tsx","password":"tsubasa-password-123","private_key":"wg-private-key-abc"}],
              "outbounds": [{"type":"shadowsocks","password":"ss-pass-999","uuid":"11111111-2222-3333-4444-555555555555"}],
              "experimental": {"clash_api": {"secret": "clash-secret-777"}}
            }
        """.trimIndent()
        val out = redactConfig(config)
        for (secret in listOf("mixed-secret-xyz", "tsubasa-password-123", "wg-private-key-abc", "ss-pass-999", "clash-secret-777", "11111111-2222-3333-4444-555555555555")) {
            assertFalse("secret leaked: $secret", out.contains(secret))
        }
        assertTrue(out.contains("\"password\":\"***\""))
        assertTrue(out.contains("\"private_key\":\"***\""))
        assertTrue(out.contains("\"secret\": \"***\""))
        // non-secret fields stay
        assertTrue(out.contains("\"type\":\"tsubasa\""))
        assertTrue(out.contains("\"username\":\"u1\""))
    }

    @Test
    fun escapedValueIsFullyMasked() {
        val out = redactConfig("""{"password":"a\"b\\c","tag":"x"}""")
        assertFalse(out.contains("b\\\\c"))
        assertTrue(out.contains("\"password\":\"***\""))
        assertTrue(out.contains("\"tag\":\"x\""))
    }

    @Test
    fun linkUserInfoIsMasked() {
        val masked = redactLinkUserInfo("tsubasa://example-password-1:@node.example.com:15300?obfs=tls#n")
        assertEquals("tsubasa://***@node.example.com:15300?obfs=tls#n", masked)
        assertFalse(masked.contains("example-password-1"))
    }
}
