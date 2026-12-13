package com.nastasis.data.remote.interceptor

import com.nastasis.data.remote.dto.AuthResponseDto
import com.nastasis.data.remote.token.TokenManager
import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import javax.inject.Inject
import javax.inject.Named

class TokenAuthenticator @Inject constructor(
    private val tokenManager: TokenManager,
    private val json: Json,
    @Named("baseUrl") private val baseUrl: String
) : Authenticator {

    override fun authenticate(route: Route?, response: Response): Request? {
        if (response.request.url.encodedPath.contains("auth-refresh")) {
            tokenManager.clearToken()
            return null
        }

        synchronized(this) {
            val currentToken = tokenManager.getToken()
            val requestToken = response.request.header("Authorization")?.removePrefix("Bearer ")

            if (currentToken != null && currentToken != requestToken) {
                return response.request.newBuilder()
                    .header("Authorization", "Bearer $currentToken")
                    .build()
            }

            val refreshedToken = performTokenRefresh()
            return if (refreshedToken != null) {
                tokenManager.saveToken(refreshedToken)
                response.request.newBuilder()
                    .header("Authorization", "Bearer $refreshedToken")
                    .build()
            } else {
                tokenManager.clearToken()
                null
            }
        }
    }

    private fun performTokenRefresh(): String? {
        val existingToken = tokenManager.getToken() ?: return null
        return try {
            val client = OkHttpClient()
            val refreshUrl = "${baseUrl}collections/users/auth-refresh"
            val request = Request.Builder()
                .url(refreshUrl)
                .post("".toRequestBody("application/json".toMediaType()))
                .header("Authorization", "Bearer $existingToken")
                .build()

            val callResponse = client.newCall(request).execute()
            if (callResponse.isSuccessful) {
                val bodyString = callResponse.body?.string() ?: return null
                val authResponse = json.decodeFromString<AuthResponseDto>(bodyString)
                authResponse.token
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }
}
