package com.prism.music.photon

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

/** Credentials exist only on the synchronous extraction thread, never on media/artwork clients. */
internal object ExtractionAccount {
    private data class Context(val session: YouTubeWebSession, val valid: () -> Boolean)
    private val current = ThreadLocal<Context?>()
    fun <T> run(session: YouTubeWebSession?, valid: () -> Boolean, block: () -> T): T {
        val previous = current.get()
        if (session != null) current.set(Context(session, valid))
        try { return block() } finally { if (previous == null) current.remove() else current.set(previous) }
    }
    class Headers : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val context = current.get() ?: return chain.proceed(chain.request())
            val request = chain.request()
            val url = request.url
            // Network interceptor rechecks each redirect hop. Never send credentials to googlevideo/CDNs.
            if (url.scheme != "https" || url.host != "www.youtube.com" || url.port != 443)
                return chain.proceed(request)
            if (!context.valid()) throw IOException("YouTube account changed during playback lookup. Retry the selected video.")
            return chain.proceed(request.newBuilder()
                .header("Cookie", context.session.cookie("www.youtube.com"))
                .header("X-Goog-AuthUser", context.session.account.toString()).build())
        }
    }
}
