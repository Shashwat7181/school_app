/*
 * SARASWATI Smart School OS
 * Developed & Authored by Shashwat Mishra
 */
package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class AuthResponse(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
    val fullName: String,
    val metadataRole: String?,
)

open class SupabaseException(message: String, val code: Int = 0) : IOException(message)

class SupabaseKeyMissingException(
    message: String = "Supabase backend is not configured. Add SUPABASE_ANON_KEY in Cloud Sync Secrets.",
) : SupabaseException(message, 401)

class SupabaseApi(private val sessionStore: SessionStore) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val fastDispatcher = Dispatcher().apply {
        maxRequests = 64
        maxRequestsPerHost = 24
    }
    private val client = OkHttpClient.Builder()
        .dispatcher(fastDispatcher)
        .connectionPool(ConnectionPool(20, 5, TimeUnit.MINUTES))
        .retryOnConnectionFailure(true)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private fun requireConfigured() {
        if (!SupabaseConfig.isConfigured) {
            throw SupabaseKeyMissingException()
        }
    }

    suspend fun signInWithPassword(email: String, password: String): AuthResponse = withContext(Dispatchers.IO) {
        requireConfigured()
        val bodyJson = JSONObject().apply {
            put("email", email.trim())
            put("password", password)
        }.toString()

        val req = Request.Builder()
            .url("${SupabaseConfig.url}/auth/v1/token?grant_type=password")
            .header("apikey", SupabaseConfig.anonKey)
            .header("Content-Type", "application/json")
            .post(bodyJson.toRequestBody(jsonMedia))
            .build()

        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw SupabaseException(extractError(raw, "Invalid email or password."), resp.code)
            }
            parseAuthResponse(raw)
        }
    }

    suspend fun refreshToken(refreshToken: String): AuthResponse = withContext(Dispatchers.IO) {
        requireConfigured()
        val bodyJson = JSONObject().apply {
            put("refresh_token", refreshToken)
        }.toString()

        val req = Request.Builder()
            .url("${SupabaseConfig.url}/auth/v1/token?grant_type=refresh_token")
            .header("apikey", SupabaseConfig.anonKey)
            .header("Content-Type", "application/json")
            .post(bodyJson.toRequestBody(jsonMedia))
            .build()

        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw SupabaseException(extractError(raw, "Session expired. Please sign in again."), resp.code)
            }
            parseAuthResponse(raw)
        }
    }

    suspend fun signOut(accessToken: String) = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured || accessToken.isBlank()) return@withContext
        runCatching {
            val req = Request.Builder()
                .url("${SupabaseConfig.url}/auth/v1/logout")
                .header("apikey", SupabaseConfig.anonKey)
                .header("Authorization", "Bearer $accessToken")
                .post("{}".toRequestBody(jsonMedia))
                .build()
            client.newCall(req).execute().close()
        }
    }

    suspend fun signUpSecondaryUser(
        email: String,
        password: String,
        fullName: String,
        roleWire: String,
        departmentOrClass: String,
    ): Pair<String?, Boolean> = withContext(Dispatchers.IO) {
        requireConfigured()
        val payload = JSONObject().apply {
            put("email", email.trim())
            put("password", password)
            put("data", JSONObject().apply {
                put("full_name", fullName.trim())
                put("role", roleWire)
                put("department_or_class", departmentOrClass)
            })
        }.toString()

        val req = Request.Builder()
            .url("${SupabaseConfig.url}/auth/v1/signup")
            .header("apikey", SupabaseConfig.anonKey)
            .header("Content-Type", "application/json")
            .post(payload.toRequestBody(jsonMedia))
            .build()

        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw SupabaseException(extractError(raw, "Unable to create user account."), resp.code)
            }
            val obj = JSONObject(raw)
            val userObj = obj.optJSONObject("user") ?: obj
            val uid = userObj.optString("id").takeIf { it.isNotBlank() }
            val hasSession = obj.optJSONObject("session") != null || obj.has("access_token")
            uid to !hasSession
        }
    }

    suspend fun selectArray(
        table: String,
        query: String = "select=*",
        useAnonOnly: Boolean = false,
    ): JSONArray = executeRestArray(
        method = "GET",
        url = "${SupabaseConfig.url}/rest/v1/$table?$query",
        body = null,
        prefer = null,
        useAnonOnly = useAnonOnly,
    )

    suspend fun insertRow(
        table: String,
        body: JSONObject,
        useAnonOnly: Boolean = false,
    ): JSONObject {
        val arr = executeRestArray(
            method = "POST",
            url = "${SupabaseConfig.url}/rest/v1/$table",
            body = body.toString(),
            prefer = "return=representation",
            useAnonOnly = useAnonOnly,
        )
        return arr.optJSONObject(0) ?: body
    }

    suspend fun insertRows(
        table: String,
        rows: JSONArray,
    ): JSONArray = executeRestArray(
        method = "POST",
        url = "${SupabaseConfig.url}/rest/v1/$table",
        body = rows.toString(),
        prefer = "return=representation",
        useAnonOnly = false,
    )

    suspend fun upsertRows(
        table: String,
        rows: JSONArray,
        onConflict: String,
    ): JSONArray = executeRestArray(
        method = "POST",
        url = "${SupabaseConfig.url}/rest/v1/$table?on_conflict=${encodeParam(onConflict)}",
        body = rows.toString(),
        prefer = "resolution=merge-duplicates,return=representation",
        useAnonOnly = false,
    )

    suspend fun upsertRow(
        table: String,
        row: JSONObject,
        onConflict: String,
    ): JSONObject {
        val arr = upsertRows(table, JSONArray().put(row), onConflict)
        return arr.optJSONObject(0) ?: row
    }

    suspend fun patchRows(
        table: String,
        filterQuery: String,
        updates: JSONObject,
    ): JSONArray = executeRestArray(
        method = "PATCH",
        url = "${SupabaseConfig.url}/rest/v1/$table?$filterQuery",
        body = updates.toString(),
        prefer = "return=representation",
        useAnonOnly = false,
    )

    suspend fun deleteRows(
        table: String,
        filterQuery: String,
    ) {
        executeRestArray(
            method = "DELETE",
            url = "${SupabaseConfig.url}/rest/v1/$table?$filterQuery",
            body = null,
            prefer = "return=representation",
            useAnonOnly = false,
        )
    }

    suspend fun callRpcArray(
        fnName: String,
        params: JSONObject,
        useAnonOnly: Boolean = false,
    ): JSONArray = withContext(Dispatchers.IO) {
        requireConfigured()
        val token = if (useAnonOnly) SupabaseConfig.anonKey else activeBearerToken()
        val req = Request.Builder()
            .url("${SupabaseConfig.url}/rest/v1/rpc/$fnName")
            .header("apikey", SupabaseConfig.anonKey)
            .header("Authorization", "Bearer $token")
            .header("Content-Type", "application/json")
            .post(params.toString().toRequestBody(jsonMedia))
            .build()

        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw SupabaseException(extractError(raw, "RPC $fnName failed"), resp.code)
            }
            when {
                raw.isBlank() || raw == "null" -> JSONArray()
                raw.trimStart().startsWith("[") -> JSONArray(raw)
                raw.trimStart().startsWith("{") -> JSONArray().put(JSONObject(raw))
                else -> JSONArray()
            }
        }
    }

    suspend fun uploadStorageBytes(
        objectPath: String,
        bytes: ByteArray,
        mimeType: String,
    ): String = withContext(Dispatchers.IO) {
        requireConfigured()
        val token = activeBearerToken()
        val cleanPath = objectPath.trimStart('/')
        val req = Request.Builder()
            .url("${SupabaseConfig.url}/storage/v1/object/${SupabaseConfig.bucket}/$cleanPath")
            .header("apikey", SupabaseConfig.anonKey)
            .header("Authorization", "Bearer $token")
            .header("x-upsert", "true")
            .header("Content-Type", mimeType)
            .post(bytes.toRequestBody(mimeType.toMediaType()))
            .build()

        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw SupabaseException(extractError(raw, "Upload failed (${resp.code})"), resp.code)
            }
            cleanPath
        }
    }

    suspend fun createSignedUrl(objectPath: String, expiresInSeconds: Int = 600): String = withContext(Dispatchers.IO) {
        requireConfigured()
        val cleanPath = objectPath.trimStart('/')
        if (cleanPath.startsWith("http://") || cleanPath.startsWith("https://")) {
            return@withContext cleanPath
        }
        val token = activeBearerToken()
        val body = JSONObject().put("expiresIn", expiresInSeconds).toString()
        val req = Request.Builder()
            .url("${SupabaseConfig.url}/storage/v1/object/sign/${SupabaseConfig.bucket}/$cleanPath")
            .header("apikey", SupabaseConfig.anonKey)
            .header("Authorization", "Bearer $token")
            .header("Content-Type", "application/json")
            .post(body.toRequestBody(jsonMedia))
            .build()

        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return@withContext "${SupabaseConfig.url}/storage/v1/object/public/${SupabaseConfig.bucket}/$cleanPath"
            }
            val signed = JSONObject(raw).optString("signedURL")
            if (signed.startsWith("http")) signed
            else "${SupabaseConfig.url}/storage/v1$signed"
        }
    }

    suspend fun downloadBytes(url: String): ByteArray = withContext(Dispatchers.IO) {
        val builder = Request.Builder().url(url).get()
        if (url.startsWith(SupabaseConfig.url, ignoreCase = true) && SupabaseConfig.isConfigured) {
            val token = activeBearerToken()
            builder.header("apikey", SupabaseConfig.anonKey)
            builder.header("Authorization", "Bearer $token")
        }
        client.newCall(builder.build()).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw SupabaseException("Download failed (${resp.code})", resp.code)
            }
            resp.body?.bytes() ?: throw IOException("Empty file response")
        }
    }

    suspend fun deleteStorageObject(objectPath: String) = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured || objectPath.isBlank()) return@withContext
        val cleanPath = objectPath.trimStart('/')
        val token = activeBearerToken()
        val req = Request.Builder()
            .url("${SupabaseConfig.url}/storage/v1/object/${SupabaseConfig.bucket}/$cleanPath")
            .header("apikey", SupabaseConfig.anonKey)
            .header("Authorization", "Bearer $token")
            .delete()
            .build()
        runCatching { client.newCall(req).execute().close() }
    }

    private suspend fun activeBearerToken(): String {
        val state = sessionStore.currentAuth()
        if (state.accessToken == com.example.utils.AppReviewAuth.REVIEW_SANDBOX_MARKER) {
            return SupabaseConfig.anonKey
        }
        return state.accessToken.ifBlank { SupabaseConfig.anonKey }
    }

    private suspend fun executeRestArray(
        method: String,
        url: String,
        body: String?,
        prefer: String?,
        useAnonOnly: Boolean,
        allowRefresh: Boolean = true,
    ): JSONArray = withContext(Dispatchers.IO) {
        requireConfigured()
        val token = if (useAnonOnly) SupabaseConfig.anonKey else activeBearerToken()
        val builder = Request.Builder()
            .url(url)
            .header("apikey", SupabaseConfig.anonKey)
            .header("Authorization", "Bearer $token")
            .header("Content-Type", "application/json")
        if (prefer != null) {
            builder.header("Prefer", prefer)
        }
        when (method) {
            "GET" -> builder.get()
            "POST" -> builder.post((body ?: "{}").toRequestBody(jsonMedia))
            "PATCH" -> builder.patch((body ?: "{}").toRequestBody(jsonMedia))
            "DELETE" -> builder.delete()
        }

        client.newCall(builder.build()).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (resp.code == 401 && !useAnonOnly && allowRefresh) {
                val auth = sessionStore.currentAuth()
                if (auth.refreshToken.isNotBlank()) {
                    val refreshed = runCatching { refreshToken(auth.refreshToken) }.getOrNull()
                    if (refreshed != null) {
                        sessionStore.saveAuthSession(
                            accessToken = refreshed.accessToken,
                            refreshToken = refreshed.refreshToken,
                            userId = refreshed.userId,
                            userEmail = refreshed.email,
                            profile = auth.profile,
                        )
                        return@withContext executeRestArray(
                            method = method,
                            url = url,
                            body = body,
                            prefer = prefer,
                            useAnonOnly = false,
                            allowRefresh = false,
                        )
                    }
                }
            }
            if (!resp.isSuccessful) {
                throw SupabaseException(extractError(raw, "Request failed (${resp.code})"), resp.code)
            }
            if (raw.isBlank() || raw == "null") JSONArray()
            else if (raw.trimStart().startsWith("[")) JSONArray(raw)
            else if (raw.trimStart().startsWith("{")) JSONArray().put(JSONObject(raw))
            else JSONArray()
        }
    }

    private fun parseAuthResponse(raw: String): AuthResponse {
        val obj = JSONObject(raw)
        val user = obj.optJSONObject("user") ?: JSONObject()
        val meta = user.optJSONObject("user_metadata") ?: JSONObject()
        val email = user.optString("email")
        val fullName = meta.optString("full_name").ifBlank { email.substringBefore("@") }
        return AuthResponse(
            accessToken = obj.optString("access_token"),
            refreshToken = obj.optString("refresh_token"),
            userId = user.optString("id"),
            email = email,
            fullName = fullName,
            metadataRole = meta.optString("role").takeIf { it.isNotBlank() },
        )
    }

    private fun extractError(raw: String, fallback: String): String {
        return runCatching {
            val obj = JSONObject(raw)
            obj.optString("error_description")
                .ifBlank { obj.optString("msg") }
                .ifBlank { obj.optString("message") }
                .ifBlank { obj.optString("hint") }
                .ifBlank { fallback }
        }.getOrDefault(fallback)
    }

    companion object {
        fun encodeParam(value: String): String = URLEncoder.encode(value, "UTF-8")
    }
}
