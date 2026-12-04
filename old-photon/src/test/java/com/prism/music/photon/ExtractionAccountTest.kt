package com.prism.music.photon

import okhttp3.*
import org.junit.Assert.*
import org.junit.Test
import java.lang.reflect.Proxy

class ExtractionAccountTest {
    private fun request(url: String, valid: Boolean = true, authenticated: Boolean = true): Request {
        val initial = Request.Builder().url(url).build()
        var sent: Request? = null
        val chain = Proxy.newProxyInstance(Interceptor.Chain::class.java.classLoader, arrayOf(Interceptor.Chain::class.java)) { _, method, args ->
            when (method.name) {
                "request" -> initial
                "proceed" -> {
                    sent = args!![0] as Request
                    Response.Builder().request(sent!!).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                        .body(ResponseBody.create(null, "")).build()
                }
                else -> error("Unexpected chain method: ${method.name}")
            }
        } as Interceptor.Chain
        ExtractionAccount.run(if (authenticated) YouTubeWebSession(2, 7, "SID=test", "") else null, { valid }) {
            ExtractionAccount.Headers().intercept(chain).close()
        }
        return requireNotNull(sent)
    }
    @Test fun onlyExactHttpsYouTubeHostGetsAccountHeaders() {
        val trusted = request("https://www.youtube.com/youtubei/v1/player")
        assertEquals("SID=test", trusted.header("Cookie"))
        assertEquals("2", trusted.header("X-Goog-AuthUser"))
        for (url in listOf("https://www.youtube.com.evil.invalid/", "https://r1.googlevideo.com/videoplayback", "http://www.youtube.com/", "https://www.youtube.com:444/", "https://i.ytimg.com/")) {
            assertNull(request(url).header("Cookie"))
        }
    }
    @Test fun anonymousCallsDoNotAcquireCredentials() {
        assertNull(request("https://www.youtube.com/", authenticated = false).header("Cookie"))
    }
    @Test fun accountSwitchAbortsBeforeSending() {
        assertThrows(java.io.IOException::class.java) { request("https://www.youtube.com/", valid = false) }
    }
    @Test fun threadContextClearsAfterFailure() {
        assertThrows(java.io.IOException::class.java) { request("https://www.youtube.com/", valid = false) }
        assertNull(request("https://www.youtube.com/", authenticated = false).header("Cookie"))
    }
}
