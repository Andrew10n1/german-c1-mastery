package com.example.diagnostics

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteDiagnosticsEndpointTest {
    @Test
    fun acceptsHttpsEndpoint() {
        assertTrue(RemoteDiagnostics.isSecureEndpoint("https://diagnostics.example.com/upload"))
    }

    @Test
    fun rejectsCleartextEndpoint() {
        assertFalse(RemoteDiagnostics.isSecureEndpoint("http://diagnostics.example.com/upload"))
    }

    @Test
    fun rejectsMalformedEndpoint() {
        assertFalse(RemoteDiagnostics.isSecureEndpoint("not a url"))
    }

    @Test
    fun rejectsEmbeddedCredentials() {
        assertFalse(RemoteDiagnostics.isSecureEndpoint("https://user:password@diagnostics.example.com/upload"))
    }
}
