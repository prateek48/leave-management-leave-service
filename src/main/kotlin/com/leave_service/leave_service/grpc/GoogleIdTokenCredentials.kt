package com.leave_service.leave_service.grpc

import io.grpc.CallCredentials
import io.grpc.Metadata
import io.grpc.Status
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executor

/**
 * Adds a Google ID token to every gRPC call. On Google Cloud Run, user-service only accepts
 * callers that present one; the token comes from the metadata server of the instance we run on.
 */
class GoogleIdTokenCredentials(private val audience: String) : CallCredentials() {
    private val http = HttpClient.newHttpClient()

    @Volatile
    private var cached: CachedToken? = null

    override fun applyRequestMetadata(requestInfo: RequestInfo, appExecutor: Executor, applier: MetadataApplier) {
        appExecutor.execute {
            try {
                val headers = Metadata()
                headers.put(AUTHORIZATION, "Bearer ${token()}")
                applier.apply(headers)
            } catch (exception: Exception) {
                applier.fail(Status.UNAUTHENTICATED.withDescription("Could not get a Google ID token").withCause(exception))
            }
        }
    }

    private fun token(): String {
        cached?.let { if (System.currentTimeMillis() < it.expiresAt) return it.value }
        val url = METADATA_URL + URLEncoder.encode(audience, StandardCharsets.UTF_8)
        val request = HttpRequest.newBuilder(URI.create(url)).header("Metadata-Flavor", "Google").build()
        val response = http.send(request, HttpResponse.BodyHandlers.ofString())
        check(response.statusCode() == 200) { "Metadata server returned ${response.statusCode()}" }
        // Tokens last an hour; refresh a little early
        val token = CachedToken(response.body(), System.currentTimeMillis() + 50 * 60 * 1000)
        cached = token
        return token.value
    }

    private data class CachedToken(val value: String, val expiresAt: Long)

    companion object {
        private const val METADATA_URL =
            "http://metadata.google.internal/computeMetadata/v1/instance/service-accounts/default/identity?audience="
        private val AUTHORIZATION: Metadata.Key<String> =
            Metadata.Key.of("authorization", Metadata.ASCII_STRING_MARSHALLER)
    }
}
