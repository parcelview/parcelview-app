package dev.parcelview.core.network.server

import dev.parcelview.core.common.result.Result
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.fail

class SelfHostedParseTest {

    private fun parsed(input: String): ServerConfig.SelfHosted =
        when (val result = ServerConfig.SelfHosted.parse(input)) {
            is Result.Success -> result.data
            is Result.Failure -> fail("expected '$input' to parse, got ${result.error}")
        }

    private fun error(input: String): ServerUrlError =
        when (val result = ServerConfig.SelfHosted.parse(input)) {
            is Result.Success -> fail("expected '$input' to fail, got ${result.data}")
            is Result.Failure -> result.error
        }

    @Test
    fun addsHttpsWhenSchemeMissing() {
        assertEquals("https://parcels.example.com", parsed("parcels.example.com").baseUrl)
    }

    @Test
    fun trimsWhitespaceAndTrailingSlashes() {
        assertEquals("https://parcels.example.com", parsed("  https://parcels.example.com//  ").baseUrl)
    }

    @Test
    fun appendsApiContextPath() {
        assertEquals("https://parcels.example.com/api", parsed("https://parcels.example.com").apiBaseUrl)
    }

    @Test
    fun stripsPastedApiSuffixSoItIsNotDoubled() {
        val server = parsed("https://parcels.example.com/api/")
        assertEquals("https://parcels.example.com", server.baseUrl)
        assertEquals("https://parcels.example.com/api", server.apiBaseUrl)
    }

    @Test
    fun keepsReverseProxySubpathAndPort() {
        assertEquals("https://example.com:8443/parcelview", parsed("https://example.com:8443/parcelview").baseUrl)
    }

    @Test
    fun lowercasesSchemeAndHost() {
        assertEquals("https://parcels.example.com", parsed("HTTPS://Parcels.Example.COM").baseUrl)
    }

    @Test
    fun blankInputIsBlank() {
        assertEquals(ServerUrlError.BLANK, error("   "))
    }

    @Test
    fun garbageIsInvalid() {
        assertEquals(ServerUrlError.INVALID, error("not a url"))
        assertEquals(ServerUrlError.INVALID, error("https://"))
        assertEquals(ServerUrlError.INVALID, error("ftp://parcels.example.com"))
    }

    @Test
    fun queryFragmentAndCredentialsAreInvalid() {
        assertEquals(ServerUrlError.INVALID, error("https://parcels.example.com?x=1"))
        assertEquals(ServerUrlError.INVALID, error("https://parcels.example.com#top"))
        assertEquals(ServerUrlError.INVALID, error("https://user:pass@parcels.example.com"))
    }

    @Test
    fun httpToPublicHostIsInsecure() {
        assertEquals(ServerUrlError.INSECURE, error("http://parcels.example.com"))
    }

    @Test
    fun httpToLocalNetworkIsAllowedButFlaggedCleartext() {
        listOf(
            "http://localhost:2320",
            "http://127.0.0.1:2320",
            "http://10.0.2.2:2320",
            "http://192.168.1.20",
            "http://172.16.0.5",
            "http://172.31.255.1",
            "http://nas.local",
            "http://nas",
        ).forEach { input ->
            val server = parsed(input)
            assertTrue(server.isCleartext, input)
        }
    }

    @Test
    fun publicLookingPrivateRangesAreNotLocal() {
        assertEquals(ServerUrlError.INSECURE, error("http://172.32.0.1"))
        assertEquals(ServerUrlError.INSECURE, error("http://11.0.0.1"))
    }

    @Test
    fun httpsIsNotCleartext() {
        assertFalse(parsed("https://parcels.example.com").isCleartext)
    }

    @Test
    fun displayNameOmitsScheme() {
        assertEquals("example.com:8443/parcelview", parsed("https://example.com:8443/parcelview").displayName)
    }
}
